package com.niujiu.poker.net

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets

/**
 * 基于 org.webrtc DataChannel 的 P2P 管理器（单例）。
 *
 * 说明：当前采用「手动信令」模式，房主把 offer JSON 发给客机，客机回传 answer JSON，
 * 双方再互传 ICE candidate JSON（均有 onSignalOut 输出）。这只是局域网/开发模式兜底；
 * 实际生产建议接入轻量信令服务器（用 8 位房间码交换 SDP/candidate），
 * 届时只需把 signalOut 回调对接到信令服务器即可，其余连接逻辑不变。
 */
object P2PManager {

    enum class ConnState { DISCONNECTED, CONNECTING, CONNECTED, RECONNECTING }

    val STUN_URLS = listOf("stun:stun.l.google.com:19302")

    // TODO: 用户自行填写 TURN 服务地址与凭证（对称 NAT / 严格防火墙时兜底）
    const val TURN_URL = "turn:your-turn-server.example.com:3478"
    private const val TURN_USERNAME = ""
    private const val TURN_PASSWORD = ""

    private const val DATA_CHANNEL_LABEL = "niujiu-data"
    private const val HEARTBEAT_INTERVAL_MS = 5_000L
    private const val HEARTBEAT_TIMEOUT_COUNT = 3
    private const val MAX_RECONNECT_ATTEMPTS = 3
    private const val PEER_ID_PLACEHOLDER = 0

    val state = MutableStateFlow(ConnState.DISCONNECTED)

    /** 收到业务消息（HEARTBEAT 内部消费，不分发）。 */
    var onMessage: ((NetMessage) -> Unit)? = null

    /** 对端连接就绪；单连接模型下 playerId 传 0，Mesh 扩展时可按对端替换。 */
    var onPeerConnected: ((Int) -> Unit)? = null

    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val signalJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Volatile
    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private val dataChannels = mutableListOf<DataChannel>()
    /**
     * 本地信令输出回调（offer/answer/candidate JSON）。
     * createHostConnection/createClientConnection 会覆盖此回调，也可在调用前直接设置。
     */
    var onSignalOut: ((String) -> Unit)? = null

    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0
    private var lastReceivedAt = 0L
    private var remoteDescriptionSet = false
    private var closing = false
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()

    /**
     * 初始化 PeerConnectionFactory。需在 createHostConnection/createClientConnection 之前调用；
     * 重复调用安全，失败时静默降级为 DISCONNECTED，不崩溃。
     */
    @Synchronized
    fun init(context: Context) {
        if (factory != null) return
        try {
            val appContext = context.applicationContext ?: context
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(appContext)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions()
            )
            factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
        } catch (_: Throwable) {
            factory = null
            state.value = ConnState.DISCONNECTED
        }
    }

    /**
     * 房主创建连接：建立 DataChannel 并生成 offer。
     * 本地 SDP/ICE candidate 信号通过 [onSignalOut] 输出（手动信令：让客机粘贴）。
     */
    @Synchronized
    fun createHostConnection(onSignalOut: (String) -> Unit) {
        synchronized(lock) {
            this.onSignalOut = onSignalOut
            reconnectAttempts = 0
            val pc = createPeerConnectionLocked()
            if (pc == null) {
                state.value = ConnState.DISCONNECTED
                return
            }
            state.value = ConnState.CONNECTING
            try {
                val init = DataChannel.Init().apply { ordered = true }
                val channel = pc.createDataChannel(DATA_CHANNEL_LABEL, init)
                if (channel == null) {
                    state.value = ConnState.DISCONNECTED
                    return
                }
                attachDataChannelLocked(channel)
                createOfferLocked(pc)
            } catch (_: Throwable) {
                state.value = ConnState.DISCONNECTED
            }
        }
    }

    /**
     * 客机连接：用房间码信令（当前为手动模式：粘贴房主 offer JSON 或原始 SDP）建立连接。
     * 客机生成的 answer/ICE candidate 经由 [onSignalOut] 输出，需要回传给房主粘贴。
     *
     * TODO: 接入轻量信令服务器后，[signalIn] 可直接传 8 位房间码，由信令服务器换取 offer；
     *       纯房间码在当前本地兜底模式下无法解析，会保持 DISCONNECTED 不崩溃。
     */
    @Synchronized
    fun createClientConnection(signalIn: String, onSignalOut: ((String) -> Unit)? = null) {
        synchronized(lock) {
            if (onSignalOut != null) this.onSignalOut = onSignalOut
            reconnectAttempts = 0
            val pc = createPeerConnectionLocked()
            if (pc == null) {
                state.value = ConnState.DISCONNECTED
                return
            }
            state.value = ConnState.CONNECTING
            val payload = parseSignal(signalIn, fallbackKind = "offer")
            if (payload == null) {
                state.value = ConnState.DISCONNECTED
                return
            }
            applyRemoteSignalLocked(pc, payload)
        }
    }

    /**
     * 手动粘贴信令：房主接受客机回传的 answer / ICE candidate（也兼容多行 JSON 逐行粘贴）。
     */
    @Synchronized
    fun acceptSignal(signal: String) {
        synchronized(lock) {
            val pc = peerConnection ?: return
            val payloads = parseSignals(signal, fallbackKind = "answer")
            for (payload in payloads) {
                applyRemoteSignalLocked(pc, payload)
            }
        }
    }

    /** 通过 DataChannel 发送消息（单通道优先）。未连接时静默忽略。 */
    fun send(msg: NetMessage) {
        try {
            sendText(encode(msg), onlyFirst = true)
        } catch (_: Throwable) {
            // 忽略编码/发送异常
        }
    }

    /** 通过 DataChannel 广播消息（所有已打开通道）。未连接时静默忽略。 */
    fun broadcast(msg: NetMessage) {
        try {
            sendText(encode(msg), onlyFirst = false)
        } catch (_: Throwable) {
            // 忽略编码/发送异常
        }
    }

    /** 断开并释放当前连接（保留 Factory 供下次复用）。 */
    @Synchronized
    fun close() {
        synchronized(lock) {
            reconnectAttempts = 0
            onSignalOut = null
            heartbeatJob?.cancel()
            heartbeatJob = null
            reconnectJob?.cancel()
            reconnectJob = null
            closePeerConnectionLocked()
            state.value = ConnState.DISCONNECTED
        }
    }

    // ---------------- 内部实现 ----------------

    private fun createPeerConnectionLocked(): PeerConnection? {
        closePeerConnectionLocked()
        val f = factory ?: return null
        return try {
            f.createPeerConnection(buildRtcConfiguration(), pcObserver)?.also {
                remoteDescriptionSet = false
                pendingRemoteCandidates.clear()
                peerConnection = it
            }
        } catch (_: Throwable) {
            peerConnection = null
            null
        }
    }

    private fun buildRtcConfiguration(): PeerConnection.RTCConfiguration {
        val iceServers = ArrayList<PeerConnection.IceServer>(STUN_URLS.size + 1)
        for (url in STUN_URLS) {
            try {
                iceServers.add(PeerConnection.IceServer.builder(url).createIceServer())
            } catch (_: Throwable) {
                // 忽略单个 ICE 服务器解析失败
            }
        }
        if (TURN_URL.isNotBlank() && !TURN_URL.contains("your-turn-server")) {
            try {
                val builder = PeerConnection.IceServer.builder(TURN_URL)
                if (TURN_USERNAME.isNotBlank()) {
                    builder.setUsername(TURN_USERNAME)
                    builder.setPassword(TURN_PASSWORD)
                }
                iceServers.add(builder.createIceServer())
            } catch (_: Throwable) {
                // 忽略 TURN 配置异常
            }
        }
        return PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            iceCandidatePoolSize = 2
        }
    }

    private fun closePeerConnectionLocked() {
        closing = true
        try {
            heartbeatJob?.cancel()
            heartbeatJob = null
            reconnectJob?.cancel()
            reconnectJob = null
            remoteDescriptionSet = false
            pendingRemoteCandidates.clear()
            val channels = dataChannels.toList()
            dataChannels.clear()
            for (channel in channels) {
                try {
                    channel.unregisterObserver()
                } catch (_: Throwable) {
                }
                try {
                    channel.close()
                } catch (_: Throwable) {
                }
                try {
                    channel.dispose()
                } catch (_: Throwable) {
                }
            }
            val pc = peerConnection
            peerConnection = null
            if (pc != null) {
                try {
                    pc.close()
                } catch (_: Throwable) {
                }
                try {
                    pc.dispose()
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
            // 忽略释放异常
        } finally {
            closing = false
        }
    }

    private val pcObserver = object : PeerConnection.Observer {
        override fun onSignalingChange(newState: PeerConnection.SignalingState?) = Unit

        override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
            when (newState) {
                PeerConnection.IceConnectionState.CONNECTED,
                PeerConnection.IceConnectionState.COMPLETED -> markConnectedIfChannelOpen()
                PeerConnection.IceConnectionState.DISCONNECTED,
                PeerConnection.IceConnectionState.FAILED -> handleTransportLost()
                else -> Unit
            }
        }

        override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
            when (newState) {
                PeerConnection.PeerConnectionState.CONNECTED -> markConnectedIfChannelOpen()
                PeerConnection.PeerConnectionState.DISCONNECTED,
                PeerConnection.PeerConnectionState.FAILED -> handleTransportLost()
                else -> Unit
            }
        }

        override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
        override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) = Unit

        override fun onIceCandidate(candidate: IceCandidate?) {
            if (candidate == null) return
            emitSignal(
                SignalPayload(
                    kind = KIND_CANDIDATE,
                    candidate = candidate.sdp,
                    sdpMid = candidate.sdpMid,
                    sdpMLineIndex = candidate.sdpMLineIndex
                )
            )
        }

        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
        override fun onAddStream(stream: MediaStream?) = Unit
        override fun onRemoveStream(stream: MediaStream?) = Unit

        override fun onDataChannel(channel: DataChannel?) {
            if (channel == null) return
            synchronized(lock) {
                if (closing) return
                attachDataChannelLocked(channel)
            }
        }

        override fun onRenegotiationNeeded() = Unit
        override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) = Unit
    }

    private fun attachDataChannelLocked(channel: DataChannel) {
        if (dataChannels.none { it === channel }) {
            dataChannels.add(channel)
        }
        try {
            channel.registerObserver(object : DataChannel.Observer {
                override fun onBufferedAmountChange(previousAmount: Long) = Unit

                override fun onStateChange() {
                    try {
                        when (channel.state()) {
                            DataChannel.State.OPEN -> handleChannelOpen()
                            DataChannel.State.CLOSING,
                            DataChannel.State.CLOSED -> handleChannelClosed(channel)
                            else -> Unit
                        }
                    } catch (_: Throwable) {
                        // 忽略状态回调异常
                    }
                }

                override fun onMessage(buffer: DataChannel.Buffer?) {
                    if (buffer != null) handleIncoming(buffer)
                }
            })
        } catch (_: Throwable) {
            return
        }
        try {
            if (channel.state() == DataChannel.State.OPEN) {
                handleChannelOpen()
            }
        } catch (_: Throwable) {
            // 忽略
        }
    }

    private fun handleIncoming(buffer: DataChannel.Buffer) {
        try {
            val data = buffer.data
            val remaining = data.remaining()
            if (remaining <= 0) return
            val bytes = ByteArray(remaining)
            data.get(bytes)
            val text = String(bytes, StandardCharsets.UTF_8)
            val msg = decode(text) ?: return
            synchronized(lock) {
                lastReceivedAt = System.currentTimeMillis()
            }
            if (msg.type == MessageType.HEARTBEAT) return
            val callback = onMessage
            try {
                callback?.invoke(msg)
            } catch (_: Throwable) {
                // 业务回调异常不影响连接
            }
        } catch (_: Throwable) {
            // 丢弃无法解析的脏数据
        }
    }

    private fun handleChannelOpen() {
        var notify = false
        synchronized(lock) {
            if (closing) return
            if (state.value == ConnState.CONNECTED) return
            state.value = ConnState.CONNECTED
            reconnectAttempts = 0
            lastReceivedAt = System.currentTimeMillis()
            reconnectJob?.cancel()
            reconnectJob = null
            startHeartbeatLocked()
            notify = true
        }
        if (notify) {
            try {
                onPeerConnected?.invoke(PEER_ID_PLACEHOLDER)
            } catch (_: Throwable) {
                // 忽略业务回调异常
            }
        }
    }

    private fun handleChannelClosed(channel: DataChannel) {
        var shouldReconnect = false
        synchronized(lock) {
            dataChannels.removeAll { it === channel }
            try {
                channel.unregisterObserver()
            } catch (_: Throwable) {
                // 忽略
            }
            try {
                channel.dispose()
            } catch (_: Throwable) {
                // 忽略
            }
            if (closing) return
            val anyOpen = dataChannels.any { safeChannelState(it) == DataChannel.State.OPEN }
            shouldReconnect = state.value == ConnState.CONNECTED && !anyOpen
        }
        if (shouldReconnect) triggerReconnect()
    }

    private fun safeChannelState(channel: DataChannel): DataChannel.State? = try {
        channel.state()
    } catch (_: Throwable) {
        null
    }

    private fun markConnectedIfChannelOpen() {
        val hasOpen = synchronized(lock) {
            dataChannels.any { safeChannelState(it) == DataChannel.State.OPEN }
        }
        if (hasOpen) handleChannelOpen()
    }

    private fun handleTransportLost() {
        val shouldReconnect = synchronized(lock) {
            if (closing) return
            state.value == ConnState.CONNECTED || state.value == ConnState.CONNECTING
        }
        if (shouldReconnect) triggerReconnect()
    }

    /** 重连：最多 3 次，每次通过 ICE restart 生成新 offer 经 onSignalOut 输出等待对端应答。 */
    private fun triggerReconnect() {
        var pc: PeerConnection? = null
        synchronized(lock) {
            if (closing) return
            if (state.value == ConnState.RECONNECTING) return
            if (state.value == ConnState.DISCONNECTED) return
            if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
                state.value = ConnState.DISCONNECTED
                heartbeatJob?.cancel()
                heartbeatJob = null
                reconnectJob?.cancel()
                reconnectJob = null
                closePeerConnectionLocked()
                return
            }
            reconnectAttempts++
            state.value = ConnState.RECONNECTING
            heartbeatJob?.cancel()
            heartbeatJob = null
            pc = peerConnection
        }
        val connection = pc
        if (connection != null) {
            try {
                connection.restartIce()
                createOfferLocked(connection)
            } catch (_: Throwable) {
                // 失败交由看门狗继续重试
            }
        }
        scheduleReconnectWatchdog()
    }

    private fun scheduleReconnectWatchdog() {
        val job = scope.launch {
            delay(HEARTBEAT_INTERVAL_MS * HEARTBEAT_TIMEOUT_COUNT)
            val stillReconnecting = synchronized(lock) { state.value == ConnState.RECONNECTING }
            if (stillReconnecting) triggerReconnect()
        }
        synchronized(lock) {
            reconnectJob?.cancel()
            reconnectJob = job
        }
    }

    private fun startHeartbeatLocked() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            var lastSeen = synchronized(lock) { lastReceivedAt }
            var missed = 0
            while (isActive) {
                delay(HEARTBEAT_INTERVAL_MS)
                val stillConnected = synchronized(lock) { state.value == ConnState.CONNECTED }
                if (!stillConnected) break
                val sentOk = sendText(encode(NetMessage(MessageType.HEARTBEAT)), onlyFirst = false)
                val currentSeen = synchronized(lock) { lastReceivedAt }
                if (currentSeen > lastSeen) {
                    missed = 0
                    lastSeen = currentSeen
                } else {
                    missed++
                }
                if (!sentOk) missed++
                if (missed >= HEARTBEAT_TIMEOUT_COUNT) {
                    triggerReconnect()
                    break
                }
            }
        }
    }

    private fun sendText(text: String, onlyFirst: Boolean): Boolean {
        val channels = synchronized(lock) { dataChannels.toList() }
        if (channels.isEmpty()) return false
        var success = false
        try {
            val bytes = text.toByteArray(StandardCharsets.UTF_8)
            for (channel in channels) {
                try {
                    if (channel.state() != DataChannel.State.OPEN) continue
                    val buffer = DataChannel.Buffer(ByteBuffer.wrap(bytes), false)
                    if (channel.send(buffer)) {
                        success = true
                        if (onlyFirst) break
                    }
                } catch (_: Throwable) {
                    // 单个通道失败不影响其它通道
                }
            }
        } catch (_: Throwable) {
            return false
        }
        return success
    }

    private fun applyRemoteSignalLocked(pc: PeerConnection, payload: SignalPayload) {
        try {
            when (payload.kind.lowercase()) {
                KIND_OFFER, KIND_ANSWER -> {
                    val type = SessionDescription.Type.fromCanonicalForm(payload.kind.lowercase())
                    val sdp = SessionDescription(type, payload.sdp)
                    pc.setRemoteDescription(object : SdpObserverAdapter() {
                        override fun onSetSuccess() {
                            synchronized(lock) {
                                remoteDescriptionSet = true
                                drainPendingCandidatesLocked(pc)
                            }
                            if (type == SessionDescription.Type.OFFER) {
                                createAnswerLocked(pc)
                            }
                        }

                        override fun onSetFailure(error: String?) {
                            // 设置远端 SDP 失败：保持当前状态，等待重试
                        }
                    }, sdp)
                }
                KIND_CANDIDATE -> addRemoteCandidateLocked(pc, payload)
            }
        } catch (_: Throwable) {
            // 忽略非法信令
        }
    }

    private fun addRemoteCandidateLocked(pc: PeerConnection, payload: SignalPayload) {
        val candidateSdp = payload.candidate.ifBlank { payload.sdp }
        if (candidateSdp.isBlank()) return
        val ice = IceCandidate(payload.sdpMid, payload.sdpMLineIndex, candidateSdp)
        try {
            if (remoteDescriptionSet) {
                pc.addIceCandidate(ice)
            } else {
                // 远端描述尚未设置时先缓存，避免 candidate 丢失
                pendingRemoteCandidates.add(ice)
            }
        } catch (_: Throwable) {
            // 忽略单个 candidate 失败
        }
    }

    private fun drainPendingCandidatesLocked(pc: PeerConnection) {
        if (pendingRemoteCandidates.isEmpty()) return
        val pending = pendingRemoteCandidates.toList()
        pendingRemoteCandidates.clear()
        for (ice in pending) {
            try {
                pc.addIceCandidate(ice)
            } catch (_: Throwable) {
                // 忽略
            }
        }
    }

    private fun createOfferLocked(pc: PeerConnection) {
        try {
            pc.createOffer(object : SdpObserverAdapter() {
                override fun onCreateSuccess(sdp: SessionDescription?) {
                    if (sdp == null) return
                    try {
                        pc.setLocalDescription(SdpObserverAdapter(), sdp)
                    } catch (_: Throwable) {
                        return
                    }
                    emitSignal(
                        SignalPayload(
                            kind = KIND_OFFER,
                            sdpType = SessionDescription.Type.OFFER.canonicalForm(),
                            sdp = sdp.description
                        )
                    )
                }

                override fun onCreateFailure(error: String?) {
                    // TODO: 创建 offer 失败时可上报 UI 或等待手动重试
                }
            }, MediaConstraints())
        } catch (_: Throwable) {
            // 忽略
        }
    }

    private fun createAnswerLocked(pc: PeerConnection) {
        try {
            pc.createAnswer(object : SdpObserverAdapter() {
                override fun onCreateSuccess(sdp: SessionDescription?) {
                    if (sdp == null) return
                    try {
                        pc.setLocalDescription(SdpObserverAdapter(), sdp)
                    } catch (_: Throwable) {
                        return
                    }
                    emitSignal(
                        SignalPayload(
                            kind = KIND_ANSWER,
                            sdpType = SessionDescription.Type.ANSWER.canonicalForm(),
                            sdp = sdp.description
                        )
                    )
                }

                override fun onCreateFailure(error: String?) {
                    // TODO: 创建 answer 失败时可上报 UI
                }
            }, MediaConstraints())
        } catch (_: Throwable) {
            // 忽略
        }
    }

    private fun emitSignal(payload: SignalPayload) {
        val callback = synchronized(lock) { onSignalOut } ?: return
        try {
            val text = signalJson.encodeToString(SignalPayload.serializer(), payload)
            callback(text)
        } catch (_: Throwable) {
            // 忽略回调异常
        }
    }

    private fun parseSignals(raw: String, fallbackKind: String): List<SignalPayload> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        parseSignal(trimmed, fallbackKind)?.let { return listOf(it) }
        // 兼容多行逐条粘贴的 JSON 信令
        val result = ArrayList<SignalPayload>(2)
        for (line in trimmed.lines()) {
            val part = line.trim()
            if (part.isEmpty()) continue
            parseSignal(part, fallbackKind)?.let { result.add(it) }
        }
        return result
    }

    private fun parseSignal(raw: String, fallbackKind: String): SignalPayload? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        try {
            val parsed = signalJson.decodeFromString(SignalPayload.serializer(), trimmed)
            if (parsed.kind.isNotBlank()) return parsed
        } catch (_: Throwable) {
            // 非 JSON，继续尝试原始 SDP 文本
        }
        if (trimmed.contains("v=0")) {
            return SignalPayload(kind = fallbackKind, sdpType = fallbackKind, sdp = trimmed)
        }
        return null
    }

    private open class SdpObserverAdapter : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription?) = Unit
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(error: String?) = Unit
        override fun onSetFailure(error: String?) = Unit
    }

    @Serializable
    internal data class SignalPayload(
        val kind: String,
        val sdp: String = "",
        val sdpType: String = "",
        val candidate: String = "",
        val sdpMid: String? = null,
        val sdpMLineIndex: Int = 0
    )

    private const val KIND_OFFER = "offer"
    private const val KIND_ANSWER = "answer"
    private const val KIND_CANDIDATE = "candidate"
}

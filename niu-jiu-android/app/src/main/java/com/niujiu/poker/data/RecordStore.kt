package com.niujiu.poker.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.UUID

/** 单局战局记录（JSON 文件内容）。 */
@Serializable
data class BattleRecord(
    val recordId: String,
    val createTime: String,
    val durationSeconds: Int,
    val roomCode: String,
    val players: List<RecordPlayer>,
    val configSummary: List<String>,
    val rounds: List<RecordRound>,
    val finalScores: Map<String, Int>
)

@Serializable
data class RecordPlayer(
    val name: String,
    val seat: Int,
    val score: Int
)

@Serializable
data class RecordRound(
    val roundIndex: Int,
    val roundHead: String,
    val events: List<RecordEvent>,
    val tableCount: Int,
    val xinziCount: Int
)

@Serializable
data class RecordEvent(
    val eventType: String,
    val playerId: String,
    val cards: List<String>,
    val cardType: String,
    val result: String,
    val timestampMillis: Long
)

/**
 * 本地战局记录存储：应用私有目录 filesDir/BattleRecords 下按 JSON 文件保存。
 * 文件名格式：niujiu_{yyyyMMdd}_{HHmmss}_{roomCode}.json
 * 所有磁盘操作均 try/catch 兜底，失败时返回空值，不向调用方抛异常。
 */
object RecordStore {

    private const val DIR_NAME = "BattleRecords"
    private const val FILE_PREFIX = "niujiu_"
    private const val FILE_SUFFIX = ".json"
    private const val DEFAULT_MAX_RECORDS = 200

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    @Volatile
    private var recordsDir: File? = null

    private val timePatterns = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US),
        DateTimeFormatter.ISO_LOCAL_DATE_TIME
    )

    /** 初始化存储目录（filesDir/BattleRecords），重复调用安全。 */
    @Synchronized
    fun init(context: Context) {
        try {
            val dir = File(context.applicationContext.filesDir, DIR_NAME)
            if (!dir.exists()) dir.mkdirs()
            recordsDir = dir
        } catch (_: Throwable) {
            recordsDir = null
        }
    }

    /**
     * 保存一条战局记录。
     * @return 保存成功的 recordId；任何失败返回空字符串。
     */
    @Synchronized
    fun save(record: BattleRecord): String {
        val dir = ensureDir() ?: return ""
        return try {
            val toSave = if (record.recordId.isBlank()) {
                record.copy(recordId = UUID.randomUUID().toString())
            } else {
                record
            }
            val file = allocateFile(dir, toSave.roomCode)
            file.writeText(json.encodeToString(toSave), Charsets.UTF_8)
            toSave.recordId
        } catch (_: Throwable) {
            ""
        }
    }

    /** 列出全部记录，按创建时间倒序（最新在前）；损坏文件自动跳过。 */
    @Synchronized
    fun list(): List<BattleRecord> {
        val dir = ensureDir() ?: return emptyList()
        return try {
            val files = dir.listFiles { f -> f.isFile && f.name.endsWith(FILE_SUFFIX) } ?: return emptyList()
            val entries = ArrayList<Pair<BattleRecord, File>>(files.size)
            for (file in files) {
                val record = readFile(file) ?: continue
                entries.add(record to file)
            }
            entries.sortWith(recordComparator)
            entries.map { it.first }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /** 依据 recordId 读取记录；也兼容直接传文件名/文件路径。 */
    @Synchronized
    fun load(recordId: String): BattleRecord? {
        if (recordId.isBlank()) return null
        val dir = ensureDir() ?: return null
        return try {
            findFileById(dir, recordId)?.let { readFile(it) }
        } catch (_: Throwable) {
            null
        }
    }

    /** 依据 recordId 删除记录；也兼容直接传文件名/文件路径。 */
    @Synchronized
    fun delete(recordId: String) {
        if (recordId.isBlank()) return
        val dir = ensureDir() ?: return
        try {
            val direct = resolveDirectFile(dir, recordId)
            if (direct != null && direct.exists()) {
                direct.delete()
                return
            }
            val files = dir.listFiles { f -> f.isFile && f.name.endsWith(FILE_SUFFIX) } ?: return
            for (file in files) {
                val record = readFile(file) ?: continue
                if (record.recordId == recordId) {
                    file.delete()
                    return
                }
            }
        } catch (_: Throwable) {
            // 忽略删除失败，避免崩溃
        }
    }

    /** 超过 maxRecords 时按文件时间从旧到新自动清理。 */
    @Synchronized
    fun autoCleanup(maxRecords: Int = DEFAULT_MAX_RECORDS) {
        val dir = ensureDir() ?: return
        if (maxRecords <= 0) return
        try {
            val files = dir.listFiles { f -> f.isFile && f.name.endsWith(FILE_SUFFIX) } ?: return
            if (files.size <= maxRecords) return
            files.sortWith { a, b ->
                val byTime = a.lastModified().compareTo(b.lastModified())
                if (byTime != 0) byTime else a.name.compareTo(b.name)
            }
            val removeCount = files.size - maxRecords
            for (i in 0 until removeCount) {
                files[i].delete()
            }
        } catch (_: Throwable) {
            // 忽略清理失败
        }
    }

    /** 当前记录数量（仅统计 json 文件）。 */
    @Synchronized
    fun count(): Int {
        val dir = ensureDir() ?: return 0
        return try {
            dir.listFiles { f -> f.isFile && f.name.endsWith(FILE_SUFFIX) }?.size ?: 0
        } catch (_: Throwable) {
            0
        }
    }

    private val recordComparator = Comparator<Pair<BattleRecord, File>> { a, b ->
        val ta = parseTimeMillis(a.first.createTime)
        val tb = parseTimeMillis(b.first.createTime)
        val byTime = when {
            ta != null && tb != null -> tb.compareTo(ta)
            ta != null -> -1
            tb != null -> 1
            else -> b.first.createTime.compareTo(a.first.createTime)
        }
        if (byTime != 0) return@Comparator byTime
        val byModified = b.second.lastModified().compareTo(a.second.lastModified())
        if (byModified != 0) byModified else b.second.name.compareTo(a.second.name)
    }

    private fun ensureDir(): File? {
        val dir = recordsDir ?: return null
        return try {
            if (!dir.exists()) dir.mkdirs()
            if (dir.isDirectory) dir else null
        } catch (_: Throwable) {
            null
        }
    }

    private fun allocateFile(dir: File, roomCode: String): File {
        val safeRoom = sanitizeRoomCode(roomCode)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val base = "${FILE_PREFIX}${stamp}_${safeRoom}"
        var file = File(dir, base + FILE_SUFFIX)
        var seq = 1
        while (file.exists() && seq < 1000) {
            file = File(dir, "${base}_$seq$FILE_SUFFIX")
            seq++
        }
        return file
    }

    private fun sanitizeRoomCode(roomCode: String): String {
        val filtered = roomCode.filter { it.isLetterOrDigit() }
        return filtered.ifBlank { "LOCAL" }.take(16)
    }

    /** 仅允许当前目录内的文件，防止路径穿越。 */
    private fun resolveDirectFile(dir: File, recordId: String): File? {
        val candidateNames = listOf(recordId, "$recordId$FILE_SUFFIX")
        for (name in candidateNames) {
            val file = File(dir, name)
            if (file.exists() && file.isFile && file.parentFile?.canonicalPath == dir.canonicalPath) {
                return file
            }
        }
        return null
    }

    private fun findFileById(dir: File, recordId: String): File? {
        resolveDirectFile(dir, recordId)?.let { return it }
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(FILE_SUFFIX) } ?: return null
        for (file in files) {
            val record = readFile(file) ?: continue
            if (record.recordId == recordId) return file
        }
        return null
    }

    private fun readFile(file: File): BattleRecord? = try {
        if (!file.exists() || !file.isFile) {
            null
        } else {
            json.decodeFromString<BattleRecord>(file.readText(Charsets.UTF_8))
        }
    } catch (_: Throwable) {
        null
    }

    private fun parseTimeMillis(text: String): Long? {
        if (text.isBlank()) return null
        val trimmed = text.trim()
        trimmed.toLongOrNull()?.let { return it }
        try {
            return OffsetDateTime.parse(trimmed).toInstant().toEpochMilli()
        } catch (_: Throwable) {
            // 继续尝试其它格式
        }
        try {
            return Instant.parse(trimmed).toEpochMilli()
        } catch (_: Throwable) {
            // 继续尝试其它格式
        }
        for (formatter in timePatterns) {
            try {
                val ldt = LocalDateTime.parse(trimmed, formatter)
                return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (_: Throwable) {
                // 尝试下一种格式
            }
        }
        return null
    }
}

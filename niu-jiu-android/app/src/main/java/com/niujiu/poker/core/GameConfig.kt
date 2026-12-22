package com.niujiu.poker.core

/** 二级限制选项 */
enum class LimitOption { OPTION_A, OPTION_B }

/** 配置快照（8+1 项不可变拷贝） */
data class ConfigSnapshot(
    val enableShenFishBai: Boolean,
    val enableFishBaiLiangzi: Boolean,
    val fishLiangziLimit: LimitOption,
    val baiLiangziLimit: LimitOption,
    val enableSiDaoSan: Boolean,
    val enableSanDaoSi: Boolean,
    val enableShuangLongBaoZhu: Boolean,
    val enableBaDuiShiLiuCi: Boolean,
    val baDuiShiLiuCiLimit: LimitOption
)

/**
 * 全局游戏配置管理器（单例）。
 * 联动：C2 需 C1；C3/C4 需 C2；C8b 需 C8。
 * 冻结后写入被忽略，reset 恢复默认并解冻。
 */
object GameConfigManager {
    private var _enableShenFishBai = false
    private var _enableFishBaiLiangzi = false
    private var _fishLiangziLimit = LimitOption.OPTION_A
    private var _baiLiangziLimit = LimitOption.OPTION_A
    private var _enableSiDaoSan = true
    private var _enableSanDaoSi = true
    private var _enableShuangLongBaoZhu = true
    private var _enableBaDuiShiLiuCi = true
    private var _baDuiShiLiuCiLimit = LimitOption.OPTION_A
    private var frozen = false

    // C1 神鱼神摆
    var enableShenFishBai: Boolean
        get() = _enableShenFishBai
        set(value) {
            if (frozen) return
            _enableShenFishBai = value
            if (!value) {
                // 父开关关闭时联动关闭鱼亮子/摆亮子
                _enableFishBaiLiangzi = false
            }
        }

    // C2 鱼亮子与摆亮子（需 C1）
    var enableFishBaiLiangzi: Boolean
        get() = _enableFishBaiLiangzi
        set(value) {
            if (frozen) return
            if (value && !_enableShenFishBai) {
                _enableShenFishBai = true
            }
            _enableFishBaiLiangzi = value
        }

    // C3 鱼亮子二级限制（需 C2）
    var fishLiangziLimit: LimitOption
        get() = _fishLiangziLimit
        set(value) {
            if (frozen) return
            _fishLiangziLimit = value
        }

    // C4 摆亮子二级限制（需 C2）
    var baiLiangziLimit: LimitOption
        get() = _baiLiangziLimit
        set(value) {
            if (frozen) return
            _baiLiangziLimit = value
        }

    // C5 四道三
    var enableSiDaoSan: Boolean
        get() = _enableSiDaoSan
        set(value) {
            if (frozen) return
            _enableSiDaoSan = value
        }

    // C6 三道四
    var enableSanDaoSi: Boolean
        get() = _enableSanDaoSi
        set(value) {
            if (frozen) return
            _enableSanDaoSi = value
        }

    // C7 双龙保珠
    var enableShuangLongBaoZhu: Boolean
        get() = _enableShuangLongBaoZhu
        set(value) {
            if (frozen) return
            _enableShuangLongBaoZhu = value
        }

    // C8 八对十六朿
    var enableBaDuiShiLiuCi: Boolean
        get() = _enableBaDuiShiLiuCi
        set(value) {
            if (frozen) return
            _enableBaDuiShiLiuCi = value
        }

    // C8b 八对十六朿二级限制（需 C8）
    var baDuiShiLiuCiLimit: LimitOption
        get() = _baDuiShiLiuCiLimit
        set(value) {
            if (frozen) return
            _baDuiShiLiuCiLimit = value
        }

    fun freeze() {
        frozen = true
    }

    fun unfreeze() {
        frozen = false
    }

    fun isFrozen(): Boolean = frozen

    fun snapshot(): ConfigSnapshot = ConfigSnapshot(
        enableShenFishBai = _enableShenFishBai,
        enableFishBaiLiangzi = _enableFishBaiLiangzi,
        fishLiangziLimit = _fishLiangziLimit,
        baiLiangziLimit = _baiLiangziLimit,
        enableSiDaoSan = _enableSiDaoSan,
        enableSanDaoSi = _enableSanDaoSi,
        enableShuangLongBaoZhu = _enableShuangLongBaoZhu,
        enableBaDuiShiLiuCi = _enableBaDuiShiLiuCi,
        baDuiShiLiuCiLimit = _baDuiShiLiuCiLimit
    )

    /** 恢复全部默认值并解冻 */
    fun reset() {
        _enableShenFishBai = false
        _enableFishBaiLiangzi = false
        _fishLiangziLimit = LimitOption.OPTION_A
        _baiLiangziLimit = LimitOption.OPTION_A
        _enableSiDaoSan = true
        _enableSanDaoSi = true
        _enableShuangLongBaoZhu = true
        _enableBaDuiShiLiuCi = true
        _baDuiShiLiuCiLimit = LimitOption.OPTION_A
        frozen = false
    }
}

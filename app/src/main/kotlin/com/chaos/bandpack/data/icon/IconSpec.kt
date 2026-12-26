package com.chaos.bandpack.data.icon

import com.chaos.bandpack.data.pack.Cipk

/** 图标槽位、尺寸及导出资源。 */
object IconSpec {
    const val CANVAS = 100
    const val CONTENT = 100
    const val MARGIN = (CANVAS - CONTENT) / 2
    const val OUT_BYTES = 4 + CANVAS * CANVAS * 4
    val HEADER = LvglIconCodec.header(CANVAS, CANVAS, 5, 0, CANVAS * 4)
    enum class Group(val label: String) { DESKTOP("桌面"), CONTROL("控制中心"), SETTINGS("设置"), SYSTEM("系统应用") }
    data class Slot(val stem: String, val label: String, val group: Group = Group.DESKTOP, val width: Int = if (group == Group.DESKTOP) 100 else 64, val height: Int = width) {
        val canvas: Int get() = maxOf(width, height)
        val content: Int get() = minOf(width, height)
    }
    val ABSENT_ON_DEVICE = emptySet<String>()
    val DESKTOP: List<Slot> = listOf(
        Slot("heartrate", "心率"),
        Slot("oxygen", "血氧"),
        Slot("pressure", "压力"),
        Slot("sleep", "睡眠"),
        Slot("breathing", "呼吸"),
        Slot("vitality_scale", "元气值"),
        Slot("sport", "运动"),
        Slot("sport_record", "运动记录"),
        Slot("sport_lesson", "运动课程"),
        Slot("weather", "天气"),
        Slot("alarm", "闹钟"),
        Slot("timer", "倒计时"),
        Slot("stopwatch", "秒表"),
        Slot("compass", "指南针"),
        Slot("schedule", "日程"),
        Slot("dealt", "待办"),
        Slot("music", "音乐"),
        Slot("camera", "相机"),
        Slot("flashlight", "手电筒"),
        Slot("findphone", "查找手机"),
        Slot("interconnect", "融合设备"),
        Slot("settings", "设置"),
        Slot("mute", "静音"),
        Slot("card", "卡包"),
        Slot("mihome", "米家"),
        Slot("alipay", "支付宝"),
        Slot("wechatpay", "微信支付"),
        Slot("womenhealth", "女性健康"),
        Slot("xiaoai", "小爱同学"),
)
    val CONTROL = listOf(
        Slot("ctrl_flashlight", "手电筒", Group.CONTROL, 64, 64),
        Slot("ctrl_setting", "设置", Group.CONTROL, 64, 64),
        Slot("ctrl_battery", "省电", Group.CONTROL, 64, 64),
        Slot("ctrl_bright", "亮度", Group.CONTROL, 64, 64),
        Slot("ctrl_alarm", "闹钟", Group.CONTROL, 64, 64),
        Slot("ctrl_findphone", "查找手机", Group.CONTROL, 64, 64),
        Slot("ctrl_disturb", "勿扰", Group.CONTROL, 64, 64),
        Slot("ctrl_raise", "抬腕", Group.CONTROL, 64, 64),
        Slot("ctrl_phone_conn", "手机已连接", Group.CONTROL, 48, 48),
        Slot("ctrl_phone_disconn", "手机未连接", Group.CONTROL, 48, 48),
        Slot("ctrl_add", "添加", Group.CONTROL, 48, 48),
        Slot("ctrl_delete", "移除", Group.CONTROL, 48, 48),
    )
    val SETTINGS = listOf(
        Slot("set_about", "关于", Group.SETTINGS, 64, 64),
        Slot("set_applayout", "应用布局", Group.SETTINGS, 64, 64),
        Slot("set_battery", "电池", Group.SETTINGS, 64, 64),
        Slot("set_dial", "表盘", Group.SETTINGS, 64, 64),
        Slot("set_display", "显示", Group.SETTINGS, 64, 64),
        Slot("set_disturb", "勿扰", Group.SETTINGS, 64, 64),
        Slot("set_downkey", "按键", Group.SETTINGS, 64, 64),
        Slot("set_guesture", "手势", Group.SETTINGS, 64, 64),
        Slot("set_hr_boardcast", "心率广播", Group.SETTINGS, 64, 64),
        Slot("set_motion", "运动", Group.SETTINGS, 64, 64),
        Slot("set_notify", "通知", Group.SETTINGS, 64, 64),
        Slot("set_sound", "声音", Group.SETTINGS, 64, 64),
        Slot("set_system", "系统", Group.SETTINGS, 64, 64),
        Slot("set_wrist", "佩戴", Group.SETTINGS, 64, 64),
    )
    val SYSTEM = listOf(
        Slot("weather_clear", "晴", Group.SYSTEM, 48, 48),
        Slot("weather_nclear", "夜间晴", Group.SYSTEM, 48, 48),
        Slot("weather_pcloudy", "多云", Group.SYSTEM, 48, 48),
        Slot("weather_npcloudy", "夜间多云", Group.SYSTEM, 48, 48),
        Slot("weather_fog", "雾", Group.SYSTEM, 48, 48),
        Slot("weather_nfog", "夜间雾", Group.SYSTEM, 48, 48),
        Slot("weather_haze", "霾", Group.SYSTEM, 48, 48),
        Slot("weather_srain", "小雨", Group.SYSTEM, 48, 48),
        Slot("weather_mrain", "中雨", Group.SYSTEM, 48, 48),
        Slot("weather_hrain", "大雨", Group.SYSTEM, 48, 48),
        Slot("weather_storm", "暴雨", Group.SYSTEM, 48, 48),
        Slot("weather_thunder", "雷雨", Group.SYSTEM, 48, 48),
        Slot("weather_ssnow", "小雪", Group.SYSTEM, 48, 48),
        Slot("weather_msnow", "中雪", Group.SYSTEM, 48, 48),
        Slot("weather_hsnow", "大雪", Group.SYSTEM, 48, 48),
        Slot("weather_sleet", "雨夹雪", Group.SYSTEM, 48, 48),
        Slot("weather_rainsnow", "雨雪", Group.SYSTEM, 48, 48),
        Slot("weather_hail", "冰雹", Group.SYSTEM, 48, 48),
        Slot("weather_native", "未知天气", Group.SYSTEM, 48, 48),
        Slot("hr_abnormal", "心率异常", Group.SYSTEM, 64, 56),
        Slot("hr_explain", "心率说明", Group.SYSTEM, 64, 56),
        Slot("hr_rest", "静息心率", Group.SYSTEM, 64, 56),
        Slot("hr_setting", "心率设置", Group.SYSTEM, 64, 56),
        Slot("hr_zone", "心率区间", Group.SYSTEM, 64, 56),
        Slot("hr_zone_info", "心率区间说明", Group.SYSTEM, 64, 56),
        Slot("oxygan_ill_btn", "血氧说明", Group.SYSTEM, 64, 56),
        Slot("oxygan_low_ill_btn", "低血氧说明", Group.SYSTEM, 64, 56),
        Slot("oxygen_setting", "血氧设置", Group.SYSTEM, 64, 56),
    )
    val SLOTS = DESKTOP + CONTROL + SETTINGS + SYSTEM
    fun stemOf(s: String): Slot? = SLOTS.firstOrNull { it.stem == s }
    fun slots(group: Group): List<Slot> = SLOTS.filter { it.group == group }

    /** 日历的日期由程序绘制，预览只读取它自己的底图。 */
    fun previewStems(stem: String): List<String> =
        if (stem == "perpetual_calendar") listOf("calendar_background") else listOf(stem)

    /** 精确匹配英文名或分类中文名；未注明分类的重名不匹配。 */
    fun matchName(base: String): Slot? {
        val name = base.trim()
        stemOf(name.lowercase())?.let { return it }
        return SLOTS.filter { slot ->
            slot.label == name || listOf("_", "-", "·", " ").any {
                name == slot.group.label + it + slot.label
            }
        }.singleOrNull()
    }

    fun duplicateStems(stems: List<String?>): Set<String> =
        stems.filterNotNull().groupingBy { it }.eachCount().filterValues { it > 1 }.keys

    /** 各应用分别导出，勿扰自动补齐动画画布。 */
    fun export(picked: Map<String, ByteArray>): List<Cipk.Icon> {
        val normalized = linkedMapOf<String, ByteArray>()
        picked.forEach { (stem, bin) ->
            val slot = requireNotNull(stemOf(stem)) { "未知图标槽位: $stem" }
            require(!normalized.containsKey(slot.stem)) { "图标槽位重复: ${slot.label}" }
            val decoded = LvglIconCodec.decode(bin)
            require(decoded.width == slot.width && decoded.height == slot.height) { "${slot.label}尺寸不匹配" }
            normalized[slot.stem] = bin
        }
        return normalized.map { Cipk.Icon(it.key, it.value) }.sortedBy { it.stem }
    }
    fun devicePath(stem: String): String = "/data/chaos/icons/$stem.bin"
}

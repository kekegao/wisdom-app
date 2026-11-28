package com.monkey.wisdom.core.util

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.monkey.wisdom.R

/**
 * 中国行政区划省市区数据加载器。
 *
 * 数据来自 `res/raw/pca_code.json`（modood/Administrative-divisions-of-China），
 * 应用启动后首次使用时会加载并缓存到内存。
 */
object AreaDataLoader {

    data class AreaNode(
        val code: String,
        val name: String,
        val children: List<AreaNode>? = null,
    ) {
        /** 市辖区等虚拟节点是否应被跳过 */
        val isVirtual: Boolean get() = name == "市辖区" || name == "县" || name == "省直辖县级行政区划"
    }

    @Volatile
    private var cached: List<AreaNode>? = null

    /** 省份名称 + "省/市/自治区" 等完整行政区后缀，例如「江苏省」「北京市」 */
    fun provinces(context: Context): List<String> =
        load(context).map { normalizeProvince(it.name) }

    /** 根据省份完整名取得下级城市完整名列表，例如「南京市」「苏州市」 */
    fun cities(context: Context, provinceName: String): List<String> {
        val rawProvince = provinceName.removeSuffix("省").removeSuffix("市")
            .removeSuffix("自治区").removeSuffix("壮族自治区")
            .removeSuffix("回族自治区").removeSuffix("维吾尔自治区")
            .removeSuffix("特别行政区")
        val province = load(context).find {
            it.name == provinceName || it.name == rawProvince ||
                normalizeProvince(it.name) == normalizeProvince(provinceName)
        } ?: return emptyList()
        return (province.children ?: emptyList())
            .filter { !it.isVirtual }
            .map { normalizeCity(it.name, province.name) }
    }

    /** 根据省、市完整名取得下级区县完整名列表，例如「浦口区」「鼓楼区」 */
    fun areas(context: Context, provinceName: String, cityName: String): List<String> {
        val cities = cities(context, provinceName)
        val rawCity = cityName.removeSuffix("市").removeSuffix("地区").removeSuffix("州")
            .removeSuffix("盟").removeSuffix("自治州")
        val cityNode = load(context).find { p ->
            normalizeProvince(p.name) == normalizeProvince(provinceName)
        }?.children?.find { c ->
            c.name == cityName || c.name == rawCity ||
                normalizeCity(c.name, provinceName) == normalizeCity(cityName, provinceName)
        } ?: return emptyList()
        return (cityNode.children ?: emptyList())
            .filter { !it.isVirtual }
            .map { normalizeArea(it.name) }
    }

    /** 完整省名 → 例如「江苏省」「北京市」 */
    fun normalizeProvince(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return ""
        // 直辖市/特别行政区
        if (trimmed in DIRECT_CITIES) return trimmed
        if (trimmed.endsWith("特别行政区")) return trimmed
        if (trimmed.endsWith("自治区")) return trimmed
        if (trimmed.endsWith("省")) return trimmed
        // 广西/宁夏/新疆/西藏/内蒙古本身已带后缀，否则补「省」
        return when (trimmed) {
            "广西", "广西壮族" -> "广西壮族自治区"
            "宁夏", "宁夏回族" -> "宁夏回族自治区"
            "新疆", "新疆维吾尔" -> "新疆维吾尔自治区"
            "西藏" -> "西藏自治区"
            "内蒙古" -> "内蒙古自治区"
            "香港", "澳门" -> "${trimmed}特别行政区"
            else -> "${trimmed}省"
        }
    }

    /** 完整市名，直辖市跳过「市辖区」直接给下级区名 */
    fun normalizeCity(name: String, provinceName: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return ""
        if (provinceName in DIRECT_CITIES) {
            // 直辖市下级「市辖区」不需要显示，返回空让调用方展示区级
            return if (trimmed == "市辖区") "" else trimmed
        }
        if (trimmed.endsWith("地区") || trimmed.endsWith("州") ||
            trimmed.endsWith("盟") || trimmed.endsWith("自治州") ||
            trimmed.endsWith("市")
        ) {
            return trimmed
        }
        return "${trimmed}市"
    }

    /** 完整区县名 */
    fun normalizeArea(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.endsWith("区") || trimmed.endsWith("县") ||
            trimmed.endsWith("市") || trimmed.endsWith("旗") ||
            trimmed.endsWith("自治县") || trimmed.endsWith("自治旗")
        ) {
            return trimmed
        }
        // 默认补「区」：这是绝大多数区县的后缀
        return "${trimmed}区"
    }

    private fun load(context: Context): List<AreaNode> {
        cached?.let { return it }
        return synchronized(this) {
            cached?.let { return it }
            val json = context.resources.openRawResource(R.raw.pca_code).bufferedReader().use { it.readText() }
            val type = object : TypeToken<List<AreaNode>>() {}.type
            val parsed = Gson().fromJson<List<AreaNode>>(json, type)
            cached = parsed
            parsed
        }
    }

    private val DIRECT_CITIES = setOf("北京市", "天津市", "上海市", "重庆市", "香港特别行政区", "澳门特别行政区")
}

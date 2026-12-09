package com.nikkor.fmount.ui

import com.nikkor.fmount.data.Lens
import com.nikkor.fmount.ui.theme.GenOrder
import com.nikkor.fmount.ui.theme.Web
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

enum class Tri(val label: String) {
  ALL("全部"),
  YES("是"),
  NO("否"),
}

enum class LensTab(val label: String) {
  NIKON("原厂镜头"),
  THIRD("副厂镜头"),
  DESIGNERS("设计师"),
}

/** 可排序字段，与网页 COLS 里 `s:true` 的列一致。 */
enum class SortKey(val label: String) {
  ID("#"),
  NAME("型号"),
  GEN("世代"),
  FOCAL("焦段"),
  FRAME("画幅"),
  AP("光圈"),
  FILTER("口径"),
  WEIGHT("重量 g"),
  START("发布"),
  END("停产"),
}

data class FocalPreset(val label: String, val min: Float, val max: Float)

data class WeightPreset(val label: String, val min: Float, val max: Float)

val ApPresets =
  listOf("1.2", "1.4", "1.8", "2", "2.5", "2.8", "3.3", "3.5", "4", "4.5", "5", "5.6", "8", "9.5", "11")

val FocalPresets =
  listOf(
    FocalPreset("广角 ≤35", 0f, 35f),
    FocalPreset("标准 35–85", 35f, 85f),
    FocalPreset("中长焦 85–200", 85f, 200f),
    FocalPreset("长焦 >200", 200f, 9999f),
  )

val WeightPresets =
  listOf(
    WeightPreset("≤500", 0f, 500f),
    WeightPreset("500–1000", 500f, 1000f),
    WeightPreset("1000–2000", 1000f, 2000f),
    WeightPreset(">2000", 2000f, 99999f),
  )

val DiameterPresets = listOf("52", "62", "67", "72", "77", "82", "95")

val YearPresets =
  listOf(
    "1959–1979",
    "1980–1999",
    "2000–2009",
    "2010–2030",
  )

val NikkorTiers = listOf("顶级专业", "专业", "高端", "消费", "入门", "特殊用途")

private fun numText(value: Float?): String =
  when {
    value == null -> ""
    value % 1f == 0f -> value.toInt().toString()
    else -> value.toString()
  }

/**
 * 与网页 `state` 一一对应：世代/类型/定位/品牌为多选集合，AF/VR/金圈为三态，
 * 焦距/重量/口径/年份为区间，光圈为精确值。
 */
data class FilterState(
  val query: String = "",
  val brands: Set<String> = emptySet(),
  val gens: Set<String> = emptySet(),
  val classes: Set<String> = emptySet(),
  val tiers: Set<String> = emptySet(),
  val af: Tri = Tri.ALL,
  val vr: Tri = Tri.ALL,
  val gold: Tri = Tri.ALL,
  val focalMin: String = "",
  val focalMax: String = "",
  val weightMin: String = "",
  val weightMax: String = "",
  val diameterMin: String = "",
  val diameterMax: String = "",
  val apertureValue: String = "",
  val yearMin: String = "",
  val yearMax: String = "",
) {
  val activeCount: Int
    get() =
      listOf(
          brands.isNotEmpty(),
          gens.isNotEmpty(),
          classes.isNotEmpty(),
          tiers.isNotEmpty(),
          af != Tri.ALL,
          vr != Tri.ALL,
          gold != Tri.ALL,
          focalMin.isNotBlank() || focalMax.isNotBlank(),
          weightMin.isNotBlank() || weightMax.isNotBlank(),
          diameterMin.isNotBlank() || diameterMax.isNotBlank(),
          apertureValue.isNotBlank(),
          yearMin.isNotBlank() || yearMax.isNotBlank(),
        )
        .count { it }

  private fun floatOrNull(text: String): Float? =
    text.trim().let { if (it.isEmpty()) null else it.toFloatOrNull() }

  fun matches(lens: Lens): Boolean {
    if (gens.isNotEmpty() && lens.gen !in gens) return false
    if (classes.isNotEmpty() && lens.cls !in classes) return false
    if (brands.isNotEmpty() && lens.brand !in brands) return false
    if (tiers.isNotEmpty() && lens.tier !in tiers) return false
    if (af != Tri.ALL && (lens.af == "是") != (af == Tri.YES)) return false
    if (vr != Tri.ALL && (lens.vr == "是") != (vr == Tri.YES)) return false
    if (gold != Tri.ALL && (lens.gold == "是") != (gold == Tri.YES)) return false

    val ap = floatOrNull(apertureValue)
    if (ap != null) {
      val value = lens.apNum ?: return false
      if (abs(value - ap) > 1e-6f) return false
    }

    val yMin = floatOrNull(yearMin)
    val yMax = floatOrNull(yearMax)
    if (yMin != null || yMax != null) {
      val year = lens.startYear ?: return false
      if (yMin != null && year < yMin) return false
      if (yMax != null && year > yMax) return false
    }

    val fMin = floatOrNull(focalMin)
    val fMax = floatOrNull(focalMax)
    if (fMin != null && lens.span.second < fMin) return false
    if (fMax != null && lens.span.first > fMax) return false

    val wMin = floatOrNull(weightMin)
    val wMax = floatOrNull(weightMax)
    if (wMin != null || wMax != null) {
      val w = lens.weightNum ?: return false
      if (wMin != null && w < wMin) return false
      if (wMax != null && w > wMax) return false
    }

    val dMin = floatOrNull(diameterMin)
    val dMax = floatOrNull(diameterMax)
    if (dMin != null || dMax != null) {
      val d = lens.filterNum ?: return false
      if (dMin != null && d < dMin) return false
      if (dMax != null && d > dMax) return false
    }

    if (query.isNotBlank()) {
      val needle = query.trim().lowercase()
      val haystack =
        listOf(lens.name, lens.nick, lens.feat, lens.naming, lens.note, lens.gen, lens.tier, lens.brand)
          .joinToString(" ")
          .lowercase()
      if (!haystack.contains(needle)) return false
    }
    return true
  }

  /** 让预设芯片高亮：当前区间恰好等于预设值时点亮。 */
  fun focalPresetActive(preset: FocalPreset): Boolean =
    floatOrNull(focalMin) == preset.min && floatOrNull(focalMax) == preset.max

  fun weightPresetActive(preset: WeightPreset): Boolean =
    floatOrNull(weightMin) == preset.min && floatOrNull(weightMax) == preset.max

  fun diameterPresetActive(value: String): Boolean {
    val target = value.toFloatOrNull() ?: return false
    return floatOrNull(diameterMin) == target && floatOrNull(diameterMax) == target
  }

  fun yearPresetActive(preset: String): Boolean {
    val parts = preset.split("–")
    return floatOrNull(yearMin) == parts[0].toFloatOrNull() &&
      floatOrNull(yearMax) == parts[1].toFloatOrNull()
  }

  fun withFocalPreset(preset: FocalPreset): FilterState =
    copy(focalMin = numText(preset.min), focalMax = numText(preset.max))

  fun withWeightPreset(preset: WeightPreset): FilterState =
    copy(weightMin = numText(preset.min), weightMax = numText(preset.max))

  fun withDiameterPreset(value: String): FilterState =
    copy(diameterMin = value, diameterMax = value)

  fun withYearPreset(preset: String): FilterState {
    val parts = preset.split("–")
    return copy(yearMin = parts[0], yearMax = parts[1])
  }

  fun withAperturePreset(value: String): FilterState = copy(apertureValue = value)

  fun clearingRanges(): FilterState =
    copy(
      focalMin = "",
      focalMax = "",
      weightMin = "",
      weightMax = "",
      diameterMin = "",
      diameterMax = "",
      apertureValue = "",
      yearMin = "",
      yearMax = "",
    )
}

fun List<Lens>.filtered(state: FilterState): List<Lens> = filter { state.matches(it) }

private const val NULL_SORT = 1e15

/** 与网页 sortVal() 相同的取值规则，空值统一排到最后并按 id 兜底。 */
private fun sortValue(lens: Lens, key: SortKey): Double =
  when (key) {
    SortKey.ID -> lens.id.toDouble()
    SortKey.NAME -> 0.0 // 单独处理，避免把字符串塞进 Double
    SortKey.GEN -> GenOrder.indexOf(lens.gen).let { if (it < 0) GenOrder.size.toDouble() else it.toDouble() }
    SortKey.FOCAL -> (lens.span.first * 10000f + lens.span.second).toDouble()
    SortKey.FRAME -> if (lens.frame == "DX") 1.0 else 0.0
    SortKey.AP -> lens.apNum?.toDouble() ?: NULL_SORT
    SortKey.FILTER -> lens.filterNum?.toDouble() ?: NULL_SORT
    SortKey.WEIGHT -> lens.weightNum?.toDouble() ?: NULL_SORT
    SortKey.START -> lens.startYear?.toDouble() ?: NULL_SORT
    SortKey.END -> lens.endYear?.toDouble() ?: NULL_SORT
  }

fun List<Lens>.sortedByLens(key: SortKey, descending: Boolean): List<Lens> =
  sortedWith(
    Comparator { left, right ->
      if (key == SortKey.NAME) {
        val cmp =
          if (descending) right.name.lowercase().compareTo(left.name.lowercase())
          else left.name.lowercase().compareTo(right.name.lowercase())
        return@Comparator if (cmp != 0) cmp else left.id - right.id
      }
      val a = sortValue(left, key)
      val b = sortValue(right, key)
      val aNull = a >= NULL_SORT
      val bNull = b >= NULL_SORT
      when {
        aNull && bNull -> left.id - right.id
        aNull -> 1
        bNull -> -1
        else -> {
          val cmp = a.compareTo(b)
          val directed = if (descending) -cmp else cmp
          if (directed != 0) directed else left.id - right.id
        }
      }
    }
  )
/** 表格视图的列定义（顺序与网页 COLS 一致）。 */
data class TableColumn(
  val key: SortKey?,
  val label: String,
  val width: Float,
  val alignEnd: Boolean = false,
  val muted: Boolean = false,
)

val TableColumns =
  listOf(
    TableColumn(SortKey.ID, "#", 40f, alignEnd = true, muted = true),
    TableColumn(SortKey.NAME, "型号", 188f),
    TableColumn(SortKey.GEN, "世代", 64f),
    TableColumn(SortKey.FOCAL, "焦段", 74f, alignEnd = true),
    TableColumn(SortKey.FRAME, "画幅", 52f, alignEnd = true),
    TableColumn(SortKey.AP, "光圈", 58f, alignEnd = true),
    TableColumn(null, "光学结构", 96f, muted = true),
    TableColumn(SortKey.FILTER, "口径", 52f, alignEnd = true),
    TableColumn(SortKey.WEIGHT, "重量 g", 64f, alignEnd = true),
    TableColumn(null, "AF", 40f),
    TableColumn(null, "VR", 40f),
    TableColumn(null, "金圈", 56f),
    TableColumn(null, "外号", 88f, muted = true),
    TableColumn(SortKey.START, "发布", 74f, alignEnd = true),
    TableColumn(SortKey.END, "停产", 74f, alignEnd = true),
  )

val TableWidth: Float = TableColumns.sumOf { it.width.toDouble() }.toFloat()

/** 表格徽标颜色，供单元格使用。 */
object CellPalette {
  val dxBg = Color(0xFFFFE8E8)
  val dxFg = Color(0xFFD14343)
}



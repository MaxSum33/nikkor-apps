package com.nikkor.fmount.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Numeric helpers for the loosely formatted strings in the source data ("约 2016", "17–35", "—"). */
object Num {
  private val decimal = Regex("""\d+(?:\.\d+)?""")
  private val year = Regex("""(?:19|20)\d{2}""")

  fun firstOrNull(text: String): Float? = decimal.find(text)?.value?.toFloatOrNull()
  fun first(text: String): Float = firstOrNull(text) ?: 0f
  fun firstInt(text: String): Int = firstOrNull(text)?.toInt() ?: 0
  fun yearOrNull(text: String): Int? = year.find(text)?.value?.toIntOrNull()

  /** 5200 -> "5,200", matching the page's `toLocaleString("en-US")`. */
  fun grouped(value: Int): String {
    val digits = value.toString()
    val builder = StringBuilder()
    digits.forEachIndexed { index, char ->
      if (index > 0 && (digits.length - index) % 3 == 0) builder.append(',')
      builder.append(char)
    }
    return builder.toString()
  }
}

data class SerialRow(
  val factory: String,
  val start: String,
  val seen: String,
  val end: String,
  val qty: String,
  val date: String,
)

data class AccItem(val type: String, val name: String, val note: String)

data class Lens(
  val id: Int,
  val name: String,
  val gen: String,
  val brand: String,
  val aptype: String,
  val focal: String,
  val aperture: String,
  val optics: String,
  val filter: String,
  val weight: String,
  val af: String,
  val motor: String,
  val vr: String,
  val gold: String,
  val tier: String,
  val feat: String,
  val naming: String,
  val nick: String,
  val start: String,
  val end: String,
  val note: String,
  val cls: String,
  val review: String,
  val frame: String,
  val serialQty: String,
  val prodDates: String,
  val hood: String,
  val caseName: String,
  val serialRows: List<SerialRow>,
  val lensRarity: Int,
  val accItems: List<AccItem>,
  val designer: String,
  val designerSrc: String,
  val designerZh: String,
) {
  /** [广角端, 长焦端]; 定焦两者相同，缺失时 9999 排在最后。 */
  val span: Pair<Float, Float> =
    run {
      val numbers = Regex("""\d+(?:\.\d+)?""").findAll(focal).map { it.value.toFloat() }.toList()
      when {
        numbers.isEmpty() -> 9999f to 9999f
        numbers.size == 1 -> numbers[0] to numbers[0]
        else -> numbers.first() to numbers.last()
      }
    }

  val weightNum: Float? = Num.firstOrNull(weight)

  /** 后置滤镜与内置转塔不计入口径区间（与网页一致）。 */
  val filterNum: Float? =
    if (filter.isBlank() || filter.contains("后置") || filter.contains("内置")) null
    else Num.firstOrNull(filter)

  val apNum: Float? = Num.firstOrNull(aperture)
  val startYear: Int? = Num.yearOrNull(start)
  val endYear: Int? = Num.yearOrNull(end)

  val isGold: Boolean = gold == "是"
  val isAf: Boolean = af == "是"
  val hasVr: Boolean = vr == "是"
  val hasNick: Boolean = nick.isNotBlank() && nick !in setOf("无", "—", "-", "–")
  val label: String = if (brand.isNotBlank()) "$brand $name" else name

  val weightText: String = weightNum?.let { Num.grouped(it.toInt()) } ?: "—"
}

data class DesignerLens(val model: String, val gen: String, val src: String)

data class Designer(
  val name: String,
  val zh: String,
  val latin: String,
  val note: String,
  val lenses: List<DesignerLens>,
) {
  val displayName: String = zh.ifBlank { name }
}

data class LensDataSet(
  val nikon: List<Lens>,
  val thirdParty: List<Lens>,
  val designers: List<Designer>,
) {
  val thirdPartyBrands: List<String> =
    thirdParty.map { it.brand }.filter { it.isNotBlank() }.distinct().sorted()

  /** 「已标注设计者 N / M 支（x%）」 */
  val designerCoverage: Triple<Int, Int, Int>
    get() {
      val annotated = (nikon + thirdParty).count { it.designer.isNotBlank() }
      val total = nikon.size + thirdParty.size
      val percent = if (total == 0) 0 else Math.round(annotated * 100f / total)
      return Triple(annotated, total, percent)
    }

  fun findLens(model: String, gen: String): Lens? {
    val source = nikon + thirdParty
    return source.firstOrNull { it.name == model && (gen.isBlank() || it.gen == gen) }
  }
}

object LensRepository {

  fun load(context: Context): LensDataSet {
    val text = context.assets.open("lenses.json").bufferedReader().use { it.readText() }
    val root = JSONObject(text)
    return LensDataSet(
      nikon = parseLenses(root.getJSONArray("nk")),
      thirdParty = parseLenses(root.getJSONArray("tk")),
      designers = parseDesigners(root.getJSONArray("ds")),
    )
  }

  private fun str(o: JSONObject, key: String): String = if (o.isNull(key)) "" else o.optString(key, "")

  private fun parseLenses(array: JSONArray): List<Lens> = buildList(array.length()) {
    for (i in 0 until array.length()) {
      val o = array.getJSONObject(i)
      add(
        Lens(
          id = o.optInt("id", i + 1),
          name = str(o, "name"),
          gen = str(o, "gen"),
          brand = str(o, "brand"),
          aptype = str(o, "aptype"),
          focal = str(o, "focal"),
          aperture = str(o, "ap"),
          optics = str(o, "optics"),
          filter = str(o, "filter"),
          weight = str(o, "weight"),
          af = str(o, "af"),
          motor = str(o, "motor"),
          vr = str(o, "vr"),
          gold = str(o, "gold"),
          tier = str(o, "tier"),
          feat = str(o, "feat"),
          naming = str(o, "naming"),
          nick = str(o, "nick"),
          start = str(o, "start"),
          end = str(o, "end"),
          note = str(o, "note"),
          cls = str(o, "cls"),
          review = str(o, "review"),
          frame = str(o, "frame"),
          serialQty = str(o, "serial_qty"),
          prodDates = str(o, "prod_dates"),
          hood = str(o, "hood"),
          caseName = str(o, "case"),
          serialRows = parseSerialRows(o.optJSONArray("serial_rows")),
          lensRarity = o.optInt("lens_rarity", 0),
          accItems = parseAccItems(o.optJSONArray("acc_items")),
          designer = str(o, "designer"),
          designerSrc = str(o, "designer_src"),
          designerZh = str(o, "designer_zh"),
        ),
      )
    }
  }

  private fun parseSerialRows(array: JSONArray?): List<SerialRow> {
    if (array == null) return emptyList()
    return buildList(array.length()) {
      for (i in 0 until array.length()) {
        val o = array.getJSONObject(i)
        add(
          SerialRow(
            factory = str(o, "factory"),
            start = str(o, "start"),
            seen = str(o, "seen"),
            end = str(o, "end"),
            qty = str(o, "qty"),
            date = str(o, "date"),
          ),
        )
      }
    }
  }

  private fun parseAccItems(array: JSONArray?): List<AccItem> {
    if (array == null) return emptyList()
    return buildList(array.length()) {
      for (i in 0 until array.length()) {
        val o = array.getJSONObject(i)
        add(AccItem(type = str(o, "type"), name = str(o, "name"), note = str(o, "note")))
      }
    }
  }

  private fun parseDesigners(array: JSONArray): List<Designer> = buildList(array.length()) {
    for (i in 0 until array.length()) {
      val o = array.getJSONObject(i)
      val lenses = o.optJSONArray("lenses")
      val list = ArrayList<DesignerLens>()
      if (lenses != null) {
        for (j in 0 until lenses.length()) {
          val l = lenses.getJSONObject(j)
          list.add(DesignerLens(str(l, "model"), str(l, "gen"), str(l, "src")))
        }
      }
      add(Designer(str(o, "name"), str(o, "zh"), str(o, "latin"), str(o, "note"), list))
    }
  }
}

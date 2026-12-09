package com.nikkor.fmount.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/* ------------------------------------------------------------------ 相机 */

data class CameraVariant(
  val model: String,
  val start: String,
  val end: String,
  val coupling: String,
  val note: String,
  val meter: String,
  val iso: String,
  val shutter: String,
  val disp: String,
)

data class MountSupport(val standard: String, val support: String, val note: String)

data class Camera(
  val id: Int,
  val model: String,
  val series: String,
  val start: String,
  val end: String,
  val type: String,
  val coupling: String,
  val shutter: String,
  val modes: String,
  val shType: String,
  val iso: String,
  val meter: String,
  val ev: String,
  val disp: String,
  val comp: String,
  val ml: String,
  val ael: String,
  val st: String,
  val me: String,
  val sync: String,
  val power: String,
  val compat: String,
  val mp: String,
  val sensor: String,
  val battery: String,
  val nick: String,
  val note: String,
  val variants: List<CameraVariant>,
  val processor: String,
  val processorNote: String,
  val rarity: Int,
  val reliability: Int,
  val production: String,
  val issues: List<String>,
  val manual: String,
  val review: String,
  val mounts: List<MountSupport>,
) {
  val startYear: Int? = Num.yearOrNull(start)
  val endYear: Int? = Num.yearOrNull(end)
  val hasNick: Boolean = nick.isNotBlank() && nick !in setOf("无", "—", "-")
  val years: String =
    when {
      start.isBlank() && end.isBlank() -> "—"
      end.isBlank() || end in setOf("不详", "—", "-", "不明") -> "$start–"
      else -> "$start–$end"
    }
}

data class ThirdCamera(
  val brand: String,
  val model: String,
  val start: String,
  val end: String,
  val type: String,
  val mount: String,
  val shutter: String,
  val iso: String,
  val meter: String,
  val power: String,
  val mp: String,
  val sensor: String,
  val battery: String,
  val nick: String,
  val note: String,
  val issues: List<String>,
  val manual: String,
  val coupling: String,
  val shType: String,
  val vf: String,
  val screen: String,
  val weight: String,
  val size: String,
  val storage: String,
  val detailNote: String,
)

data class NikonosCamera(
  val model: String,
  val series: String,
  val start: String,
  val end: String,
  val mount: String,
  val shutter: String,
  val iso: String,
  val meter: String,
  val depth: String,
  val lens: String,
  val note: String,
)

data class IxCamera(
  val model: String,
  val start: String,
  val end: String,
  val mount: String,
  val frame: String,
  val shutter: String,
  val iso: String,
  val power: String,
  val lens: String,
  val note: String,
)

data class Rating(val rarity: Int, val reliability: Int, val production: String)

data class CameraDataSet(
  val cams: List<Camera>,
  val third: List<ThirdCamera>,
  val nikonos: List<NikonosCamera>,
  val ix: List<IxCamera>,
  val bodyAccessories: Map<String, List<AccItem>>,
  val seriesOrder: List<String>,
  val seriesColor: Map<String, String>,
  val couplings: List<String>,
  val ratings: Map<String, Rating>,
) {
  val allTypes: List<String> = cams.map { it.type }.distinct()
  val yearRange: IntRange =
    (cams.mapNotNull { it.startYear }.minOrNull() ?: 1959)..(cams.mapNotNull { it.endYear }.maxOrNull() ?: 2020)
}

/* ------------------------------------------------------------------ 配件 */

data class AccBody(val model: String, val series: String, val start: String)

data class AccPart(val name: String, val type: String, val note: String, val models: List<String>)

data class AccDataSet(
  val bodies: List<AccBody>,
  val accs: Map<String, List<AccItem>>,
  val parts: List<AccPart>,
) {
  val seriesList: List<String> = bodies.map { it.series }.distinct()
  val typeList: List<String> = parts.map { it.type }.distinct()
}

/* -------------------------------------------------------------- 说明书 */

data class ManualCam(val model: String, val series: String, val url: String, val src: String)

data class ManualAcc(val code: String, val type: String, val url: String, val src: String)

data class ManualDataSet(val cams: List<ManualCam>, val accs: List<ManualAcc>)

/* ------------------------------------------------------------------ 更多 */

data class Night(val no: String, val lens: String, val zh: String, val gd: String, val url: String)

data class ChangeLog(
  val version: String,
  val date: String,
  val current: Boolean,
  val title: String,
  val items: List<String>,
)

data class ReviewLens(val name: String, val gen: String, val year: String, val nick: String, val review: String)

data class ReviewCam(val model: String, val series: String, val start: String, val nick: String, val review: String)

data class MoreDataSet(
  val reviewLenses: List<ReviewLens>,
  val reviewCams: List<ReviewCam>,
  val nights: List<Night>,
  val changelog: List<ChangeLog>,
)

/* -------------------------------------------------------------- 解析层 */

object SiteRepository {

  private fun text(context: Context, asset: String): String =
    context.assets.open(asset).bufferedReader().use { it.readText() }

  private fun str(o: JSONObject, key: String): String = if (o.isNull(key)) "" else o.optString(key, "")

  private fun strings(o: JSONObject, key: String): List<String> {
    val array = o.optJSONArray(key) ?: return emptyList()
    return buildList(array.length()) { for (i in 0 until array.length()) add(array.optString(i, "")) }
      .filter { it.isNotBlank() }
  }

  fun loadCameras(context: Context): CameraDataSet {
    val root = JSONObject(text(context, "cameras.json"))

    val cams =
      root.getJSONArray("cams").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val variants =
              o.optJSONArray("variants")?.let { vs ->
                buildList(vs.length()) {
                  for (j in 0 until vs.length()) {
                    val v = vs.getJSONObject(j)
                    add(
                      CameraVariant(
                        model = str(v, "model"),
                        start = str(v, "start"),
                        end = str(v, "end"),
                        coupling = str(v, "coupling"),
                        note = str(v, "note"),
                        meter = str(v, "meter"),
                        iso = str(v, "iso"),
                        shutter = str(v, "shutter"),
                        disp = str(v, "disp"),
                      ),
                    )
                  }
                }
              } ?: emptyList()
            val mounts =
              o.optJSONArray("mounts")?.let { ms ->
                buildList(ms.length()) {
                  for (j in 0 until ms.length()) {
                    val m = ms.getJSONObject(j)
                    add(MountSupport(str(m, "k"), str(m, "s"), str(m, "note")))
                  }
                }
              } ?: emptyList()
            add(
              Camera(
                id = o.optInt("id", i + 1),
                model = str(o, "model"),
                series = str(o, "series"),
                start = str(o, "start"),
                end = str(o, "end"),
                type = str(o, "type"),
                coupling = str(o, "coupling"),
                shutter = str(o, "shutter"),
                modes = str(o, "modes"),
                shType = str(o, "shType"),
                iso = str(o, "iso"),
                meter = str(o, "meter"),
                ev = str(o, "ev"),
                disp = str(o, "disp"),
                comp = str(o, "comp"),
                ml = str(o, "ml"),
                ael = str(o, "ael"),
                st = str(o, "st"),
                me = str(o, "me"),
                sync = str(o, "sync"),
                power = str(o, "power"),
                compat = str(o, "compat"),
                mp = str(o, "mp"),
                sensor = str(o, "sensor"),
                battery = str(o, "battery"),
                nick = str(o, "nick"),
                note = str(o, "note"),
                variants = variants,
                processor = str(o, "processor"),
                processorNote = str(o, "processor_note"),
                rarity = o.optInt("rarity", 0),
                reliability = o.optInt("reliability", 0),
                production = str(o, "production"),
                issues = strings(o, "issues"),
                manual = str(o, "manual"),
                review = str(o, "review"),
                mounts = mounts,
              ),
            )
          }
        }
      }

    val third =
      root.getJSONArray("third").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(
              ThirdCamera(
                brand = str(o, "brand"),
                model = str(o, "model"),
                start = str(o, "start"),
                end = str(o, "end"),
                type = str(o, "type"),
                mount = str(o, "mount"),
                shutter = str(o, "shutter"),
                iso = str(o, "iso"),
                meter = str(o, "meter"),
                power = str(o, "power"),
                mp = str(o, "mp"),
                sensor = str(o, "sensor"),
                battery = str(o, "battery"),
                nick = str(o, "nick"),
                note = str(o, "note"),
                issues = strings(o, "issues"),
                manual = str(o, "manual"),
                coupling = str(o, "coupling"),
                shType = str(o, "shType"),
                vf = str(o, "vf"),
                screen = str(o, "screen"),
                weight = str(o, "weight"),
                size = str(o, "size"),
                storage = str(o, "storage"),
                detailNote = str(o, "detail_note"),
              ),
            )
          }
        }
      }

    val nikonos =
      root.getJSONArray("nikonos").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(
              NikonosCamera(
                model = str(o, "model"),
                series = str(o, "series"),
                start = str(o, "start"),
                end = str(o, "end"),
                mount = str(o, "mount"),
                shutter = str(o, "shutter"),
                iso = str(o, "iso"),
                meter = str(o, "meter"),
                depth = str(o, "depth"),
                lens = str(o, "lens"),
                note = str(o, "note"),
              ),
            )
          }
        }
      }

    val ix =
      root.getJSONArray("ix").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(
              IxCamera(
                model = str(o, "model"),
                start = str(o, "start"),
                end = str(o, "end"),
                mount = str(o, "mount"),
                frame = str(o, "frame"),
                shutter = str(o, "shutter"),
                iso = str(o, "iso"),
                power = str(o, "power"),
                lens = str(o, "lens"),
                note = str(o, "note"),
              ),
            )
          }
        }
      }

    val accs = parseAccMap(root.optJSONObject("accs"))

    val seriesOrder = root.optJSONArray("seriesOrder")?.let { array ->
      buildList(array.length()) { for (i in 0 until array.length()) add(array.optString(i, "")) }
    } ?: emptyList()

    val seriesColor = root.optJSONObject("seriesColor")?.let { obj ->
      buildMap { obj.keys().forEach { key -> put(key, obj.optString(key, "#69707D")) } }
    } ?: emptyMap()

    val couplings = root.optJSONArray("couplings")?.let { array ->
      buildList(array.length()) { for (i in 0 until array.length()) add(array.optString(i, "")) }
    } ?: emptyList()

    val ratings = root.optJSONObject("ratings")?.let { obj ->
      buildMap {
        obj.keys().forEach { key ->
          val r = obj.optJSONObject(key)
          if (r != null) {
            put(
              key,
              Rating(
                rarity = r.optInt("rarity", 0),
                reliability = r.optInt("reliability", 0),
                production = str(r, "production"),
              ),
            )
          }
        }
      }
    } ?: emptyMap()

    return CameraDataSet(
      cams = cams,
      third = third,
      nikonos = nikonos,
      ix = ix,
      bodyAccessories = accs,
      seriesOrder = seriesOrder,
      seriesColor = seriesColor,
      couplings = couplings,
      ratings = ratings,
    )
  }

  fun loadAcc(context: Context): AccDataSet {
    val root = JSONObject(text(context, "acc.json"))
    val bodies =
      root.getJSONArray("bodies").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(AccBody(str(o, "model"), str(o, "series"), str(o, "start")))
          }
        }
      }
    val parts =
      root.getJSONArray("parts").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(AccPart(str(o, "name"), str(o, "type"), str(o, "note"), strings(o, "models")))
          }
        }
      }
    return AccDataSet(bodies = bodies, accs = parseAccMap(root.optJSONObject("accs")), parts = parts)
  }

  fun loadManuals(context: Context): ManualDataSet {
    val root = JSONObject(text(context, "manuals.json"))
    val cams =
      root.getJSONArray("cams").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(ManualCam(str(o, "model"), str(o, "series"), str(o, "url"), str(o, "src")))
          }
        }
      }
    val accs =
      root.getJSONArray("accs").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(ManualAcc(str(o, "code"), str(o, "type"), str(o, "url"), str(o, "src")))
          }
        }
      }
    return ManualDataSet(cams = cams, accs = accs)
  }

  fun loadMore(context: Context): MoreDataSet {
    val root = JSONObject(text(context, "more.json"))
    val reviews = root.getJSONObject("reviews")
    val lenses =
      reviews.getJSONArray("lenses").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(ReviewLens(str(o, "name"), str(o, "gen"), str(o, "year"), str(o, "nick"), str(o, "review")))
          }
        }
      }
    val cams =
      reviews.getJSONArray("cams").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(ReviewCam(str(o, "model"), str(o, "series"), str(o, "start"), str(o, "nick"), str(o, "review")))
          }
        }
      }
    val nights =
      root.getJSONArray("nights").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(Night(str(o, "no"), str(o, "lens"), str(o, "zh"), str(o, "gd"), str(o, "url")))
          }
        }
      }
    val logs =
      root.getJSONArray("changelog").let { array ->
        buildList(array.length()) {
          for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            add(
              ChangeLog(
                version = str(o, "version"),
                date = str(o, "date"),
                current = o.optBoolean("current", false),
                title = str(o, "title"),
                items = strings(o, "items"),
              ),
            )
          }
        }
      }
    return MoreDataSet(reviewLenses = lenses, reviewCams = cams, nights = nights, changelog = logs)
  }

  private fun parseAccMap(obj: JSONObject?): Map<String, List<AccItem>> {
    if (obj == null) return emptyMap()
    return buildMap {
      obj.keys().forEach { key ->
        val array = obj.optJSONArray(key) ?: return@forEach
        val items =
          buildList(array.length()) {
            for (i in 0 until array.length()) {
              val o = array.getJSONObject(i)
              add(AccItem(type = str(o, "type"), name = str(o, "name"), note = str(o, "note")))
            }
          }
        put(key, items)
      }
    }
  }
}


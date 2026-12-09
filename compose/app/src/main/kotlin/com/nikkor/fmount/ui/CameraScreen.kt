package com.nikkor.fmount.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikkor.fmount.data.Camera
import com.nikkor.fmount.data.CameraDataSet
import com.nikkor.fmount.data.IxCamera
import com.nikkor.fmount.data.NikonosCamera
import com.nikkor.fmount.data.SiteRepository
import com.nikkor.fmount.data.ThirdCamera
import com.nikkor.fmount.ui.theme.Web
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class CamTab(val label: String) {
  TABLE("机身表"),
  TIMELINE("时间线"),
  RELIABILITY("可靠性"),
  OTHER("副厂与特殊"),
}

private enum class CamSort(val label: String) {
  MODEL("型号"),
  START("推出"),
  SERIES("系列"),
  MP("像素"),
}

@Composable
fun CameraScreen(current: SiteSection, onSelect: (SiteSection) -> Unit) {
  val context = LocalContext.current
  var data by remember { mutableStateOf<CameraDataSet?>(null) }
  LaunchedEffect(Unit) { data = withContext(Dispatchers.IO) { SiteRepository.loadCameras(context) } }

  var tab by rememberSaveable { mutableStateOf(CamTab.TABLE) }
  var query by rememberSaveable { mutableStateOf("") }
  var seriesSel by remember { mutableStateOf(setOf<String>()) }
  var typeSel by remember { mutableStateOf(setOf<String>()) }
  var coupleSel by remember { mutableStateOf(setOf<String>()) }
  var yearMin by rememberSaveable { mutableStateOf("") }
  var yearMax by rememberSaveable { mutableStateOf("") }
  var sortKey by rememberSaveable { mutableStateOf(CamSort.MODEL) }
  var descending by rememberSaveable { mutableStateOf(false) }
  var showFilters by remember { mutableStateOf(false) }
  var detail by remember { mutableStateOf<Camera?>(null) }
  var otherDetail by remember { mutableStateOf<Any?>(null) }

  val set = data
  val all = set?.cams ?: emptyList()

  val filtered =
    remember(all, query, seriesSel, typeSel, coupleSel, yearMin, yearMax) {
      all.filter { cam ->
        if (seriesSel.isNotEmpty() && cam.series !in seriesSel) return@filter false
        if (typeSel.isNotEmpty() && cam.type !in typeSel) return@filter false
        if (coupleSel.isNotEmpty() && cam.coupling !in coupleSel) return@filter false
        val yMin = yearMin.trim().toIntOrNull()
        val yMax = yearMax.trim().toIntOrNull()
        val sy = cam.startYear
        if (yMin != null && (sy == null || sy < yMin)) return@filter false
        if (yMax != null && (sy == null || sy > yMax)) return@filter false
        if (query.isNotBlank()) {
          val needle = query.trim().lowercase()
          val hay = listOf(cam.model, cam.series, cam.type, cam.coupling, cam.nick, cam.note, cam.compat)
            .joinToString(" ")
            .lowercase()
          if (!hay.contains(needle)) return@filter false
        }
        true
      }
    }

  val sorted =
    remember(filtered, sortKey, descending) {
      val comparator: Comparator<Camera> =
        when (sortKey) {
          CamSort.MODEL -> compareBy { it.model.lowercase() }
          CamSort.START -> compareBy { it.startYear ?: Int.MAX_VALUE }
          CamSort.SERIES -> compareBy({ it.series }, { it.model })
          CamSort.MP -> compareBy { com.nikkor.fmount.data.Num.first(it.mp) }
        }
      val ordered = filtered.sortedWith(comparator)
      if (descending) ordered.reversed() else ordered
    }

  val activeFilters =
    seriesSel.size + typeSel.size + coupleSel.size +
      (if (yearMin.isNotBlank() || yearMax.isNotBlank()) 1 else 0)

  Column(modifier = Modifier.fillMaxSize().background(Web.bg)) {
    SiteHeader(
      current = current,
      onSelect = onSelect,
      title = "尼康 F 卡口机身全表",
      subtitle = "1959–2020 · ${all.size} 台尼康机身 · ${set?.third?.size ?: 0} 台副厂 · 水下 ${set?.nikonos?.size ?: 0} 台",
      tools = {
        Spacer(Modifier.height(10.dp))
        SearchField(value = query, onValueChange = { query = it })
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          AccentButton(
            text = if (activeFilters > 0) "筛选 · $activeFilters" else "筛选",
            onClick = { showFilters = true },
          )
          HeaderButton(text = "重置") {
            query = ""
            seriesSel = emptySet()
            typeSel = emptySet()
            coupleSel = emptySet()
            yearMin = ""
            yearMax = ""
          }
          CamSortMenu(sortKey = sortKey, descending = descending) { key ->
            if (key == sortKey) descending = !descending else { sortKey = key; descending = false }
          }
          Spacer(Modifier.weight(1f))
          Text("当前 ${filtered.size} 台", color = Web.headerSub, fontSize = 12.sp)
        }
      },
    )

    PillTabs(CamTab.entries.map { it.label }, CamTab.entries.indexOf(tab)) { index ->
      tab = CamTab.entries[index]
    }

    when (tab) {
      CamTab.TABLE ->
        if (set == null) SectionLoading()
        else CameraTable(cams = sorted, seriesColor = set.seriesColor, onPick = { detail = it })
      CamTab.TIMELINE ->
        if (set == null) SectionLoading() else CameraTimeline(cams = sorted, seriesColor = set.seriesColor, onPick = { detail = it })
      CamTab.RELIABILITY ->
        if (set == null) SectionLoading() else CameraReliability(cams = all, onPick = { detail = it })
      CamTab.OTHER ->
        if (set == null) SectionLoading()
        else CameraOther(third = set.third, nikonos = set.nikonos, ix = set.ix, onPick = { otherDetail = it })
    }
  }

  if (showFilters && set != null) {
    CameraFilterSheet(
      seriesOrder = set.seriesOrder,
      types = set.allTypes,
      couplings = set.couplings,
      seriesSel = seriesSel,
      typeSel = typeSel,
      coupleSel = coupleSel,
      yearMin = yearMin,
      yearMax = yearMax,
      countFor = { s, t, c, y0, y1 ->
        all.count { cam ->
          (s.isEmpty() || cam.series in s) &&
            (t.isEmpty() || cam.type in t) &&
            (c.isEmpty() || cam.coupling in c) &&
            (y0.toIntOrNull()?.let { cam.startYear != null && cam.startYear >= it } ?: true) &&
            (y1.toIntOrNull()?.let { cam.startYear != null && cam.startYear <= it } ?: true)
        }
      },
      onDismiss = { showFilters = false },
      onApply = { s, t, c, y0, y1 ->
        seriesSel = s
        typeSel = t
        coupleSel = c
        yearMin = y0
        yearMax = y1
        showFilters = false
      },
    )
  }

  detail?.let { cam -> CameraDetailSheet(cam = cam, data = set, onDismiss = { detail = null }) }

  otherDetail?.let { item ->
    when (item) {
      is ThirdCamera -> ThirdCameraSheet(item) { otherDetail = null }
      is NikonosCamera -> NikonosSheet(item) { otherDetail = null }
      is IxCamera -> IxSheet(item) { otherDetail = null }
    }
  }
}

/* ------------------------------------------------------------- 机身表 */

@Composable
private fun CameraTable(cams: List<Camera>, seriesColor: Map<String, String>, onPick: (Camera) -> Unit) {
  if (cams.isEmpty()) {
    SectionEmpty("没有符合条件的机身，试试放宽筛选。")
    return
  }
  LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
    items(cams, key = { it.id }) { cam ->
      Column(
        modifier = Modifier.fillMaxWidth().background(Web.panel).clickable { onPick(cam) }.padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            Modifier.size(8.dp).clip(CircleShape)
              .background(parseColor(seriesColor[cam.series])),
          )
          Text(
            text = cam.model,
            color = Web.ink,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 8.dp).weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(cam.years, color = Web.muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Tag(cam.series)
          Tag(cam.type)
          Tag(cam.coupling)
          if (cam.hasNick) Text(cam.nick, color = Web.muted, fontSize = 11.sp, maxLines = 1)
          Spacer(Modifier.weight(1f))
          if (cam.mp != "—" && cam.mp.isNotBlank()) Text(cam.mp, color = Web.muted, fontSize = 11.sp)
        }
      }
      Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
    }
  }
}

/* ------------------------------------------------------------- 时间线 */

@Composable
private fun CameraTimeline(cams: List<Camera>, seriesColor: Map<String, String>, onPick: (Camera) -> Unit) {
  if (cams.isEmpty()) {
    SectionEmpty("没有符合条件的机身。")
    return
  }
  val minYear = 1959
  val maxYear = 2020
  val span = (maxYear - minYear).toFloat().coerceAtLeast(1f)

  LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
    item {
      Canvas(modifier = Modifier.fillMaxWidth().height(18.dp).padding(horizontal = 14.dp)) {
        val step = size.width / span
        for (year in minYear..maxYear step 10) {
          val x = (year - minYear) * step
          drawLine(Web.line, Offset(x, size.height * 0.55f), Offset(x, size.height), strokeWidth = 1f)
        }
      }
      Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
        for (year in minYear..maxYear step 10) {
          Text("$year", color = Web.muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
        }
      }
    }
    items(cams, key = { "t-${it.id}" }) { cam ->
      val start = (cam.startYear ?: minYear).coerceIn(minYear, maxYear)
      val end = (cam.endYear ?: maxYear).coerceIn(start, maxYear)
      Column(
        modifier = Modifier.fillMaxWidth().background(Web.panel).clickable { onPick(cam) }.padding(horizontal = 14.dp, vertical = 6.dp),
      ) {
        Text(cam.model, color = Web.ink, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp).padding(top = 3.dp)) {
          val step = size.width / span
          val x = (start - minYear) * step
          val w = ((end - start + 1) * step).coerceAtLeast(3f)
          drawRoundRect(
            color = Web.line,
            topLeft = Offset(0f, size.height / 2 - 3f),
            size = Size(size.width, 6f),
            cornerRadius = CornerRadius(3f, 3f),
          )
          drawRoundRect(
            color = parseColor(seriesColor[cam.series]),
            topLeft = Offset(x, size.height / 2 - 3f),
            size = Size(w, 6f),
            cornerRadius = CornerRadius(3f, 3f),
          )
        }
      }
      Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
    }
  }
}

/* ------------------------------------------------------------- 可靠性 */

@Composable
private fun CameraReliability(cams: List<Camera>, onPick: (Camera) -> Unit) {
  val ranked = cams.sortedWith(
    compareByDescending<Camera> { it.reliability }.thenByDescending { it.rarity }.thenBy { it.id },
  )
  LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
    item {
      Text(
        "可靠性来自公开资料共识，仅收录有把握的机型；产量为估算值。",
        color = Web.muted,
        fontSize = 11.5.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      )
    }
    items(ranked, key = { "r-${it.id}" }) { cam ->
      Row(
        modifier = Modifier.fillMaxWidth().background(Web.panel).clickable { onPick(cam) }
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(cam.model, color = Web.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1)
        Column(horizontalAlignment = Alignment.End) {
          Text("可靠 ${stars(cam.reliability)}", color = Web.ink2, fontSize = 10.5.sp)
          Text("稀有 ${stars(cam.rarity)}", color = Web.muted, fontSize = 10.5.sp)
        }
        Text(
          text = cam.production.ifBlank { "—" },
          color = Web.muted,
          fontSize = 10.5.sp,
          modifier = Modifier.width(78.dp).padding(start = 8.dp),
          maxLines = 1,
        )
      }
      Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
    }
  }
}

/* --------------------------------------------------------- 副厂与特殊 */

@Composable
private fun CameraOther(
  third: List<ThirdCamera>,
  nikonos: List<NikonosCamera>,
  ix: List<IxCamera>,
  onPick: (Any) -> Unit,
) {
  LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
    item { GroupLabel("副厂 F 卡口机身 · ${third.size} 台") }
    items(third) { cam ->
      SimpleRow(title = "${cam.brand} ${cam.model}", meta = "${cam.start}–${cam.end} · ${cam.mp} · ${cam.type}") { onPick(cam) }
    }
    item { GroupLabel("尼康水下机身 · ${nikonos.size} 台") }
    items(nikonos) { cam ->
      SimpleRow(title = cam.model, meta = "${cam.start}–${cam.end} · ${cam.depth} · ${cam.lens}") { onPick(cam) }
    }
    item { GroupLabel("IX（APS）系统 · ${ix.size} 台") }
    items(ix) { cam ->
      SimpleRow(title = cam.model, meta = "${cam.start}–${cam.end} · ${cam.frame} · ${cam.lens}") { onPick(cam) }
    }
  }
}

@Composable
private fun GroupLabel(text: String) {
  Text(
    text = text,
    color = Web.muted,
    fontSize = 11.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.6.sp,
    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
  )
}

@Composable
private fun SimpleRow(title: String, meta: String, onClick: () -> Unit) {
  Column(modifier = Modifier.fillMaxWidth().background(Web.panel).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp)) {
    Text(title, color = Web.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(meta, color = Web.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
  Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
}

/* ------------------------------------------------------------- 筛选面板 */

@Composable
private fun CamSortMenu(sortKey: CamSort, descending: Boolean, onSelect: (CamSort) -> Unit) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    HeaderButton(text = "${sortKey.label} ${if (descending) "↓" else "↑"} ▾") { expanded = true }
    androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      CamSort.entries.forEach { key ->
        androidx.compose.material3.DropdownMenuItem(
          text = { Text(key.label + if (key == sortKey) (if (descending) " ↓" else " ↑") else "", fontSize = 13.sp) },
          onClick = { onSelect(key); expanded = false },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CameraFilterSheet(
  seriesOrder: List<String>,
  types: List<String>,
  couplings: List<String>,
  seriesSel: Set<String>,
  typeSel: Set<String>,
  coupleSel: Set<String>,
  yearMin: String,
  yearMax: String,
  countFor: (Set<String>, Set<String>, Set<String>, String, String) -> Int,
  onDismiss: () -> Unit,
  onApply: (Set<String>, Set<String>, Set<String>, String, String) -> Unit,
) {
  var s by remember { mutableStateOf(seriesSel) }
  var t by remember { mutableStateOf(typeSel) }
  var c by remember { mutableStateOf(coupleSel) }
  var y0 by remember { mutableStateOf(yearMin) }
  var y1 by remember { mutableStateOf(yearMax) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val live = countFor(s, t, c, y0, y1)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Web.panel,
    contentColor = Web.ink,
  ) {
    Column(Modifier.fillMaxWidth()) {
      Column(
        Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
      ) {
        Text("筛选机身", color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
        SectionLabel("机身系列", Modifier.padding(top = 14.dp, bottom = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          seriesOrder.forEach { item ->
            Chip(text = item, on = item in s) { s = if (item in s) s - item else s + item }
          }
        }
        SectionLabel("类型", Modifier.padding(top = 14.dp, bottom = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          types.forEach { item ->
            Chip(text = item, on = item in t) { t = if (item in t) t - item else t + item }
          }
        }
        SectionLabel("卡口耦合", Modifier.padding(top = 14.dp, bottom = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          couplings.forEach { item ->
            Chip(text = item, on = item in c) { c = if (item in c) c - item else c + item }
          }
        }
        SectionLabel("推出年份", Modifier.padding(top = 14.dp, bottom = 8.dp))
        RangeRow(
          min = y0,
          max = y1,
          onMinChange = { y0 = it },
          onMaxChange = { y1 = it },
          minPlaceholder = "起始年",
          maxPlaceholder = "结束年",
        )
        Spacer(Modifier.height(18.dp))
      }
      Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        AccentButton(text = "显示 $live 台结果", modifier = Modifier.fillMaxWidth()) { onApply(s, t, c, y0, y1) }
      }
    }
  }
}

/* ------------------------------------------------------------- 详情 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CameraDetailSheet(cam: Camera, data: CameraDataSet?, onDismiss: () -> Unit) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val host = data?.bodyAccessories?.get(cam.model).orEmpty()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Web.panel,
    contentColor = Web.ink,
  ) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
      item {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
          Text(cam.model, color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
          Text(
            text = listOf(cam.series, cam.type, cam.years, cam.nick).filter { it.isNotBlank() }.joinToString(" · "),
            color = Web.muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 3.dp),
          )
          DividerLine(Web.line, Modifier.padding(top = 12.dp))
        }
      }
      item {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
          kv("推出 / 停产", cam.years)
          kv("卡口耦合", cam.coupling)
          kv("快门", cam.shutter)
          kv("快门类型", cam.shType)
          kv("曝光模式", cam.modes)
          kv("ISO", cam.iso)
          kv("测光", cam.meter)
          kv("曝光补偿", cam.comp)
          kv("取景显示", cam.disp)
          kv("多重曝光", cam.ml)
          kv("AE 锁", cam.ael)
          kv("自拍", cam.st)
          kv("反光镜预升", cam.me)
          kv("闪光同步", cam.sync)
          kv("电源", cam.power)
          if (cam.battery.isNotBlank()) kv("电池", cam.battery)
          if (cam.mp != "—" && cam.mp.isNotBlank()) kv("像素", cam.mp)
          if (cam.sensor != "—" && cam.sensor.isNotBlank()) kv("传感器", cam.sensor)
          if (cam.processor.isNotBlank()) kv("处理器", cam.processor + if (cam.processorNote.isNotBlank()) "（${cam.processorNote}）" else "")
          if (cam.compat.isNotBlank()) kv("镜头兼容", cam.compat)
          if (cam.production.isNotBlank()) kv("产量", cam.production)
          kv("罕见度", stars(cam.rarity))
          kv("可靠性", stars(cam.reliability))
          if (cam.note.isNotBlank()) kv("备注", cam.note)
        }
      }
      if (cam.variants.isNotEmpty()) {
        item { SubLabel("子型号 · ${cam.variants.size}") }
        items(cam.variants) { variant ->
          Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(variant.model, color = Web.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
              Spacer(Modifier.width(6.dp))
              Text("${variant.start}–${variant.end}", color = Web.muted, fontSize = 10.5.sp)
            }
            Text(variant.note, color = Web.ink2, fontSize = 11.5.sp, modifier = Modifier.padding(top = 2.dp))
            if (variant.meter.isNotBlank()) Text("测光 ${variant.meter}", color = Web.muted, fontSize = 10.5.sp)
          }
          DividerLine(Web.rowLine, Modifier.padding(horizontal = 18.dp))
        }
      }
      if (cam.mounts.isNotEmpty()) {
        item { SubLabel("卡口兼容矩阵") }
        item {
          Column(Modifier.padding(horizontal = 18.dp)) {
            cam.mounts.forEach { mount ->
              Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(mount.standard, color = Web.ink2, fontSize = 11.sp, modifier = Modifier.width(64.dp))
                Text(
                  mount.support,
                  color = when (mount.support) {
                    "完全" -> Web.yesText
                    "不支持" -> Web.dxText
                    else -> Web.goldText
                  },
                  fontSize = 11.sp,
                  modifier = Modifier.width(48.dp),
                )
                Text(mount.note, color = Web.muted, fontSize = 10.5.sp, modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }
      if (cam.issues.isNotEmpty()) {
        item { SubLabel("已知问题") }
        items(cam.issues) { issue ->
          Text("· $issue", color = Web.ink2, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 3.dp))
        }
      }
      if (host.isNotEmpty()) {
        item { SubLabel("原厂配件 · ${host.size} 件") }
        item {
          Column(Modifier.padding(horizontal = 18.dp)) {
            host.take(8).forEach { item ->
              Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Tag(item.type)
                Text(item.name, color = Web.ink2, fontSize = 11.5.sp, modifier = Modifier.padding(start = 6.dp).weight(1f))
              }
            }
            if (host.size > 8) Text("…… 其余 ${host.size - 8} 件见「配件」页", color = Web.muted, fontSize = 10.5.sp)
          }
        }
      }
      if (cam.manual.isNotBlank()) {
        item {
          Text(
            "查看说明书 →",
            color = Color(0xFF2F6BA8),
            fontSize = 12.5.sp,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp).clickable { openUrl(context, cam.manual) },
          )
        }
      }
      if (cam.review.isNotBlank()) {
        item {
          Text(
            "查看独立评测 →",
            color = Color(0xFF2F6BA8),
            fontSize = 12.5.sp,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp).clickable { openUrl(context, cam.review) },
          )
        }
      }
    }
  }
}

@Composable
private fun kv(label: String, value: String) {
  if (value.isBlank() || value == "—") return
  Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Text(label, color = Web.muted, fontSize = 12.sp, modifier = Modifier.width(96.dp))
    Text(value, color = Web.ink, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
  }
}

@Composable
private fun SubLabel(text: String) {
  Text(
    text = text,
    color = Web.muted,
    fontSize = 11.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.6.sp,
    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp),
  )
}

/* ------------------------------------------------- 副厂 / 水下 / IX 详情 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThirdCameraSheet(cam: ThirdCamera, onDismiss: () -> Unit) {
  val context = LocalContext.current
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(true), containerColor = Web.panel) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp)) {
      Text("${cam.brand} ${cam.model}", color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
      Text("${cam.start}–${cam.end} · ${cam.type} · ${cam.mp}", color = Web.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
      DividerLine(Web.line, Modifier.padding(vertical = 10.dp))
      kv("卡口", cam.mount)
      kv("快门", cam.shutter)
      kv("快门类型", cam.shType)
      kv("ISO", cam.iso)
      kv("测光", cam.meter)
      kv("取景器", cam.vf)
      kv("屏幕", cam.screen)
      kv("像素", cam.mp)
      kv("传感器", cam.sensor)
      kv("电源", cam.power)
      kv("电池", cam.battery)
      kv("重量", cam.weight)
      kv("尺寸", cam.size)
      kv("存储", cam.storage)
      kv("备注", cam.note)
      if (cam.detailNote.isNotBlank()) kv("细节", cam.detailNote)
      if (cam.issues.isNotEmpty()) {
        Text("已知问题", color = Web.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
        cam.issues.forEach { Text("· $it", color = Web.ink2, fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp)) }
      }
      if (cam.manual.isNotBlank()) {
        Text("说明书 →", color = Color(0xFF2F6BA8), fontSize = 12.5.sp, modifier = Modifier.padding(top = 10.dp).clickable { openUrl(context, cam.manual) })
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NikonosSheet(cam: NikonosCamera, onDismiss: () -> Unit) {
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(true), containerColor = Web.panel) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
      Text(cam.model, color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
      Text("${cam.start}–${cam.end} · ${cam.mount}", color = Web.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
      DividerLine(Web.line, Modifier.padding(vertical = 10.dp))
      kv("快门", cam.shutter)
      kv("ISO", cam.iso)
      kv("测光", cam.meter)
      kv("耐压", cam.depth)
      kv("镜头", cam.lens)
      kv("备注", cam.note)
      Spacer(Modifier.height(24.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IxSheet(cam: IxCamera, onDismiss: () -> Unit) {
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(true), containerColor = Web.panel) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
      Text(cam.model, color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
      Text("${cam.start}–${cam.end} · ${cam.frame}", color = Web.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
      DividerLine(Web.line, Modifier.padding(vertical = 10.dp))
      kv("卡口", cam.mount)
      kv("快门", cam.shutter)
      kv("ISO", cam.iso)
      kv("电源", cam.power)
      kv("镜头", cam.lens)
      kv("备注", cam.note)
      Spacer(Modifier.height(24.dp))
    }
  }
}

private fun parseColor(hex: String?): Color =
  if (hex.isNullOrBlank()) Web.muted
  else runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Web.muted)


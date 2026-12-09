package com.nikkor.fmount.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikkor.fmount.data.Designer
import com.nikkor.fmount.data.Lens
import com.nikkor.fmount.data.LensDataSet
import com.nikkor.fmount.ui.theme.GenOrder
import com.nikkor.fmount.ui.theme.Web
import com.nikkor.fmount.ui.theme.genColor

private enum class ViewMode(val label: String) {
  LIST("列表"),
  TABLE("表格"),
}

@Composable
fun LensTableScreen(data: LensDataSet, current: SiteSection, onSelect: (SiteSection) -> Unit) {
  val context = LocalContext.current
  var tab by rememberSaveable { mutableStateOf(LensTab.NIKON) }
  var query by rememberSaveable { mutableStateOf("") }
  var filters by remember { mutableStateOf(FilterState()) }
  var sortKey by rememberSaveable { mutableStateOf(SortKey.ID) }
  var descending by rememberSaveable { mutableStateOf(false) }
  var viewMode by rememberSaveable { mutableStateOf(ViewMode.LIST) }
  var showFilters by remember { mutableStateOf(false) }
  var detail by remember { mutableStateOf<Lens?>(null) }
  var designerDetail by remember { mutableStateOf<Designer?>(null) }

  val effectiveFilters = filters.copy(query = query)
  val source = if (tab == LensTab.THIRD) data.thirdParty else data.nikon
  val results =
    remember(source, effectiveFilters, sortKey, descending) {
      source.filtered(effectiveFilters).sortedByLens(sortKey, descending)
    }

  val genCounts = remember(results) { results.groupingBy { it.gen }.eachCount() }

  val genOrder = remember(results) {
    val extras = results.map { it.gen }.distinct().filter { it !in GenOrder }
    GenOrder.filter { gen -> genCounts.containsKey(gen) } + extras
  }

  val genOptions = remember(tab, source) {
    val counts = source.groupingBy { it.gen }.eachCount()
    if (tab == LensTab.THIRD) counts.entries.sortedByDescending { it.value }.map { it.key }
    else GenOrder.filter { counts.containsKey(it) } + counts.keys.filter { it !in GenOrder }
  }

  val title =
    when (tab) {
      LensTab.NIKON -> "尼康 F 卡口原厂镜头全表"
      LensTab.THIRD -> "尼康 F 卡口副厂镜头"
      LensTab.DESIGNERS -> "尼康 F 卡口镜头设计师"
    }

  val subtitle =
    when (tab) {
      LensTab.NIKON -> "1959–2020 · ${data.nikon.size} 支 · Nikon / NIKKOR 自产"
      LensTab.THIRD -> "${data.thirdParty.size} 支第三方镜头 · 适马 / 腾龙 / 图丽 / 蔡司 / 三阳等"
      LensTab.DESIGNERS -> "${data.designers.size} 位设计师 · 千夜一夜"
    }

  CompositionLocalProvider(LocalDataSet provides data) {
    Column(modifier = Modifier.fillMaxSize().background(Web.bg)) {
      Header(
        current = current,
        onSelect = onSelect,
        title = title,
        subtitle = subtitle,
        query = query,
        onQueryChange = { query = it },
        filterCount = effectiveFilters.activeCount,
        showSort = tab != LensTab.DESIGNERS,
        sortKey = sortKey,
        descending = descending,
        onSort = { key, asc -> sortKey = key; descending = asc },
        onFilter = { showFilters = true },
        onExport = { exportCsv(context, results) },
        onReset = {
          query = ""
          filters = FilterState()
          sortKey = SortKey.ID
          descending = false
        },
      )

      TabsRow(
        current = tab,
        onSelect = { tab = it },
        showViewToggle = tab != LensTab.DESIGNERS,
        viewMode = viewMode,
        onViewModeChange = { viewMode = it },
      )

      when (tab) {
        LensTab.DESIGNERS ->
          DesignerList(
            designers = data.designers,
            query = query,
            dataSet = data,
            onPickLens = { detail = it },
            onPickDesigner = { designerDetail = it },
          )
        else -> {
          if (viewMode == ViewMode.LIST) {
            StatLine(
              shown = results.size,
              total = source.size,
              golds = results.count { it.isGold },
              vrs = results.count { it.hasVr },
              manual = results.count { !it.isAf },
            )
            GenBar(
              counts = genCounts,
              order = genOrder,
              modifier = Modifier.padding(horizontal = 16.dp),
              onGenClick = { gen -> filters = filters.copy(gens = filters.gens.toggle(gen)) },
            )
            Spacer(Modifier.height(10.dp))
            LensList(lenses = results, onPick = { detail = it })
          } else {
            TableInfoBar(
              shown = results.size,
              total = source.size,
              onSortHint = "点击表头排序",
            )
            LensTableView(
              lenses = results,
              sortKey = sortKey,
              descending = descending,
              onSort = { key -> if (key == sortKey) descending = !descending else { sortKey = key; descending = false } },
              onPick = { detail = it },
            )
          }
        }
      }
    }
  }

  if (showFilters) {
    FilterSheet(
      state = effectiveFilters,
      isThirdParty = tab == LensTab.THIRD,
      brands = data.thirdPartyBrands,
      genOptions = genOptions,
      countFor = { draft -> source.count { draft.matches(it) } },
      onDismiss = { showFilters = false },
      onApply = { updated ->
        query = updated.query
        filters = updated
        showFilters = false
      },
    )
  }

  detail?.let { lens -> LensDetailSheet(lens = lens, onDismiss = { detail = null }) }

  designerDetail?.let { designer ->
    DesignerDetailSheet(designer = designer, onDismiss = { designerDetail = null }, onPickLens = { detail = it })
  }
}

private fun Set<String>.toggle(value: String): Set<String> =
  if (value in this) this - value else this + value

@Composable
private fun Header(
  current: SiteSection,
  onSelect: (SiteSection) -> Unit,
  title: String,
  subtitle: String,
  query: String,
  onQueryChange: (String) -> Unit,
  filterCount: Int,
  showSort: Boolean,
  sortKey: SortKey,
  descending: Boolean,
  onSort: (SortKey, Boolean) -> Unit,
  onFilter: () -> Unit,
  onExport: () -> Unit,
  onReset: () -> Unit,
) {
  SiteHeader(
    current = current,
    onSelect = onSelect,
    title = title,
    subtitle = subtitle,
    tools = {
      Spacer(Modifier.height(10.dp))
      SearchField(value = query, onValueChange = onQueryChange)
      Spacer(Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AccentButton(text = if (filterCount > 0) "筛选 · $filterCount" else "筛选", onClick = onFilter)
        HeaderButton(text = "重置", onClick = onReset)
        HeaderButton(text = "导出", onClick = onExport)
        Spacer(Modifier.weight(1f))
        if (showSort) {
          SortMenu(sortKey = sortKey, descending = descending, onSelect = onSort)
        }
      }
    },
  )
}

@Composable
private fun TabsRow(
  current: LensTab,
  onSelect: (LensTab) -> Unit,
  showViewToggle: Boolean,
  viewMode: ViewMode,
  onViewModeChange: (ViewMode) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier =
        Modifier.clip(RoundedCornerShape(12.dp))
          .background(Color(0xFFECEEF2))
          .padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      LensTab.entries.forEach { tab ->
        val selected = tab == current
        val shape = RoundedCornerShape(9.dp)
        Box(
          modifier =
            Modifier.shadow(if (selected) 1.dp else 0.dp, shape)
              .clip(shape)
              .background(if (selected) Color.White else Color.Transparent)
              .clickable { onSelect(tab) }
              .padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
          Text(
            text = tab.label,
            color = if (selected) Color(0xFF15171C) else Color(0xFF5A626E),
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
          )
        }
      }
    }
    Spacer(Modifier.weight(1f))
    if (showViewToggle) {
      Row(
        modifier =
          Modifier.clip(RoundedCornerShape(9.dp))
            .background(Web.chip)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        ViewMode.entries.forEach { mode ->
          val selected = mode == viewMode
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(7.dp))
                .background(if (selected) Color.White else Color.Transparent)
                .clickable { onViewModeChange(mode) }
                .padding(horizontal = 10.dp, vertical = 5.dp),
          ) {
            Text(
              text = mode.label,
              color = if (selected) Color(0xFF15171C) else Color(0xFF4B515C),
              fontSize = 12.sp,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StatLine(shown: Int, total: Int, golds: Int, vrs: Int, manual: Int) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp),
    verticalAlignment = Alignment.Bottom,
  ) {
    Text("当前 ", color = Web.muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 1.dp))
    Text("$shown", color = Web.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Text(" 支 / 共 $total 支", color = Web.muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 1.dp))
    Spacer(Modifier.weight(1f))
    Text(
      text = "金圈 $golds · 带 VR $vrs · 手动 $manual",
      color = Web.muted,
      fontSize = 12.sp,
      modifier = Modifier.padding(bottom = 1.dp),
    )
  }
}

@Composable
private fun TableInfoBar(shown: Int, total: Int, onSortHint: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp),
    verticalAlignment = Alignment.Bottom,
  ) {
    Text("当前 ", color = Web.muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 1.dp))
    Text("$shown", color = Web.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Text(" 支 / 共 $total 支", color = Web.muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 1.dp))
    Spacer(Modifier.weight(1f))
    Text(onSortHint, color = Web.muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 1.dp))
  }
}

@Composable
private fun LensList(lenses: List<Lens>, onPick: (Lens) -> Unit) {
  if (lenses.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
      Text("没有符合条件的镜头，试试放宽筛选。", color = Web.muted, fontSize = 13.sp)
    }
    return
  }
  LazyColumn(
    modifier = Modifier.fillMaxSize().navigationBarsPadding(),
    contentPadding = PaddingValues(bottom = 16.dp),
  ) {
    itemsIndexed(items = lenses, key = { _, lens -> lens.id }) { index, lens ->
      LensRow(lens = lens, index = index, onClick = { onPick(lens) })
    }
  }
}

@Composable
private fun LensRow(lens: Lens, index: Int, onClick: () -> Unit) {
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .background(if (index % 2 == 1) Web.evenRow else Web.panel)
        .clickable { onClick() }
        .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Row(verticalAlignment = Alignment.Top) {
      Text(
        text = "${lens.id}",
        color = Web.muted,
        fontSize = 11.sp,
        modifier = Modifier.width(30.dp).padding(top = 2.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text =
              buildAnnotatedString {
                withStyle(SpanStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = Web.ink)) {
                  append(lens.name)
                }
                if (lens.hasNick) {
                  withStyle(SpanStyle(fontSize = 11.sp, color = Web.muted)) { append("  " + lens.nick) }
                }
              },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = "f/${lens.aperture}",
            color = Web.ink2,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp),
          )
        }
        Spacer(Modifier.height(5.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          GenTag(lens.gen)
          if (lens.frame == "DX") Tag("DX", Web.dxBg, Web.dxText)
          Text("${lens.focal}mm", color = Web.muted, fontSize = 11.sp)
          if (lens.weightNum != null) Text("${lens.weightText}g", color = Web.muted, fontSize = 11.sp)
          if (lens.filterNum != null) Text("⌀${lens.filter}", color = Web.muted, fontSize = 11.sp)
          if (lens.isGold) GoldTag()
          YesTag("VR", lens.hasVr)
          if (!lens.isAf) Tag("MF")
          Spacer(Modifier.weight(1f))
          Text(lens.start, color = Web.muted, fontSize = 11.sp, maxLines = 1)
        }
      }
    }
  }
  Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
}

/* ------------------------------ 表格视图 ------------------------------ */

@Composable
private fun LensTableView(
  lenses: List<Lens>,
  sortKey: SortKey,
  descending: Boolean,
  onSort: (SortKey) -> Unit,
  onPick: (Lens) -> Unit,
) {
  if (lenses.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
      Text("没有符合条件的镜头，试试放宽筛选。", color = Web.muted, fontSize = 13.sp)
    }
    return
  }
  val hScroll = rememberScrollState()
  Box(modifier = Modifier.fillMaxSize().horizontalScroll(hScroll)) {
    Column(modifier = Modifier.width(TableWidth.dp).fillMaxHeight()) {
      TableHeaderRow(sortKey = sortKey, descending = descending, onSort = onSort)
      LazyColumn(modifier = Modifier.weight(1f).navigationBarsPadding()) {
        itemsIndexed(items = lenses, key = { _, lens -> lens.id }) { index, lens ->
          TableBodyRow(lens = lens, index = index, onClick = { onPick(lens) })
        }
      }
    }
  }
}

@Composable
private fun TableHeaderRow(sortKey: SortKey, descending: Boolean, onSort: (SortKey) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().background(Web.thBg),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    TableColumns.forEach { column ->
      val key = column.key
      Row(
        modifier =
          Modifier.width(column.width.dp)
            .then(if (key != null) Modifier.clickable { onSort(key) } else Modifier)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (column.alignEnd) Arrangement.End else Arrangement.Start,
      ) {
        Text(
          text = column.label,
          color = Web.thText,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
        if (key != null) {
          Spacer(Modifier.width(2.dp))
          SortArrow(active = sortKey == key, descending = descending)
        }
      }
    }
  }
  Box(Modifier.fillMaxWidth().height(1.dp).background(Web.line))
}

@Composable
private fun TableBodyRow(lens: Lens, index: Int, onClick: () -> Unit) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(if (index % 2 == 1) Web.evenRow else Web.panel)
        .clickable { onClick() },
    verticalAlignment = Alignment.CenterVertically,
  ) {
    TableColumns.forEach { column ->
      Box(
        modifier = Modifier.width(column.width.dp).padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = if (column.alignEnd) Alignment.CenterEnd else Alignment.CenterStart,
      ) {
        when (column.key) {
          SortKey.ID -> CellText("${lens.id}", muted = true)
          SortKey.NAME ->
            Column {
              Text(
                text = lens.name,
                color = Web.ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (lens.hasNick) {
                Text(lens.nick, color = Web.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          SortKey.GEN -> GenTag(lens.gen)
          SortKey.FOCAL -> CellText(lens.focal)
          SortKey.FRAME ->
            if (lens.frame == "DX") Tag("DX", Web.dxBg, Web.dxText) else CellText(lens.frame)
          SortKey.AP -> CellText("f/${lens.aperture}")
          SortKey.FILTER -> CellText(lens.filter.ifBlank { "—" })
          SortKey.WEIGHT -> CellText(lens.weightText)
          SortKey.START -> CellText(lens.start.ifBlank { "—" })
          SortKey.END -> CellText(lens.end.ifBlank { "—" })
          else ->
            when (column.label) {
              "光学结构" -> CellText(lens.optics.ifBlank { "—" }, muted = true)
              "AF" -> YesCell(lens.isAf)
              "VR" -> YesCell(lens.hasVr)
              "金圈" -> if (lens.isGold) GoldTag() else CellText("—", muted = true)
              "外号" -> CellText(if (lens.hasNick) lens.nick else "—", muted = true)
              else -> CellText("")
            }
        }
      }
    }
  }
  Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
}

@Composable
private fun CellText(text: String, muted: Boolean = false) {
  Text(
    text = text,
    color = if (muted) Web.muted else Web.ink2,
    fontSize = 12.sp,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
  )
}

@Composable
private fun RowScope.TableCellWidth(width: Float, content: @Composable () -> Unit) {
  Box(Modifier.width(width.dp).padding(horizontal = 8.dp)) { content() }
}


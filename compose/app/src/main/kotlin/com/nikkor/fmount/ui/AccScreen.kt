package com.nikkor.fmount.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikkor.fmount.data.AccBody
import com.nikkor.fmount.data.AccDataSet
import com.nikkor.fmount.data.AccPart
import com.nikkor.fmount.data.SiteRepository
import com.nikkor.fmount.ui.theme.Web
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class AccTab(val label: String) {
  BODY("按机身"),
  PART("按配件"),
}

@Composable
fun AccScreen(current: SiteSection, onSelect: (SiteSection) -> Unit) {
  val context = LocalContext.current
  var data by remember { mutableStateOf<AccDataSet?>(null) }
  LaunchedEffect(Unit) { data = withContext(Dispatchers.IO) { SiteRepository.loadAcc(context) } }

  var tab by rememberSaveable { mutableStateOf(AccTab.BODY) }
  var query by rememberSaveable { mutableStateOf("") }
  var seriesSel by remember { mutableStateOf(setOf<String>()) }
  var typeSel by remember { mutableStateOf(setOf<String>()) }
  var showFilters by remember { mutableStateOf(false) }
  var bodyDetail by remember { mutableStateOf<AccBody?>(null) }
  var partDetail by remember { mutableStateOf<AccPart?>(null) }

  val set = data
  val bodies = set?.bodies.orEmpty()
  val parts = set?.parts.orEmpty()

  val filteredBodies = remember(bodies, query, seriesSel) {
    bodies.filter { body ->
      (seriesSel.isEmpty() || body.series in seriesSel) &&
        (query.isBlank() || (body.model + " " + body.series).lowercase().contains(query.trim().lowercase()))
    }
  }
  val filteredParts = remember(parts, query, typeSel) {
    parts.filter { part ->
      (typeSel.isEmpty() || part.type in typeSel) &&
        (query.isBlank() || (part.name + " " + part.type + " " + part.note).lowercase().contains(query.trim().lowercase()))
    }
  }

  val activeFilters = if (tab == AccTab.BODY) seriesSel.size else typeSel.size

  Column(modifier = Modifier.fillMaxSize().background(Web.bg)) {
    SiteHeader(
      current = current,
      onSelect = onSelect,
      title = "相机配件",
      subtitle = "${bodies.size} 台机身的配件树 · ${parts.size} 种配件",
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
          }
          Spacer(Modifier.weight(1f))
          Text(
            if (tab == AccTab.BODY) "当前 ${filteredBodies.size} 台" else "当前 ${filteredParts.size} 种",
            color = Web.headerSub,
            fontSize = 12.sp,
          )
        }
      },
    )

    PillTabs(AccTab.entries.map { it.label }, AccTab.entries.indexOf(tab)) { tab = AccTab.entries[it] }

    when {
      set == null -> SectionLoading()
      tab == AccTab.BODY ->
        LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
          items(filteredBodies) { body ->
            val count = set.accs[body.model]?.size ?: 0
            Row(
              modifier = Modifier.fillMaxWidth().background(Web.panel).clickable { bodyDetail = body }
                .padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(Modifier.weight(1f)) {
                Text(body.model, color = Web.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text("${body.series} · ${body.start}", color = Web.muted, fontSize = 11.sp)
              }
              Text("$count 件", color = Web.muted, fontSize = 11.sp)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
          }
        }
      else ->
        LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
          items(filteredParts) { part ->
            Column(
              modifier = Modifier.fillMaxWidth().background(Web.panel).clickable { partDetail = part }
                .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(part.name, color = Web.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Tag(part.type)
              }
              if (part.note.isNotBlank()) {
                Text(part.note, color = Web.muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
              }
              Text("适用 ${part.models.size} 台机身", color = Web.muted, fontSize = 10.5.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
          }
        }
    }
  }

  if (showFilters && set != null) {
    AccFilterSheet(
      tab = tab,
      seriesList = set.seriesList,
      typeList = set.typeList,
      seriesSel = seriesSel,
      typeSel = typeSel,
      onDismiss = { showFilters = false },
      onApply = { series, types ->
        seriesSel = series
        typeSel = types
        showFilters = false
      },
    )
  }

  bodyDetail?.let { body ->
    BodyAccSheet(body = body, items = set?.accs?.get(body.model).orEmpty()) { bodyDetail = null }
  }
  partDetail?.let { part ->
    PartSheet(part = part) { partDetail = null }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AccFilterSheet(
  tab: AccTab,
  seriesList: List<String>,
  typeList: List<String>,
  seriesSel: Set<String>,
  typeSel: Set<String>,
  onDismiss: () -> Unit,
  onApply: (Set<String>, Set<String>) -> Unit,
) {
  var series by remember { mutableStateOf(seriesSel) }
  var types by remember { mutableStateOf(typeSel) }
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(true),
    containerColor = Web.panel,
  ) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
      Text("筛选", color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
      SectionLabel("机身系列", Modifier.padding(top = 14.dp, bottom = 8.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        seriesList.forEach { item ->
          Chip(text = item, on = item in series) { series = if (item in series) series - item else series + item }
        }
      }
      SectionLabel("配件类型", Modifier.padding(top = 14.dp, bottom = 8.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        typeList.forEach { item ->
          Chip(text = item, on = item in types) { types = if (item in types) types - item else types + item }
        }
      }
      Spacer(Modifier.height(12.dp))
      AccentButton(text = "应用筛选", modifier = Modifier.fillMaxWidth()) { onApply(series, types) }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BodyAccSheet(body: AccBody, items: List<com.nikkor.fmount.data.AccItem>, onDismiss: () -> Unit) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(true),
    containerColor = Web.panel,
  ) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
      Text(body.model, color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
      Text("${body.series} · ${body.start} · ${items.size} 件原厂配件", color = Web.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
      items(items.groupBy { it.type }.toList()) { (type, group) ->
        Text(
          type,
          color = Web.muted,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp),
        )
        group.forEach { item ->
          Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp)) {
            Text(item.name, color = Web.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            if (item.note.isNotBlank()) Text(item.note, color = Web.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartSheet(part: AccPart, onDismiss: () -> Unit) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(true),
    containerColor = Web.panel,
  ) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
      Text(part.name, color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
      Text("${part.type} · 适用 ${part.models.size} 台机身", color = Web.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
      if (part.note.isNotBlank()) Text(part.note, color = Web.ink2, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
      items(part.models) { model ->
        Text(
          "· $model",
          color = Web.ink2,
          fontSize = 12.sp,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
        )
      }
    }
  }
}

package com.nikkor.fmount.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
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
import com.nikkor.fmount.data.ManualDataSet
import com.nikkor.fmount.data.SiteRepository
import com.nikkor.fmount.ui.theme.Web
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class ManualTab(val label: String) {
  CAM("相机说明书"),
  ACC("配件说明书"),
}

@Composable
fun ManualScreen(current: SiteSection, onSelect: (SiteSection) -> Unit) {
  val context = LocalContext.current
  var data by remember { mutableStateOf<ManualDataSet?>(null) }
  LaunchedEffect(Unit) { data = withContext(Dispatchers.IO) { SiteRepository.loadManuals(context) } }

  var tab by rememberSaveable { mutableStateOf(ManualTab.CAM) }
  var query by rememberSaveable { mutableStateOf("") }

  val set = data
  val cams = set?.cams.orEmpty().filter {
    query.isBlank() || (it.model + " " + it.series + " " + it.src).lowercase().contains(query.trim().lowercase())
  }
  val accs = set?.accs.orEmpty().filter {
    query.isBlank() || (it.code + " " + it.type + " " + it.src).lowercase().contains(query.trim().lowercase())
  }

  Column(modifier = Modifier.fillMaxSize().background(Web.bg)) {
    SiteHeader(
      current = current,
      onSelect = onSelect,
      title = "说明书下载",
      subtitle = "${set?.cams?.size ?: 0} 份相机说明书 · ${set?.accs?.size ?: 0} 份配件说明书 · 链接尼康官方 / Butkus",
      tools = {
        Spacer(Modifier.height(10.dp))
        SearchField(value = query, onValueChange = { query = it })
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HeaderButton(text = "清空搜索") { query = "" }
          Spacer(Modifier.weight(1f))
          Text(
            if (tab == ManualTab.CAM) "${cams.size} 份" else "${accs.size} 份",
            color = Web.headerSub,
            fontSize = 12.sp,
            modifier = Modifier.align(Alignment.CenterVertically),
          )
        }
      },
    )

    PillTabs(ManualTab.entries.map { it.label }, ManualTab.entries.indexOf(tab)) { tab = ManualTab.entries[it] }

    when {
      set == null -> SectionLoading()
      tab == ManualTab.CAM ->
        LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
          items(cams) { manual ->
            Row(
              modifier = Modifier.fillMaxWidth().background(Web.panel)
                .clickable { openUrl(context, manual.url) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(Modifier.weight(1f)) {
                Text(manual.model, color = Web.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text("${manual.series} · 来源 ${manual.src.ifBlank { "—" }}", color = Web.muted, fontSize = 11.sp)
              }
              Text("说明书 →", color = Web.link, fontSize = 11.5.sp)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
          }
        }
      else ->
        LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
          items(accs) { manual ->
            Row(
              modifier = Modifier.fillMaxWidth().background(Web.panel)
                .clickable { openUrl(context, manual.url) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(Modifier.weight(1f)) {
                Text(manual.code, color = Web.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text("${manual.type} · 来源 ${manual.src.ifBlank { "—" }}", color = Web.muted, fontSize = 11.sp)
              }
              Text("说明书 →", color = Web.link, fontSize = 11.5.sp)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
          }
        }
    }
  }
}

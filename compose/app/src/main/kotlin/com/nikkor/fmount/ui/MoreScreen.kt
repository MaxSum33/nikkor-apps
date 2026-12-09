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
import com.nikkor.fmount.data.MoreDataSet
import com.nikkor.fmount.data.SiteRepository
import com.nikkor.fmount.ui.theme.Web
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class MoreTab(val label: String) {
  REVIEW("评测链接"),
  NIGHT("一千零一夜"),
  LOG("更新日志"),
}

@Composable
fun MoreScreen(current: SiteSection, onSelect: (SiteSection) -> Unit) {
  val context = LocalContext.current
  var data by remember { mutableStateOf<MoreDataSet?>(null) }
  LaunchedEffect(Unit) { data = withContext(Dispatchers.IO) { SiteRepository.loadMore(context) } }

  var tab by rememberSaveable { mutableStateOf(MoreTab.REVIEW) }
  var query by rememberSaveable { mutableStateOf("") }
  var withLinkOnly by rememberSaveable { mutableStateOf(false) }

  val set = data

  Column(modifier = Modifier.fillMaxSize().background(Web.bg)) {
    SiteHeader(
      current = current,
      onSelect = onSelect,
      title = "更多内容",
      subtitle = "独立评测 · 千夜一夜 99 期 · 更新日志 ${set?.changelog?.size ?: 0} 版",
      tools = {
        when (tab) {
          MoreTab.REVIEW, MoreTab.NIGHT -> {
            Spacer(Modifier.height(10.dp))
            SearchField(value = query, onValueChange = { query = it })
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              if (tab == MoreTab.REVIEW) {
                HeaderButton(text = if (withLinkOnly) "只看有链接 ✓" else "只看有链接") { withLinkOnly = !withLinkOnly }
              }
              HeaderButton(text = "清空") { query = "" }
              Spacer(Modifier.weight(1f))
            }
          }
          MoreTab.LOG -> Spacer(Modifier.height(8.dp))
        }
      },
    )

    PillTabs(MoreTab.entries.map { it.label }, MoreTab.entries.indexOf(tab)) { tab = MoreTab.entries[it] }

    when {
      set == null -> SectionLoading()
      tab == MoreTab.REVIEW -> ReviewList(set, query, withLinkOnly) { url -> openUrl(context, url) }
      tab == MoreTab.NIGHT -> NightList(set, query, { url -> openUrl(context, url) })
      else -> ChangelogList(set, query)
    }
  }
}

@Composable
private fun ReviewList(data: MoreDataSet, query: String, withLinkOnly: Boolean, open: (String) -> Unit) {
  val needle = query.trim().lowercase()
  val lenses = data.reviewLenses.filter {
    (needle.isEmpty() || (it.name + " " + it.gen + " " + it.nick).lowercase().contains(needle)) &&
      (!withLinkOnly || it.review.isNotBlank())
  }
  val cams = data.reviewCams.filter {
    (needle.isEmpty() || (it.model + " " + it.series + " " + it.nick).lowercase().contains(needle)) &&
      (!withLinkOnly || it.review.isNotBlank())
  }

  LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
    item { ListHeader("机身评测 · ${cams.size} 台") }
    items(cams) { cam ->
      LinkRow(
        title = cam.model,
        meta = "${cam.series} · ${cam.start}${if (cam.nick.isNotBlank() && cam.nick != "无") " · " + cam.nick else ""}",
        link = cam.review,
        open = open,
      )
    }
    item { ListHeader("镜头评测 · ${lenses.size} 支") }
    items(lenses) { lens ->
      LinkRow(
        title = lens.name,
        meta = "${lens.gen} · ${lens.year}${if (lens.nick.isNotBlank() && lens.nick != "无") " · " + lens.nick else ""}",
        link = lens.review,
        open = open,
      )
    }
  }
}

@Composable
private fun LinkRow(title: String, meta: String, link: String, open: (String) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().background(Web.panel)
      .clickable(enabled = link.isNotBlank()) { open(link) }
      .padding(horizontal = 16.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f)) {
      Text(title, color = Web.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(meta, color = Web.muted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Text(if (link.isBlank()) "—" else "查看 →", color = if (link.isBlank()) Web.muted else Web.link, fontSize = 11.sp)
  }
  Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
}

@Composable
private fun ListHeader(text: String) {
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
private fun NightList(data: MoreDataSet, query: String, open: (String) -> Unit) {
  val needle = query.trim().lowercase()
  val nights = data.nights.filter {
    needle.isEmpty() || (it.no + " " + it.lens + " " + it.zh + " " + it.gd).lowercase().contains(needle)
  }
  LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
    item {
      Text(
        "尼康官方栏目「NIKKOR 千夜一夜物語」全部 ${data.nights.size} 期 · 点击「原文」前往尼康日本官网",
        color = Web.muted,
        fontSize = 11.5.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      )
    }
    items(nights) { night ->
      Column(
        modifier = Modifier.fillMaxWidth().background(Web.panel)
          .clickable { open(night.url) }
          .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(night.no, color = Web.accentDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(52.dp))
          Text(night.lens, color = Web.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
          if (night.url.isNotBlank()) Text("原文 →", color = Web.link, fontSize = 10.5.sp)
        }
        Text(night.zh, color = Web.ink2, fontSize = 11.5.sp, modifier = Modifier.padding(start = 52.dp, top = 2.dp))
        Text(
          night.gd,
          color = Web.muted,
          fontSize = 11.sp,
          lineHeight = 16.sp,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(start = 52.dp, top = 4.dp),
        )
      }
      Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
    }
  }
}

@Composable
private fun ChangelogList(data: MoreDataSet, query: String) {
  val needle = query.trim().lowercase()
  val logs = data.changelog.filter {
    needle.isEmpty() || (it.version + " " + it.title + " " + it.items.joinToString(" ")).lowercase().contains(needle)
  }
  LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
    item {
      Text(
        "网站数据版本：首个版本记为 beta0.01，之后每次迭代 +0.01。",
        color = Web.muted,
        fontSize = 11.5.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      )
    }
    item {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("App 1.0.0", color = Web.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
          Spacer(Modifier.width(6.dp))
          Tag("当前", Web.accentSoft, Web.goldText)
          Spacer(Modifier.weight(1f))
          Text("2026-12-09", color = Web.muted, fontSize = 10.sp)
        }
        Text(
          "Compose 版首发：五页资料库、镜头完整筛选与表格视图、相机时间线/可靠性、配件树与清单、说明书、评测与千夜一夜",
          color = Web.ink2,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
    }
    items(logs) { log ->
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(log.version, color = Web.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
          if (log.current) {
            Spacer(Modifier.width(6.dp))
            Tag("当前", Web.accentSoft, Web.goldText)
          }
          Spacer(Modifier.weight(1f))
          Text(log.date, color = Web.muted, fontSize = 10.sp)
        }
        Text(log.title, color = Web.ink2, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 4.dp))
        log.items.forEach { item ->
          Text("· $item", color = Web.muted, fontSize = 11.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp))
        }
      }
      Box(Modifier.fillMaxWidth().height(1.dp).background(Web.rowLine))
    }
  }
}


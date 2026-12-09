package com.nikkor.fmount.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikkor.fmount.ui.theme.Web

/** 网站顶部固定 5 项导航，顺序不可变。 */
enum class SiteSection(val label: String) {
  LENS("镜头"),
  CAMERA("相机"),
  ACC("配件"),
  MANUAL("说明书"),
  MORE("更多"),
}

/** 深色站点头部：品牌行 + 五页导航 + 各页自己的工具行。 */
@Composable
fun SiteHeader(
  current: SiteSection,
  onSelect: (SiteSection) -> Unit,
  title: String,
  subtitle: String,
  tools: @Composable ColumnScope.() -> Unit = {},
) {
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .background(Web.headerBg)
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Text(text = title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    Text(text = subtitle, color = Web.headerSub, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
    Spacer(Modifier.height(8.dp))
    NavPills(current = current, onSelect = onSelect)
    tools()
  }
  Box(Modifier.fillMaxWidth().height(3.dp).background(Web.accent))
}

@Composable
private fun NavPills(current: SiteSection, onSelect: (SiteSection) -> Unit) {
  Row(
    modifier =
      Modifier.clip(RoundedCornerShape(12.dp))
        .background(Color.White.copy(alpha = 0.10f))
        .padding(3.dp),
    horizontalArrangement = Arrangement.spacedBy(2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    SiteSection.entries.forEach { section ->
      val selected = section == current
      Box(
        modifier =
          Modifier.clip(RoundedCornerShape(9.dp))
            .background(if (selected) Web.accent else Color.Transparent)
            .clickable { onSelect(section) }
            .padding(horizontal = 13.dp, vertical = 7.dp),
      ) {
        Text(
          text = section.label,
          color = if (selected) Color(0xFF111318) else Color(0xFFB9C1CC),
          fontSize = 13.sp,
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
      }
    }
  }
}

/** 各页统一的加载占位。 */
@Composable
fun SectionLoading(text: String = "载入中…") {
  Box(
    modifier = Modifier.fillMaxWidth().padding(32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(text, color = Web.muted, fontSize = 13.sp)
  }
}

@Composable
fun SectionEmpty(text: String) {
  Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
    Text(text, color = Web.muted, fontSize = 13.sp)
  }
}

/** 页面内的二级标签（机身表 / 时间线 / 可靠性 …），样式同站点 `.tabs`。 */
@Composable
fun PillTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(Color(0xFFECEEF2))
        .padding(3.dp),
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    labels.forEachIndexed { index, label ->
      val on = index == selected
      Box(
        modifier =
          Modifier.weight(1f)
            .clip(RoundedCornerShape(9.dp))
            .background(if (on) Color.White else Color.Transparent)
            .clickable { onSelect(index) }
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = label,
          color = if (on) Color(0xFF15171C) else Color(0xFF5A626E),
          fontSize = 12.5.sp,
          fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
        )
      }
    }
  }
}

/** 打开外部链接（说明书、评测、千夜一夜原文）。 */
fun openUrl(context: android.content.Context, url: String) {
  if (url.isBlank()) return
  runCatching {
    context.startActivity(
      android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)),
    )
  }
}

/** 星级：★ 实心 + ☆ 空心。 */
fun stars(count: Int, max: Int = 5): String =
  "★".repeat(count.coerceIn(0, max)) + "☆".repeat((max - count).coerceAtLeast(0))

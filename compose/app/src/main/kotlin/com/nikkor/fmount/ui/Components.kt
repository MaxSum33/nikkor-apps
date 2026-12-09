package com.nikkor.fmount.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikkor.fmount.ui.theme.Web
import com.nikkor.fmount.ui.theme.genColor

/** Pill chip, matching `.chip` / `.chip.on` in the source page. */
@Composable
fun Chip(
  text: String,
  on: Boolean,
  accent: Boolean = false,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val shape = RoundedCornerShape(50)
  val background = if (on) (if (accent) Web.accent else Web.ink) else Web.chip
  val foreground = if (on) (if (accent) Color(0xFF111318) else Color.White) else Color(0xFF3B414C)
  Box(
    modifier =
      modifier
        .clip(shape)
        .background(background)
        .border(1.dp, if (on) background else Color.Transparent, shape)
        .clickable { onClick() }
        .padding(horizontal = 10.dp, vertical = 5.dp),
  ) {
    Text(
      text = text,
      color = foreground,
      fontSize = 12.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/** Three-way segmented control matching `.seg`. */
@Composable
fun SegControl(value: Tri, modifier: Modifier = Modifier, onChange: (Tri) -> Unit) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(9.dp))
        .background(Web.chip)
        .padding(2.dp),
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Tri.entries.forEach { option ->
      val selected = option == value
      Box(
        modifier =
          Modifier.weight(1f)
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable { onChange(option) }
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = option.label,
          fontSize = 12.sp,
          color = if (selected) Color(0xFF15171C) else Color(0xFF4B515C),
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
      }
    }
  }
}

/** Small square tag used for generation / frame / yes-no fields. */
@Composable
fun Tag(
  text: String,
  background: Color = Web.tagBg,
  foreground: Color = Web.tagText,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(4.dp))
        .background(background)
        .padding(horizontal = 5.dp, vertical = 1.dp),
  ) {
    Text(text, fontSize = 10.5.sp, color = foreground, fontWeight = FontWeight.Medium, lineHeight = 14.sp)
  }
}

@Composable
fun GenTag(gen: String) {
  val color = genColor(gen)
  Tag(
    text = gen,
    background = color.copy(alpha = 0.14f),
    foreground = color,
  )
}

@Composable
fun YesTag(text: String, on: Boolean) {
  if (on) {
    Tag(text = text, background = Web.yesBg, foreground = Web.yesText)
  }
}

/** Dark search field used inside the header. */
@Composable
fun SearchField(
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var focused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(9.dp)
  BasicTextField(
    value = value,
    onValueChange = onValueChange,
    singleLine = true,
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
    cursorBrush = SolidColor(Web.accent),
    modifier =
      modifier
        .fillMaxWidth()
        .height(40.dp)
        .clip(shape)
        .background(Web.headerField)
        .border(1.dp, if (focused) Web.accent else Web.headerLine, shape)
        .onFocusChanged { focused = it.isFocused },
    decorationBox = { innerTextField ->
      Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
        if (value.isEmpty()) {
          Text("搜索型号 / 外号 / 特性", color = Web.headerMuted, fontSize = 13.sp)
        }
        innerTextField()
      }
    },
  )
}

@Composable
fun HeaderButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
  val shape = RoundedCornerShape(9.dp)
  Box(
    modifier =
      modifier
        .clip(shape)
        .background(Web.headerField)
        .border(1.dp, Web.headerLine, shape)
        .clickable { onClick() }
        .padding(horizontal = 13.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(text, color = Web.headerText, fontSize = 13.sp)
  }
}

@Composable
fun AccentButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
  val shape = RoundedCornerShape(9.dp)
  Box(
    modifier =
      modifier
        .clip(shape)
        .background(Web.accent)
        .clickable { onClick() }
        .padding(horizontal = 13.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(text, color = Color(0xFF111318), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
  }
}

/** Distribution bar: one weighted segment per generation (`.bar`). */
@Composable
fun GenBar(
  counts: Map<String, Int>,
  order: List<String>,
  modifier: Modifier = Modifier,
  onGenClick: (String) -> Unit,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .height(9.dp)
        .clip(RoundedCornerShape(50))
        .background(Color(0xFFECEEF1)),
  ) {
    order.forEach { gen ->
      val count = counts[gen] ?: 0
      if (count > 0) {
        Box(
          modifier =
            Modifier.weight(count.toFloat())
              .fillMaxHeight()
              .background(genColor(gen))
              .clickable { onGenClick(gen) },
        )
      }
    }
  }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    modifier = modifier,
    color = Web.muted,
    fontSize = 11.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.9.sp,
  )
}

@Composable
fun KvRow(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Web.ink) {
  Row(modifier = modifier.fillMaxWidth().padding(vertical = 5.dp)) {
    Text(label, color = Web.muted, fontSize = 12.sp, modifier = Modifier.width(84.dp))
    Text(value, color = valueColor, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
  }
}

/** Sort dropdown that mirrors the clickable table headers of the web page. */
@Composable
fun SortMenu(
  sortKey: SortKey,
  descending: Boolean,
  onSelect: (SortKey, Boolean) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    HeaderButton(text = "${sortKey.label} ${if (descending) "↓" else "↑"} ▾") { expanded = true }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      SortKey.entries.forEach { key ->
        DropdownMenuItem(
          text = {
            Text(
              text = key.label + if (key == sortKey) (if (descending) " ↓" else " ↑") else "",
              fontSize = 13.sp,
            )
          },
          onClick = {
            if (key == sortKey) onSelect(key, !descending) else onSelect(key, false)
            expanded = false
          },
        )
      }
    }
  }
}

@Composable
fun RowScope.SpacerLine(color: Color = Web.line) {
  Box(Modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun GradientFade(modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier.background(
        Brush.verticalGradient(listOf(Web.bg.copy(alpha = 0f), Web.bg)),
      ),
  )
}

@Composable
fun DividerLine(color: Color = Web.line, modifier: Modifier = Modifier) {
  Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun ColumnSection(title: String, content: @Composable () -> Unit) {
  Column {
    SectionLabel(title, Modifier.padding(top = 14.dp, bottom = 8.dp))
    content()
  }
}


/** Small numeric input used by the range filters (`.range input`). */
@Composable
fun NumberField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(8.dp)
  BasicTextField(
    value = value,
    onValueChange = { text -> onValueChange(text.filter { it.isDigit() || it == '.' }) },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    textStyle = TextStyle(color = Web.ink, fontSize = 12.5.sp),
    cursorBrush = SolidColor(Web.ink),
    modifier =
      modifier
        .height(34.dp)
        .clip(shape)
        .background(Web.panel)
        .border(1.dp, Web.line, shape)
        .padding(horizontal = 9.dp),
    decorationBox = { innerTextField ->
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
        if (value.isEmpty()) Text(placeholder, color = Web.muted, fontSize = 12.sp)
        innerTextField()
      }
    },
  )
}

@Composable
fun RangeRow(
  min: String,
  max: String,
  onMinChange: (String) -> Unit,
  onMaxChange: (String) -> Unit,
  minPlaceholder: String = "最小",
  maxPlaceholder: String = "最大",
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    NumberField(min, onMinChange, minPlaceholder, Modifier.weight(1f))
    Text("—", color = Web.muted, fontSize = 12.sp)
    NumberField(max, onMaxChange, maxPlaceholder, Modifier.weight(1f))
  }
}

@Composable
fun HintText(text: String, modifier: Modifier = Modifier) {
  Text(text, color = Web.muted, fontSize = 11.sp, lineHeight = 16.sp, modifier = modifier)
}

/** 金圈徽标：圆点 + 「金圈」，对应网页的 `.tag.gold`。 */
@Composable
fun GoldTag(modifier: Modifier = Modifier) {
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(4.dp))
        .background(Web.accentSoft)
        .padding(horizontal = 5.dp, vertical = 1.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(Modifier.size(5.dp).clip(CircleShape).background(Web.accent))
    Spacer(Modifier.width(3.dp))
    Text("金圈", color = Web.goldText, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp)
  }
}

/** 「是 / —」单元格，网页里 AF、VR 两列用 yesTag() 渲染。 */
@Composable
fun YesCell(on: Boolean, modifier: Modifier = Modifier) {
  if (on) {
    Tag("是", Web.yesBg, Web.yesText, modifier)
  } else {
    Text("—", color = Web.muted, fontSize = 10.5.sp, modifier = modifier)
  }
}

/** 表头排序箭头：当前列 ↑/↓，其余 ↕。 */
@Composable
fun SortArrow(active: Boolean, descending: Boolean, modifier: Modifier = Modifier) {
  Text(
    text = if (active) (if (descending) "↓" else "↑") else "↕",
    color = if (active) Web.ink else Web.muted.copy(alpha = 0.55f),
    fontSize = 10.sp,
    modifier = modifier,
  )
}


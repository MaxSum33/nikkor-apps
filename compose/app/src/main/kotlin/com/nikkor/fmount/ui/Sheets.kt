package com.nikkor.fmount.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikkor.fmount.data.AccItem
import com.nikkor.fmount.data.Designer
import com.nikkor.fmount.data.Lens
import com.nikkor.fmount.data.LensDataSet
import com.nikkor.fmount.data.Num
import com.nikkor.fmount.ui.theme.ClsOrder
import com.nikkor.fmount.ui.theme.Web

private fun <T> Set<T>.toggled(value: T): Set<T> = if (value in this) this - value else this + value

@Composable
private fun SectionTitle(title: String) {
  SectionLabel(title, Modifier.padding(top = 14.dp, bottom = 8.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(items: List<String>, isOn: (String) -> Boolean, onToggle: (String) -> Unit) {
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    items.forEach { item -> Chip(text = item, on = isOn(item)) { onToggle(item) } }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
  state: FilterState,
  isThirdParty: Boolean,
  brands: List<String>,
  genOptions: List<String>,
  countFor: (FilterState) -> Int,
  onDismiss: () -> Unit,
  onApply: (FilterState) -> Unit,
) {
  var draft by remember { mutableStateOf(state) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val liveCount = countFor(draft)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Web.panel,
    contentColor = Web.ink,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
          Text("筛选", color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
          Spacer(Modifier.weight(1f))
          Text(
            "重置",
            color = Web.muted,
            fontSize = 13.sp,
            modifier =
              Modifier.clip(RoundedCornerShape(8.dp))
                .clickable { draft = FilterState(query = draft.query) }
                .padding(8.dp),
          )
        }

        SectionTitle("卡口世代")
        ChipFlow(genOptions, { it in draft.gens }) { draft = draft.copy(gens = draft.gens.toggled(it)) }

        SectionTitle("类型")
        ChipFlow(ClsOrder, { it in draft.classes }) {
          draft = draft.copy(classes = draft.classes.toggled(it))
        }

        if (isThirdParty && brands.isNotEmpty()) {
          SectionTitle("品牌")
          ChipFlow(brands, { it in draft.brands }) {
            draft = draft.copy(brands = draft.brands.toggled(it))
          }
        }

        SectionTitle("自动对焦")
        SegControl(value = draft.af) { draft = draft.copy(af = it) }

        SectionTitle("防抖 VR")
        SegControl(value = draft.vr) { draft = draft.copy(vr = it) }

        SectionTitle("金圈")
        SegControl(value = draft.gold) { draft = draft.copy(gold = it) }

        if (!isThirdParty) {
          SectionTitle("定位")
          ChipFlow(NikkorTiers, { it in draft.tiers }) {
            draft = draft.copy(tiers = draft.tiers.toggled(it))
          }
        }

        SectionTitle("最大光圈")
        NumberField(
          value = draft.apertureValue,
          onValueChange = { draft = draft.copy(apertureValue = it) },
          placeholder = "输入如 2.8",
          modifier = Modifier.fillMaxWidth(0.5f),
        )
        Spacer(Modifier.height(6.dp))
        ChipFlow(
          listOf("全部") + ApPresets,
          { chip ->
            if (chip == "全部") draft.apertureValue.isBlank()
            else draft.apertureValue.trim().toFloatOrNull() == chip.toFloatOrNull()
          },
        ) { chip ->
          draft =
            if (chip == "全部") draft.copy(apertureValue = "")
            else draft.withAperturePreset(chip)
        }
        Spacer(Modifier.height(6.dp))
        HintText("精确匹配：选 2.8 只显示 f/2.8 的镜头，不会带出 f/1.8、f/1.4。变焦按广角端计，如 16-80 f/2.8-4 归入 2.8。")

        SectionTitle("发布时间")
        RangeRow(
          min = draft.yearMin,
          max = draft.yearMax,
          onMinChange = { draft = draft.copy(yearMin = it) },
          onMaxChange = { draft = draft.copy(yearMax = it) },
          minPlaceholder = "起始年",
          maxPlaceholder = "结束年",
        )
        Spacer(Modifier.height(6.dp))
        ChipFlow(listOf("全部") + YearPresets, { it == "全部" && draft.yearMin.isBlank() && draft.yearMax.isBlank() || it != "全部" && draft.yearPresetActive(it) }) { chip ->
          draft = if (chip == "全部") draft.copy(yearMin = "", yearMax = "") else draft.withYearPreset(chip)
        }

        SectionTitle("焦距（mm）")
        RangeRow(
          min = draft.focalMin,
          max = draft.focalMax,
          onMinChange = { draft = draft.copy(focalMin = it) },
          onMaxChange = { draft = draft.copy(focalMax = it) },
        )
        Spacer(Modifier.height(6.dp))
        ChipFlow(FocalPresets.map { it.label }, { label -> FocalPresets.first { it.label == label }.let { draft.focalPresetActive(it) } }) { label ->
          draft = draft.withFocalPreset(FocalPresets.first { it.label == label })
        }

        SectionTitle("重量（g）")
        RangeRow(
          min = draft.weightMin,
          max = draft.weightMax,
          onMinChange = { draft = draft.copy(weightMin = it) },
          onMaxChange = { draft = draft.copy(weightMax = it) },
        )
        Spacer(Modifier.height(6.dp))
        ChipFlow(WeightPresets.map { it.label }, { label -> WeightPresets.first { it.label == label }.let { draft.weightPresetActive(it) } }) { label ->
          draft = draft.withWeightPreset(WeightPresets.first { it.label == label })
        }

        SectionTitle("滤镜口径（mm）")
        RangeRow(
          min = draft.diameterMin,
          max = draft.diameterMax,
          onMinChange = { draft = draft.copy(diameterMin = it) },
          onMaxChange = { draft = draft.copy(diameterMax = it) },
        )
        Spacer(Modifier.height(6.dp))
        ChipFlow(DiameterPresets, { draft.diameterPresetActive(it) }) {
          draft = draft.withDiameterPreset(it)
        }
        Spacer(Modifier.height(6.dp))
        HintText("后置滤镜与内置转塔不计入口径区间")

        Spacer(Modifier.height(18.dp))
      }

      Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        AccentButton(
          text = "显示 $liveCount 支结果",
          modifier = Modifier.fillMaxWidth(),
          onClick = { onApply(draft) },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LensDetailSheet(lens: Lens, onDismiss: () -> Unit) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val context = LocalContext.current

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Web.panel,
    contentColor = Web.ink,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 28.dp),
    ) {
      item {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
          Text(lens.name, color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
          Text(
            text = "${lens.gen} · ${lens.focal}mm · f/${lens.aperture} · ${lens.tier}",
            color = Web.muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp),
          )
          DividerLine(Web.line, Modifier.padding(top = 12.dp))
        }
      }

      item {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
          detailRows(lens).forEach { (label, value) -> KvRow(label, value) }
        }
      }

      item { SectionLabel("配件清单", Modifier.padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 6.dp)) }
      item {
        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
          if (lens.accItems.isEmpty()) {
            Text(
              "暂无该镜头的原厂配件资料。",
              color = Web.muted,
              fontSize = 12.5.sp,
              modifier = Modifier.padding(bottom = 4.dp),
            )
          } else {
            AccTable(lens.accItems)
          }
        }
      }

      if (lens.serialRows.isNotEmpty()) {
        item { SectionLabel("序列号区间", Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp)) }
        item {
          Column(modifier = Modifier.padding(horizontal = 18.dp)) {
            SerialTable(lens)
            Text(
              "序列号数据来自 photosynthesis.co.nz（机主反馈汇总，非官方）。",
              color = Web.muted,
              fontSize = 10.5.sp,
              modifier = Modifier.padding(top = 6.dp),
            )
          }
        }
      }

      if (lens.review.isNotBlank()) {
        item {
          Text(
            text = "查看独立评测页 →",
            color = Color(0xFF2F6BA8),
            fontSize = 12.5.sp,
            modifier =
              Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                .clickable {
                  runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lens.review))) }
                  Unit
                },
          )
        }
      }
    }
  }
}

/** 网页 openModal() 里 kv 列表的字段顺序。 */
private fun detailRows(lens: Lens): List<Pair<String, String>> {
  val rows = mutableListOf<Pair<String, String>>()
  rows += "卡口世代" to lens.gen
  rows += "光圈/信息" to lens.aptype
  rows += "焦距" to "${lens.focal} mm"
  rows += "画幅" to lens.frame
  rows += "最大光圈" to "f/${lens.aperture}"
  if (lens.hood.isNotBlank()) rows += "遮光罩" to lens.hood
  if (lens.caseName.isNotBlank()) rows += "皮套" to lens.caseName
  if (lens.serialQty.isNotBlank()) {
    val qty = lens.serialQty.toIntOrNull()
    rows += "产量（序列号统计）" to (if (qty != null) "${Num.grouped(qty)} 支" else lens.serialQty)
  }
  if (lens.prodDates.isNotBlank()) rows += "生产年代" to lens.prodDates
  if (lens.lensRarity > 0) {
    val stars = "★".repeat(lens.lensRarity) + "☆".repeat((5 - lens.lensRarity).coerceAtLeast(0))
    val qty = lens.serialQty.toIntOrNull()
    val tail = if (qty != null) "约 ${Num.grouped(qty)} 支" else "产量不详"
    rows += "稀有度" to "$stars  ${lens.lensRarity}/5 · $tail"
  }
  rows += "光学结构" to lens.optics.ifBlank { "—" }
  rows += "滤镜口径" to lens.filter.ifBlank { "—" }
  rows += "重量" to (if (lens.weightNum != null) "${lens.weightText} g" else "—")
  rows += "自动对焦" to lens.af
  rows += "对焦马达" to lens.motor
  rows += "防抖" to lens.vr
  rows += "金圈" to lens.gold
  rows += "定位" to lens.tier
  rows += "特殊功能" to lens.feat.ifBlank { "—" }
  rows += "官方命名" to lens.naming.ifBlank { "—" }
  if (lens.designer.isNotBlank()) {
    val name =
      if (lens.designerZh.isNotBlank() && lens.designerZh != lens.designer) "${lens.designerZh}（${lens.designer}）"
      else lens.designer
    rows += "设计者" to (name + if (lens.designerSrc.isNotBlank()) "（${lens.designerSrc}）" else "")
  }
  rows += "外号" to lens.nick.ifBlank { "—" }
  rows += "发布" to lens.start.ifBlank { "—" }
  rows += "停产" to lens.end.ifBlank { "—" }
  rows += "备注" to lens.note.ifBlank { "—" }
  rows += "分类" to lens.cls
  return rows
}

@Composable
private fun AccTable(items: List<AccItem>) {
  Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    HeadCell("类型", 1.2f)
    HeadCell("型号", 1.2f)
    HeadCell("说明", 1.6f)
  }
  DividerLine(Web.line)
  items.forEach { item ->
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
      BodyCell(item.type, 1.2f)
      BodyCell(item.name, 1.2f)
      BodyCell(item.note, 1.6f, muted = true)
    }
    DividerLine(Web.rowLine)
  }
}

@Composable
private fun SerialTable(lens: Lens) {
  Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    HeadCell("工厂/产地", 1.1f)
    HeadCell("起始", 1f)
    HeadCell("已见区间", 1.5f)
    HeadCell("数量", 0.7f)
    HeadCell("年代", 1.4f)
  }
  DividerLine(Web.line)
  lens.serialRows.forEach { row ->
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
      BodyCell(row.factory.ifBlank { "—" }, 1.1f)
      BodyCell(row.start.ifBlank { "—" }, 1f)
      BodyCell(row.seen.ifBlank { "—" }, 1.5f)
      BodyCell(row.qty.ifBlank { "—" }, 0.7f)
      BodyCell(row.date.ifBlank { "—" }, 1.4f)
    }
    DividerLine(Web.rowLine)
  }
}

@Composable
private fun RowScope.HeadCell(text: String, weight: Float) {
  Text(
    text = text,
    color = Web.thText,
    fontSize = 10.5.sp,
    fontWeight = FontWeight.Bold,
    maxLines = 1,
    modifier = Modifier.weight(weight),
  )
}

@Composable
private fun RowScope.BodyCell(text: String, weight: Float, muted: Boolean = false) {
  Text(
    text = text,
    color = if (muted) Web.muted else Web.ink2,
    fontSize = 10.5.sp,
    maxLines = 2,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier.weight(weight),
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DesignerDetailSheet(designer: Designer, onDismiss: () -> Unit, onPickLens: (Lens) -> Unit) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val dataSet = LocalDataSet.current

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Web.panel,
    contentColor = Web.ink,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
      Text(designer.displayName, color = Web.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
      Text(
        text =
          listOf(designer.name, designer.latin, "${designer.lenses.size} 支")
            .filter { it.isNotBlank() }
            .joinToString(" · "),
        color = Web.muted,
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 3.dp),
      )
      if (designer.note.isNotBlank()) {
        Text(designer.note, color = Web.ink2, fontSize = 12.5.sp, modifier = Modifier.padding(top = 8.dp))
      }
      DividerLine(Web.line, Modifier.padding(vertical = 10.dp))
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
      items(designer.lenses) { item ->
        val matched = dataSet?.findLens(item.model, item.gen)
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clickable(enabled = matched != null) { matched?.let(onPickLens) }
              .padding(horizontal = 18.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          GenTag(item.gen)
          Text(
            text = item.model,
            color = Web.ink2,
            fontSize = 12.5.sp,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(item.src, color = Web.muted, fontSize = 10.5.sp, modifier = Modifier.padding(start = 6.dp))
        }
        DividerLine(Web.rowLine, Modifier.padding(horizontal = 18.dp))
      }
    }
  }
}

/** 让设计师详情能反查镜头；由屏幕层提供。 */
val LocalDataSet = androidx.compose.runtime.staticCompositionLocalOf<LensDataSet?> { null }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignerList(
  designers: List<Designer>,
  query: String,
  dataSet: LensDataSet,
  onPickLens: (Lens) -> Unit,
  onPickDesigner: (Designer) -> Unit,
) {
  val filtered =
    remember(designers, query) {
      if (query.isBlank()) designers
      else
        designers.filter { designer ->
          val needle = query.trim().lowercase()
          designer.displayName.lowercase().contains(needle) ||
            designer.latin.lowercase().contains(needle) ||
            designer.lenses.any { it.model.lowercase().contains(needle) }
        }
    }

  val (annotated, total, percent) = dataSet.designerCoverage

  LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
    item {
      Text(
        text = "已标注设计者 $annotated / $total 支（$percent%），其余镜头公开资料未署名",
        color = Web.muted,
        fontSize = 12.5.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      )
    }
    items(filtered) { designer ->
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .background(Web.panel)
            .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().clickable { onPickDesigner(designer) },
        ) {
          Text(designer.displayName, color = Web.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
          Spacer(Modifier.width(6.dp))
          Text(
            text =
              "（" + listOf(designer.name, designer.latin).filter { it.isNotBlank() }.joinToString(" · ") + "）",
            color = Web.muted,
            fontSize = 11.sp,
            maxLines = 1,
            modifier = Modifier.weight(1f),
          )
          Text("${designer.lenses.size} 支", color = Web.muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          designer.lenses.forEach { item ->
            val matched = dataSet.findLens(item.model, item.gen)
            Chip(text = item.model, on = false, accent = false) { matched?.let(onPickLens) }
          }
        }
        if (designer.note.isNotBlank()) {
          Spacer(Modifier.height(6.dp))
          Text(designer.note, color = Web.muted, fontSize = 11.5.sp)
        }
      }
      Box(Modifier.fillMaxWidth().height(1.dp).background(Web.line))
    }
  }
}



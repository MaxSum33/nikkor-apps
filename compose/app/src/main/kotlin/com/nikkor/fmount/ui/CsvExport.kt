package com.nikkor.fmount.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.nikkor.fmount.data.Lens
import java.io.File

/** 与网页 `#csv` 导出完全一致的 21 列，所有单元格都加引号。 */
fun exportCsv(context: Context, lenses: List<Lens>) {
  val dir = File(context.cacheDir, "exports").apply { mkdirs() }
  val file = File(dir, "尼康F卡口镜头_筛选结果.csv")

  val header =
    listOf(
      "序号", "型号", "卡口世代", "光圈信息类型", "焦段", "最大光圈", "光学结构", "滤镜口径", "重量g",
      "自动对焦", "对焦马达", "防抖", "金圈", "定位", "特殊功能", "官方命名", "外号", "发布", "停产", "备注", "分类",
    )
  val builder = StringBuilder()
  builder.append('\uFEFF')
  builder.append(header.joinToString(",") { cell(it) }).append('\n')
  lenses.forEach { lens ->
    val row =
      listOf(
        lens.id.toString(),
        lens.name,
        lens.gen,
        lens.aptype,
        lens.focal,
        lens.aperture,
        lens.optics,
        lens.filter,
        lens.weightNum?.toInt()?.toString() ?: "",
        lens.af,
        lens.motor,
        lens.vr,
        lens.gold,
        lens.tier,
        lens.feat,
        lens.naming,
        lens.nick,
        lens.start,
        lens.end,
        lens.note,
        lens.cls,
      )
    builder.append(row.joinToString(",") { cell(it) }).append('\n')
  }
  file.writeText(builder.toString())

  val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
  val share =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/csv"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, "尼康F卡口镜头_筛选结果")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  context.startActivity(Intent.createChooser(share, "导出 CSV"))
}

private fun cell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

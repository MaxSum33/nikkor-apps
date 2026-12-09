package com.nikkor.fmount.ui.theme

import androidx.compose.ui.graphics.Color

/** Palette lifted 1:1 from the source page's `:root` custom properties. */
object Web {
  val bg = Color(0xFFF5F6F8)
  val panel = Color(0xFFFFFFFF)
  val ink = Color(0xFF15171C)
  val muted = Color(0xFF69707D)
  val line = Color(0xFFE6E8EC)
  val accent = Color(0xFFF2C200)
  val accentSoft = Color(0xFFFFF6CC)
  val ink2 = Color(0xFF2B2F38)
  val chip = Color(0xFFEEF0F3)

  // header
  val headerBg = Color(0xFF111318)
  val headerField = Color(0xFF1B1E25)
  val headerLine = Color(0xFF2C313B)
  val headerText = Color(0xFFE8EAEE)
  val headerSub = Color(0xFFA9B0BD)
  val headerMuted = Color(0xFF7D8593)

  // table
  val thBg = Color(0xFFFAFBFC)
  val thText = Color(0xFF555C68)
  val evenRow = Color(0xFFFCFCFD)
  val rowLine = Color(0xFFF0F1F3)

  // tags
  val tagBg = Color(0xFFF1F3F6)
  val tagText = Color(0xFF3B414C)
  val dxBg = Color(0xFFFFE8E8)
  val dxText = Color(0xFFD14343)
  val yesBg = Color(0xFFDFF3E4)
  val yesText = Color(0xFF1F7A42)
  val goldText = Color(0xFF8A6D00)
  val link = Color(0xFF2F6BA8)
  val accentDeep = Color(0xFF8A6D00)
}

/** Generation colors from the page's `GEN_COLOR` map (used by the distribution bar and tags). */
val GenColors: Map<String, Color> =
  mapOf(
    "Auto" to Color(0xFF9AA4B2),
    "AI" to Color(0xFF7D8998),
    "AI-S" to Color(0xFF617080),
    "Series E" to Color(0xFFBCC3CB),
    "PC" to Color(0xFFA8825A),
    "PC-E" to Color(0xFFC19A6B),
    "AF" to Color(0xFF4A86C5),
    "AF-D" to Color(0xFF2F6BA8),
    "AF-I" to Color(0xFF245788),
    "AF-S" to Color(0xFF1F4A73),
    "AF-P" to Color(0xFF17395A),
    // third-party generations
    "手动" to Color(0xFF8E97A5),
    "自动" to Color(0xFF4A86C5),
  )

val GenOrder =
  listOf("Auto", "AI", "AI-S", "Series E", "PC", "PC-E", "AF", "AF-D", "AF-I", "AF-S", "AF-P")

val ClsOrder = listOf("手动定焦", "手动变焦", "自动定焦", "自动变焦")

fun genColor(gen: String): Color = GenColors[gen] ?: Web.muted



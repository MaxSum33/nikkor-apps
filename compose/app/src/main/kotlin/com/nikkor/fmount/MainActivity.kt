package com.nikkor.fmount

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.nikkor.fmount.data.LensDataSet
import com.nikkor.fmount.data.LensRepository
import com.nikkor.fmount.ui.AccScreen
import com.nikkor.fmount.ui.CameraScreen
import com.nikkor.fmount.ui.LensTableScreen
import com.nikkor.fmount.ui.ManualScreen
import com.nikkor.fmount.ui.MoreScreen
import com.nikkor.fmount.ui.SectionLoading
import com.nikkor.fmount.ui.SiteSection
import com.nikkor.fmount.ui.theme.Web
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.BLACK),
    )
    setContent {
      var section by rememberSaveable { mutableStateOf(SiteSection.LENS) }
      var lenses by remember { mutableStateOf<LensDataSet?>(null) }
      LaunchedEffect(Unit) {
        lenses = withContext(Dispatchers.IO) { LensRepository.load(applicationContext) }
      }
      AppTheme {
        when (section) {
          SiteSection.LENS -> {
            val data = lenses
            if (data == null) {
              Box(Modifier.fillMaxSize().background(Web.bg), contentAlignment = Alignment.Center) {
                SectionLoading("载入镜头数据…")
              }
            } else {
              LensTableScreen(data, section) { section = it }
            }
          }
          SiteSection.CAMERA -> CameraScreen(section) { section = it }
          SiteSection.ACC -> AccScreen(section) { section = it }
          SiteSection.MANUAL -> ManualScreen(section) { section = it }
          SiteSection.MORE -> MoreScreen(section) { section = it }
        }
      }
    }
  }
}

@Composable
private fun AppTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme =
      lightColorScheme(
        primary = Web.accent,
        onPrimary = Web.ink,
        secondary = Web.ink,
        onSecondary = Web.bg,
        background = Web.bg,
        onBackground = Web.ink,
        surface = Web.panel,
        onSurface = Web.ink,
        surfaceVariant = Web.chip,
        onSurfaceVariant = Web.muted,
        outline = Web.line,
      ),
    content = content,
  )
}

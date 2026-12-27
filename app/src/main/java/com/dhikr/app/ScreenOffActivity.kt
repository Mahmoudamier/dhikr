package com.dhikr.app

import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhikr.app.data.AppSettings
import com.dhikr.app.ui.DhikrViewModel
import com.dhikr.app.ui.theme.DhikrTheme

/**
 * Screen-off dhikr mode.
 *
 * Android cannot receive touches on a truly powered-off display, so this mode keeps the display
 * technically on at the lowest brightness the platform exposes (1%), paints every pixel black,
 * hides all system bars and removes every ordinary UI element except a dim exit button.
 * FLAG_KEEP_SCREEN_ON is held only for the lifetime of this activity.
 */
class ScreenOffActivity : ComponentActivity() {

    private val viewModel: DhikrViewModel by viewModels { DhikrViewModel.factory(application) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        window.setBackgroundDrawable(ColorDrawable(AndroidColor.BLACK))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply {
            screenBrightness = MIN_BRIGHTNESS
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        hideSystemBars()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            DhikrTheme(darkTheme = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    ) {
                        val currentSettings = settings
                        if (currentSettings != null) {
                            ScreenOffContent(
                                settings = currentSettings,
                                onTap = { viewModel.handleTap(currentSettings) },
                                onExit = { finish() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    companion object {
        /** 1% brightness: the lowest value that remains practical while the panel is still on. */
        private const val MIN_BRIGHTNESS = 0.01f
    }
}

@Composable
private fun ScreenOffContent(
    settings: AppSettings,
    onTap: () -> Unit,
    onExit: () -> Unit
) {
    val currentOnTap by rememberUpdatedState(onTap)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Invisible counting surface covering the whole display.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen_off_tap_area")
                .semantics {
                    contentDescription = "مساحة الذكر في وضع الشاشة السوداء"
                    onClick(label = "زيادة العداد") {
                        currentOnTap()
                        true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { currentOnTap() })
                }
        )

        // The only visible element: a dim, clearly labelled exit button above the tap surface.
        Surface(
            onClick = onExit,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .height(48.dp)
                .testTag("screen_off_exit"),
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.06f),
            contentColor = Color.White.copy(alpha = 0.55f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "إنهاء وضع الذكر",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

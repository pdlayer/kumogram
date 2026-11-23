@file:JvmName("KumoSettingsLauncher")

package com.pdlayer.kumogram.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.ComposeView
import com.pdlayer.kumogram.ui.theme.KumoTheme
import com.pdlayer.kumogram.ui.theme.KumoThemeMode

private const val EXTRA_VERSION = "version"
private const val EXTRA_DARK = "dark"

fun createIntent(context: Context, version: String, dark: Boolean): Intent =
    Intent(context, KumoSettingsActivity::class.java)
        .putExtra(EXTRA_VERSION, version)
        .putExtra(EXTRA_DARK, dark)

class KumoSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = intent.getBooleanExtra(EXTRA_DARK, false)
        val bars = SystemBarStyle.auto(0xE6FFFFFF.toInt(), 0x801B1B1B.toInt()) { dark }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContentView(ComposeView(this).apply {
            setContent {
                KumoTheme(mode = if (dark) KumoThemeMode.DARK else KumoThemeMode.LIGHT) {
                    KumoSettingsScreen(
                        appName = "KumoGram",
                        version = intent.getStringExtra(EXTRA_VERSION).orEmpty(),
                        sections = emptyList(),
                        links = emptyList(),
                        onBack = { finish() }
                    )
                }
            }
        })
    }
}

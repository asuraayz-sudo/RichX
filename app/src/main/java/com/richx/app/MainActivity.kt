package com.richx.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.richx.app.ui.RichXRoot
import com.richx.app.ui.theme.RichXColors
import com.richx.app.ui.theme.RichXTheme
import com.richx.app.util.Appearance

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val light = Appearance.isLight(this)
        RichXColors.applyTheme(light)
        enableEdgeToEdge(
            statusBarStyle = if (light) {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(Color.TRANSPARENT)
            },
            navigationBarStyle = if (light) {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(Color.BLACK)
            }
        )
        setContent {
            RichXTheme {
                RichXRoot()
            }
        }
    }
}

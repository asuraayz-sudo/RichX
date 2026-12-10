package com.richx.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.theme.RichXColors
import com.richx.app.ui.tr

@Composable
fun LanguageScreen(
    language: String,
    onBack: () -> Unit,
    onSelect: (String) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        ScreenHeader(
            title = tr("Idioma", "Language"),
            subtitle = tr("Escolha o idioma do aplicativo", "Choose the app language"),
            onBack = onBack
        )
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            LanguageOption(
                code = "pt",
                name = if (language == "en") "Portuguese" else "Português",
                native = "Português",
                selected = language != "en",
                onClick = { onSelect("pt") }
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(RichXColors.Stroke))
            LanguageOption(
                code = "en",
                name = if (language == "en") "English" else "Inglês",
                native = "English",
                selected = language == "en",
                onClick = { onSelect("en") }
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            tr(
                "O idioma selecionado fica salvo neste dispositivo.",
                "The selected language is saved on this device."
            ),
            color = RichXColors.TextTertiary,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun LanguageOption(
    code: String,
    name: String,
    native: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlagIcon(code, Modifier.size(width = 40.dp, height = 28.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(name, color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(native, color = RichXColors.TextSecondary, fontSize = 12.sp)
        }
        if (selected) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(RichXColors.TextPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, null, tint = RichXColors.Bg, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun FlagIcon(code: String, modifier: Modifier = Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(5.dp))) {
        if (code == "br" || code == "pt") {
            drawRect(Color(0xFF009B3A))
            val diamond = Path().apply {
                moveTo(size.width / 2f, size.height * 0.14f)
                lineTo(size.width * 0.9f, size.height / 2f)
                lineTo(size.width / 2f, size.height * 0.86f)
                lineTo(size.width * 0.1f, size.height / 2f)
                close()
            }
            drawPath(diamond, Color(0xFFFFDF00))
            drawCircle(Color(0xFF002776), size.minDimension * 0.2f, Offset(size.width / 2f, size.height / 2f))
            drawRect(
                Color.White,
                topLeft = Offset(size.width * 0.22f, size.height * 0.45f),
                size = Size(size.width * 0.56f, size.height * 0.09f)
            )
        } else {
            val stripe = size.height / 13f
            for (i in 0 until 13) {
                drawRect(
                    if (i % 2 == 0) Color(0xFFB22234) else Color.White,
                    topLeft = Offset(0f, stripe * i),
                    size = Size(size.width, stripe + 0.6f)
                )
            }
            drawRect(Color(0xFF3C3B6E), size = Size(size.width * 0.42f, stripe * 7f))
            for (row in 0 until 3) {
                for (col in 0 until 4) {
                    drawCircle(
                        Color.White,
                        radius = size.minDimension * 0.026f,
                        center = Offset(
                            size.width * 0.07f + col * size.width * 0.085f,
                            stripe * 0.75f + row * stripe * 1.9f
                        )
                    )
                }
            }
        }
    }
}

package com.richx.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.richx.app.data.AppData
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.motion.frostSource
import com.richx.app.ui.motion.FrostedHeader
import com.richx.app.ui.motion.rememberFrostedState
import com.richx.app.ui.motion.statusBarInset
import com.richx.app.ui.motion.rememberHeaderCollapse
import com.richx.app.ui.theme.RichXColors

@Composable
fun AppearanceScreen(
    data: AppData,
    onBack: () -> Unit,
    onTheme: (Boolean) -> Unit,
    onTilt: (Boolean) -> Unit,
    onArtworkBackground: (Boolean) -> Unit,
    onFreezeGifs: (Boolean) -> Unit,
    onFreezeGifsEverywhere: (Boolean) -> Unit,
    onProfileBannerBackground: (Boolean) -> Unit
) {
    val scrollState = rememberScrollState()
    val headerCollapse = rememberHeaderCollapse(scrollState)
    val hazeState = rememberFrostedState()
    val topInset = statusBarInset()

    Box(Modifier.fillMaxSize().background(RichXColors.Bg)) {
        FrostedHeader(hazeState, Modifier.fillMaxWidth()) {
        ScreenHeader(
            title = "Aparência",
            subtitle = "Tema e efeitos visuais do RichX",
            onBack = onBack,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp),
            collapse = headerCollapse
        )
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .frostSource(hazeState)
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
        ) {
            Spacer(Modifier.height(175.dp + topInset))

        MonoLabel("TEMA", color = RichXColors.TextTertiary)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeOption(
                title = "Escuro",
                dark = true,
                selected = !RichXColors.isLight,
                modifier = Modifier.weight(1f)
            ) { onTheme(false) }
            ThemeOption(
                title = "Claro",
                dark = false,
                selected = RichXColors.isLight,
                modifier = Modifier.weight(1f)
            ) { onTheme(true) }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "O tema claro mantém o visual monocromático, com superfícies brancas e texto escuro.",
            color = RichXColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Spacer(Modifier.height(28.dp))
        MonoLabel("EFEITOS", color = RichXColors.TextTertiary)
        Spacer(Modifier.height(12.dp))
        GlassCard(
            Modifier.fillMaxWidth(),
            color = RichXColors.Surface,
            shape = RoundedCornerShape(24.dp),
            padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Inclinação 3D nos cards",
                        color = RichXColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Os cards acompanham o movimento do aparelho",
                        color = RichXColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
                RichSwitch(data.tilt3d, onTilt)
            }
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(
            Modifier.fillMaxWidth(),
            color = RichXColors.Surface,
            shape = RoundedCornerShape(24.dp),
            padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Fundo do GIF na tela inicial",
                        color = RichXColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Exibe a arte animada atrás dos cards",
                        color = RichXColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
                RichSwitch(data.showArtworkBackground, onArtworkBackground)
            }
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(
            Modifier.fillMaxWidth(),
            color = RichXColors.Surface,
            shape = RoundedCornerShape(24.dp),
            padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Parar animação dos GIFs",
                        color = RichXColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Congela os GIFs animados nas imagens do app",
                        color = RichXColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
                RichSwitch(data.freezeGifs, onFreezeGifs)
            }
            if (data.freezeGifs) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FreezeScopeOption(
                        title = "Todo o aplicativo",
                        selected = data.freezeGifsEverywhere,
                        modifier = Modifier.weight(1f)
                    ) { onFreezeGifsEverywhere(true) }
                    FreezeScopeOption(
                        title = "Só na tela inicial",
                        selected = !data.freezeGifsEverywhere,
                        modifier = Modifier.weight(1f)
                    ) { onFreezeGifsEverywhere(false) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(
            Modifier.fillMaxWidth(),
            color = RichXColors.Surface,
            shape = RoundedCornerShape(24.dp),
            padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Banner do Discord no perfil",
                        color = RichXColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Usa o banner da conta como fundo do card de identidade",
                        color = RichXColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
                RichSwitch(data.profileBannerBackground, onProfileBannerBackground)
            }
        }
        Spacer(Modifier.height(72.dp))
    }
}
}

@Composable
private fun FreezeScopeOption(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (selected) RichXColors.TextPrimary else RichXColors.SurfaceSoft)
            .border(1.dp, if (selected) RichXColors.TextPrimary else RichXColors.Stroke, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            title,
            color = if (selected) RichXColors.Bg else RichXColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun ThemeOption(
    title: String,
    dark: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .clip(shape)
            .background(RichXColors.Surface)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) RichXColors.TextPrimary else RichXColors.Stroke,
                shape
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(86.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (dark) Color(0xFF000000) else Color(0xFFF2F2F7))
        ) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .size(width = 40.dp, height = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (dark) Color(0xFFFFFFFF) else Color(0xFF111114))
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (dark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF))
                    .border(
                        1.dp,
                        if (dark) Color(0x14FFFFFF) else Color(0x14000000),
                        RoundedCornerShape(8.dp)
                    )
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                color = RichXColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            if (selected) {
                Box(
                    Modifier.size(7.dp).clip(RoundedCornerShape(3.5.dp)).background(RichXColors.TextPrimary)
                )
            }
        }
    }
}

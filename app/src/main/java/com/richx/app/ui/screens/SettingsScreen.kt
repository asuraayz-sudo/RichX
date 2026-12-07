package com.richx.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.richx.app.data.AppData
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.InfoRow
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.components.RichXLogo
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.components.SectionHeader
import com.richx.app.ui.components.StatusPill
import com.richx.app.ui.theme.RichXColors

@Composable
fun SettingsScreen(
    data: AppData,
    onTilt: (Boolean) -> Unit,
    onOpenDiscord: () -> Unit,
    onOpenAccounts: () -> Unit
) {
    val context = LocalContext.current
    var showAbout by remember { mutableStateOf(false) }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            containerColor = RichXColors.SurfaceElevated,
            title = { Text("Sobre o RichX", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "RichX 1.0.0\n\n" +
                        "Custom Rich Presence para Discord no Android, com presets, múltiplas contas e status personalizado.\n\n" +
                        "O app conversa direto com o gateway do Discord usando o token da sua conta. Nada passa por servidores próprios.\n\n" +
                        "Aviso: automação de conta de usuário pode contrariar os Termos de Serviço do Discord. Use com consciência.",
                    color = RichXColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text("Fechar", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenHeader(
                title = "Configurações",
                subtitle = "Seu RichX, do seu jeito",
                trailing = {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(RichXColors.SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        val account = data.activeAccount
                        if (account != null) {
                            AsyncImage(
                                model = account.avatarUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        } else {
                            RichXLogo(size = 22.dp, color = RichXColors.TextSecondary)
                        }
                    }
                }
            )
        }

        item {
            SectionHeader("Recomendado para você")
        }

        item {
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF202024)),
                        contentAlignment = Alignment.Center
                    ) {
                        RichXLogo(size = 22.dp, color = Color.White)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Inclinação 3D nos cartões", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "O cartão responde de leve ao inclinar o celular",
                            color = RichXColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    RichSwitch(data.tilt3d, onTilt)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(RichXColors.Stroke))
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF202024)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Presença em segundo plano", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Serviço em primeiro plano mantém a conexão estável",
                            color = RichXColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    StatusPill(if (data.enabled) "ativo" else "parado", if (data.enabled) RichXColors.Green else RichXColors.TextTertiary)
                }
            }
        }

        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF221D3F), Color(0xFF4A3AB8), Color(0xFF131018))
                        )
                    )
                    .border(1.dp, RichXColors.Stroke, RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Column(Modifier.align(Alignment.CenterStart)) {
                    MonoLabel("CARTÕES DE PRESENÇA", color = Color.White.copy(alpha = 0.55f))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${data.presets.size} presets prontos",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (data.enabled) "Uma presença está ativa agora" else "Nenhuma presença ativa",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 13.sp
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    RichXLogo(size = 32.dp, color = Color.White)
                }
            }
        }

        item {
            SectionHeader("Sistema")
        }

        item {
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                InfoRow(
                    icon = Icons.Filled.PlayArrow,
                    title = "Discord",
                    subtitle = "Presença, conexão e conta ativa",
                    onClick = onOpenDiscord
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(RichXColors.Stroke))
                InfoRow(
                    icon = Icons.Filled.Person,
                    title = "Contas",
                    subtitle = "${data.accounts.size} conta(s) conectada(s)",
                    onClick = onOpenAccounts
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(RichXColors.Stroke))
                InfoRow(
                    icon = Icons.Filled.Info,
                    title = "Sobre o RichX",
                    subtitle = "Versão 1.0.0",
                    onClick = { showAbout = true }
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(RichXColors.Stroke))
                InfoRow(
                    icon = Icons.Filled.Share,
                    title = "Repositório no GitHub",
                    subtitle = "asuraayz-sudo/RichX",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/asuraayz-sudo/RichX"))
                            )
                        }
                    }
                )
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                MonoLabel("RICHX • ANDROID • 2026", color = RichXColors.TextTertiary, fontSize = 9)
            }
        }
    }
}

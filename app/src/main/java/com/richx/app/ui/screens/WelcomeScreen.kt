package com.richx.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.richx.app.data.Account
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.PrimaryButton
import com.richx.app.ui.components.RichTextField
import com.richx.app.ui.components.RichXLogo
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.theme.RichXColors

private const val STEP_COUNT = 4

@Composable
fun WelcomeScreen(
    initialLight: Boolean,
    tilt3d: Boolean,
    onTheme: (Boolean) -> Unit,
    onTilt: (Boolean) -> Unit,
    onAddAccount: (String, (Result<Account>) -> Unit) -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableStateOf(0) }
    var selectedLight by rememberSaveable { mutableStateOf(initialLight) }
    var notificationsGranted by rememberSaveable {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notificationsGranted = granted }

    val label = when (step) {
        0 -> "CONTINUAR"
        1 -> if (notificationsGranted) "CONTINUAR" else "DEPOIS"
        2 -> "CONTINUAR"
        else -> "ENTRAR NO RICHX"
    }

    Box(Modifier.fillMaxSize().background(RichXColors.Bg)) {
        AuroraBackground()
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonoLabel("RICHX • PRIMEIROS PASSOS", color = RichXColors.TextTertiary, fontSize = 9)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onFinish)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("Pular", color = RichXColors.TextSecondary, fontSize = 12.sp)
                }
            }

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    (fadeIn(tween(380)) + slideInHorizontally(tween(460, easing = FastOutSlowInEasing)) { it / 5 })
                        .togetherWith(fadeOut(tween(150)) + slideOutHorizontally(tween(260)) { -it / 7 })
                },
                label = "onboarding"
            ) { current ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 18.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (current) {
                        0 -> WelcomeStep()
                        1 -> PermissionStep(
                            granted = notificationsGranted,
                            onRequest = {
                                if (Build.VERSION.SDK_INT >= 33) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    notificationsGranted = true
                                }
                            }
                        )
                        2 -> AccountStep(onAddAccount = onAddAccount)
                        else -> ThemeStep(
                            light = selectedLight,
                            tilt3d = tilt3d,
                            onTheme = { light ->
                                selectedLight = light
                                onTheme(light)
                            },
                            onTilt = onTilt
                        )
                    }
                }
            }

            ProgressDots(step = step)
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = label,
                onClick = {
                    if (step >= STEP_COUNT - 1) onFinish() else step += 1
                }
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AuroraBackground() {
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                listOf(RichXColors.Purple.copy(alpha = 0.26f), Color.Transparent),
                center = Offset(w * (0.15f + drift * 0.12f), h * 0.10f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * (0.15f + drift * 0.12f), h * 0.10f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(RichXColors.Blue.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(w * (0.94f - drift * 0.10f), h * 0.42f),
                radius = w * 0.80f
            ),
            radius = w * 0.80f,
            center = Offset(w * (0.94f - drift * 0.10f), h * 0.42f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(RichXColors.Blurple.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(w * (0.20f + drift * 0.08f), h * 0.90f),
                radius = w * 0.75f
            ),
            radius = w * 0.75f,
            center = Offset(w * (0.20f + drift * 0.08f), h * 0.90f)
        )
        val dot = 0.8.dp.toPx()
        var y = 20.dp.toPx()
        while (y < h) {
            var x = 18.dp.toPx()
            while (x < w) {
                drawCircle(RichXColors.TextPrimary.copy(alpha = 0.035f), dot, Offset(x, y))
                x += 30.dp.toPx()
            }
            y += 30.dp.toPx()
        }
    }
}

@Composable
private fun WelcomeStep() {
    val transition = rememberInfiniteTransition(label = "hero")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val halo by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "halo"
    )

    Spacer(Modifier.height(10.dp))
    MonoLabel("SUA PRESENÇA • SEU JEITO", color = RichXColors.TextSecondary, fontSize = 10)
    Spacer(Modifier.height(22.dp))
    Box(Modifier.fillMaxWidth().height(184.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(184.dp)) {
            drawCircle(
                color = RichXColors.TextPrimary.copy(alpha = 0.035f * halo),
                radius = size.minDimension * 0.5f
            )
            drawCircle(
                color = RichXColors.TextPrimary.copy(alpha = 0.08f * halo),
                radius = size.minDimension * 0.5f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx())
            )
            drawCircle(
                color = RichXColors.TextPrimary.copy(alpha = 0.05f),
                radius = size.minDimension * 0.38f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx())
            )
        }
        RichXLogo(
            size = 86.dp,
            modifier = Modifier.graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
        )
    }
    Spacer(Modifier.height(22.dp))
    Text(
        "Sua presença,\ndo seu jeito.",
        color = RichXColors.TextPrimary,
        fontSize = 42.sp,
        lineHeight = 43.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-1.6).sp
    )
    Spacer(Modifier.height(14.dp))
    Text(
        "Presets com imagens, múltiplas contas e uma Rich Presence que fica exatamente como você desenhou.",
        color = RichXColors.TextSecondary,
        fontSize = 15.sp,
        lineHeight = 22.sp
    )
    Spacer(Modifier.height(18.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MiniTag("PRESETS")
        MiniTag("CONTAS")
        MiniTag("DISCORD RPC")
    }
}

@Composable
private fun PermissionStep(granted: Boolean, onRequest: () -> Unit) {
    StepHeader(
        icon = Icons.Filled.Info,
        label = "PASSO 01",
        title = "Deixe o RichX avisar.",
        body = "Uma notificação discreta mantém sua presença viva em segundo plano, mesmo com o app fechado."
    )
    GlassCard(Modifier.fillMaxWidth(), color = RichXColors.Surface.copy(alpha = 0.82f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(RichXColors.SurfaceSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = if (granted) RichXColors.Green else RichXColors.TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text("Notificações", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (granted) "Ativadas" else "Toque para permitir",
                    color = if (granted) RichXColors.Green else RichXColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            if (!granted) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(RichXColors.TextPrimary)
                        .clickable(onClick = onRequest)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Permitir", color = RichXColors.Bg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    Text(
        "Você pode mudar isso depois nas configurações do Android.",
        color = RichXColors.TextTertiary,
        fontSize = 12.sp
    )
}

@Composable
private fun AccountStep(onAddAccount: (String, (Result<Account>) -> Unit) -> Unit) {
    var token by rememberSaveable { mutableStateOf("") }
    var connecting by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var connected by rememberSaveable { mutableStateOf(false) }

    StepHeader(
        icon = Icons.Filled.Person,
        label = "PASSO 02",
        title = "Conecte sua conta.",
        body = "Cole o token da sua conta Discord. Ele fica só neste aparelho e nunca passa pelos nossos servidores."
    )
    GlassCard(Modifier.fillMaxWidth(), color = RichXColors.Surface.copy(alpha = 0.82f)) {
        RichTextField(
            value = token,
            onValueChange = { token = it; message = null },
            placeholder = "Token da conta Discord",
            visualTransformation = PasswordVisualTransformation(),
            keyboardType = KeyboardType.Password
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = when {
                connected -> "Conta conectada"
                connecting -> "Conectando…"
                else -> "Conectar conta"
            },
            enabled = !connecting && token.isNotBlank() && !connected,
            onClick = {
                connecting = true
                message = null
                onAddAccount(token) { result ->
                    connecting = false
                    result.onSuccess {
                        connected = true
                        token = ""
                        message = "Conectado como @${it.username}"
                    }.onFailure {
                        message = it.message ?: "Não foi possível conectar"
                    }
                }
            }
        )
        message?.let {
            Spacer(Modifier.height(10.dp))
            Text(
                it,
                color = if (connected) RichXColors.Green else RichXColors.Red,
                fontSize = 12.sp
            )
        }
    }
    Text(
        "Sem token em mãos? Você pode conectar depois em Contas.",
        color = RichXColors.TextTertiary,
        fontSize = 12.sp
    )
}

@Composable
private fun ThemeStep(
    light: Boolean,
    tilt3d: Boolean,
    onTheme: (Boolean) -> Unit,
    onTilt: (Boolean) -> Unit
) {
    StepHeader(
        icon = Icons.Filled.Settings,
        label = "PASSO 03",
        title = "Escolha seu clima.",
        body = "Um tema, cartões com profundidade e o mesmo cuidado em cada detalhe."
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ThemePreview(
            title = "Escuro",
            selected = !light,
            dark = true,
            modifier = Modifier.weight(1f),
            onClick = { onTheme(false) }
        )
        ThemePreview(
            title = "Claro",
            selected = light,
            dark = false,
            modifier = Modifier.weight(1f),
            onClick = { onTheme(true) }
        )
    }
    GlassCard(Modifier.fillMaxWidth(), color = RichXColors.Surface.copy(alpha = 0.82f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Cartões 3D", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text("Inclinação suave ao tocar", color = RichXColors.TextSecondary, fontSize = 12.sp)
            }
            RichSwitch(tilt3d, onTilt)
        }
    }
}

@Composable
private fun ThemePreview(
    title: String,
    selected: Boolean,
    dark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (dark) Color(0xFF000000) else Color(0xFFF2F2F7)
    val surface = if (dark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val ink = if (dark) Color.White else Color(0xFF111114)
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(surface)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(16.dp)).background(bg)
        ) {
            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth(0.7f).height(9.dp).clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.9f)))
                Box(Modifier.fillMaxWidth(0.45f).height(7.dp).clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.32f)))
                Spacer(Modifier.weight(1f))
                Box(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(9.dp)).background(ink.copy(alpha = 0.08f)))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = if (selected) RichXColors.TextPrimary else RichXColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (selected) RichXColors.TextPrimary else RichXColors.SurfaceSoft)
            )
        }
    }
}

@Composable
private fun StepHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(46.dp).clip(CircleShape).background(RichXColors.SurfaceSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = RichXColors.TextPrimary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        MonoLabel(label, color = RichXColors.TextTertiary, fontSize = 9)
    }
    Spacer(Modifier.height(6.dp))
    Text(
        title,
        color = RichXColors.TextPrimary,
        fontSize = 32.sp,
        lineHeight = 35.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-1).sp
    )
    Text(body, color = RichXColors.TextSecondary, fontSize = 14.sp, lineHeight = 21.sp)
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun MiniTag(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(RichXColors.TextPrimary.copy(alpha = 0.06f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        MonoLabel(text, color = RichXColors.TextSecondary, fontSize = 8)
    }
}

@Composable
private fun ProgressDots(step: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(STEP_COUNT) { index ->
            val active = index == step
            val width by animateDpAsState(
                targetValue = if (active) 24.dp else 6.dp,
                animationSpec = tween(320, easing = FastOutSlowInEasing),
                label = "dot$index"
            )
            Box(
                Modifier
                    .width(width)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) RichXColors.TextPrimary else RichXColors.TextTertiary.copy(alpha = 0.28f))
            )
        }
    }
}

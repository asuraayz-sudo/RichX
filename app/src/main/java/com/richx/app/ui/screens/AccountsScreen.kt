package com.richx.app.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.richx.app.ui.components.GifAsyncImage
import com.richx.app.data.Account
import com.richx.app.data.AppData
import com.richx.app.discord.DiscordMfaRequired
import com.richx.app.ui.components.EmptyState
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.RichTextField
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.motion.frostSource
import com.richx.app.ui.motion.FrostedHeader
import com.richx.app.ui.motion.pressable
import com.richx.app.ui.motion.rememberFrostedState
import com.richx.app.ui.motion.statusBarInset
import com.richx.app.ui.motion.rememberHeaderCollapse
import com.richx.app.ui.theme.RichXColors

@Composable
fun AccountsScreen(
    data: AppData,
    onSwitch: (String) -> Unit,
    onRemove: (String) -> Unit,
    onAdd: (String, (Result<Account>) -> Unit) -> Unit,
    onAddWithPassword: (String, String, (Result<Account>) -> Unit) -> Unit,
    onVerifyMfa: (String, String, Boolean, (Result<Account>) -> Unit) -> Unit,
    onRequestSms: (String, (Result<Unit>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showAdd by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var toRemove by remember { mutableStateOf<Account?>(null) }
    var token by remember { mutableStateOf("") }
    var authMode by remember { mutableStateOf(0) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var mfaTicket by remember { mutableStateOf<String?>(null) }
    var mfaSms by remember { mutableStateOf(false) }
    var smsSent by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun reset() {
        token = ""
        email = ""
        password = ""
        code = ""
        mfaTicket = null
        mfaSms = false
        smsSent = false
        error = null
        loading = false
        authMode = 0
    }

    fun finish(result: Result<Account>) {
        loading = false
        result.onSuccess {
            showAdd = false
            reset()
            Toast.makeText(context, "Conta @${it.username} conectada", Toast.LENGTH_SHORT).show()
        }.onFailure { failure ->
            if (failure is DiscordMfaRequired) {
                mfaTicket = failure.ticket
                mfaSms = failure.sms
                error = null
                if (failure.sms) {
                    onRequestSms(failure.ticket) { sms ->
                        smsSent = sms.isSuccess
                    }
                }
            } else {
                error = failure.message ?: "Não foi possível conectar"
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { if (!loading) { showAdd = false; reset() } },
            containerColor = RichXColors.SurfaceElevated,
            title = { Text("Conectar conta do Discord", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(RichXColors.Card)
                            .padding(4.dp)
                    ) {
                        listOf("Token", "E-mail e senha").forEachIndexed { index, label ->
                            val selected = authMode == index
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) RichXColors.SurfaceSoft else Color.Transparent)
                                    .clickable(enabled = !loading) {
                                        authMode = index
                                        error = null
                                        mfaTicket = null
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    color = if (selected) RichXColors.TextPrimary else RichXColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    if (mfaTicket == null && authMode == 0) {
                        Text(
                            "Cole o token da sua conta. Ele fica salvo apenas neste dispositivo.",
                            color = RichXColors.TextSecondary,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        RichTextField(
                            value = token,
                            onValueChange = { token = it; error = null },
                            placeholder = "Token do Discord",
                            visualTransformation = PasswordVisualTransformation()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Colar da área de transferência",
                                color = RichXColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(RichXColors.TextPrimary.copy(alpha = 0.08f))
                                    .clickable {
                                        clipboard.getText()?.text?.let { token = it.trim(); error = null }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                "Como obter?",
                                color = RichXColors.TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable { showHelp = true }
                            )
                        }
                    } else if (mfaTicket == null) {
                        Text(
                            "Entre com seu e-mail e senha do Discord. Sua senha não é armazenada, apenas o token resultante.",
                            color = RichXColors.TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        RichTextField(
                            value = email,
                            onValueChange = { email = it; error = null },
                            placeholder = "E-mail ou telefone",
                            keyboardType = KeyboardType.Email
                        )
                        Spacer(Modifier.height(10.dp))
                        RichTextField(
                            value = password,
                            onValueChange = { password = it; error = null },
                            placeholder = "Senha",
                            keyboardType = KeyboardType.Password,
                            visualTransformation = PasswordVisualTransformation()
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Se o Discord pedir captcha, entre pelo navegador e use a aba Token.",
                            color = RichXColors.TextTertiary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    } else {
                        Text(
                            if (mfaSms) "Digite o código enviado por SMS para concluir o login."
                            else "Digite o código de 6 dígitos do seu app autenticador.",
                            color = RichXColors.TextSecondary,
                            fontSize = 13.sp
                        )
                        if (mfaSms) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (smsSent) "Código enviado. Reenviar por SMS"
                                else "Enviar código por SMS",
                                color = RichXColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable(enabled = !loading) {
                                    onRequestSms(mfaTicket.orEmpty()) { sms ->
                                        smsSent = sms.isSuccess
                                        if (sms.isFailure) {
                                            error = sms.exceptionOrNull()?.message ?: "Falha ao enviar SMS"
                                        }
                                    }
                                }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        RichTextField(
                            value = code,
                            onValueChange = { code = it; error = null },
                            placeholder = "Código de verificação",
                            keyboardType = KeyboardType.Number
                        )
                    }

                    if (error != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(error ?: "", color = RichXColors.Red, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                val enabled = when {
                    loading -> false
                    mfaTicket != null -> code.isNotBlank()
                    authMode == 0 -> token.isNotBlank()
                    else -> email.isNotBlank() && password.isNotBlank()
                }
                TextButton(
                    enabled = enabled,
                    onClick = {
                        loading = true
                        error = null
                        val ticket = mfaTicket
                        when {
                            ticket != null -> onVerifyMfa(ticket, code, mfaSms) { finish(it) }
                            authMode == 0 -> onAdd(token) { finish(it) }
                            else -> onAddWithPassword(email, password) { finish(it) }
                        }
                    }
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = RichXColors.TextPrimary
                        )
                    } else {
                        Text(
                            when {
                                mfaTicket != null -> "Verificar"
                                authMode == 0 -> "Conectar"
                                else -> "Entrar"
                            },
                            color = RichXColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (!loading) {
                        showAdd = false
                        reset()
                    }
                }) {
                    Text("Cancelar", color = RichXColors.TextSecondary)
                }
            }
        )
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            containerColor = RichXColors.SurfaceElevated,
            title = { Text("Como obter seu token", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "1. Abra o Discord no navegador e faça login.\n\n" +
                        "2. Abra o DevTools (F12) → aba Network.\n\n" +
                        "3. Recarregue a página e clique em qualquer requisição para discord.com/api.\n\n" +
                        "4. Em Request Headers, copie o valor de Authorization.\n\n" +
                        "Nunca compartilhe esse token: ele dá acesso total à sua conta. O RichX guarda o token só no armazenamento privado do app.",
                    color = RichXColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelp = false }) {
                    Text("Entendi", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    toRemove?.let { account ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            containerColor = RichXColors.SurfaceElevated,
            title = { Text("Desconectar conta?", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "@${account.username} será removida do RichX. A presença ativa nessa conta será interrompida.",
                    color = RichXColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRemove(account.id)
                    toRemove = null
                }) { Text("Desconectar", color = RichXColors.Red, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { toRemove = null }) {
                    Text("Cancelar", color = RichXColors.TextSecondary)
                }
            }
        )
    }

    val listState = rememberLazyListState()
    val headerCollapse = rememberHeaderCollapse(listState)
    val hazeState = rememberFrostedState()
    val topInset = statusBarInset()

    Box(Modifier.fillMaxSize()) {
        FrostedHeader(hazeState, Modifier.fillMaxWidth()) {
        ScreenHeader(
            title = "Contas",
            subtitle = "Várias contas conectadas, uma presença por vez",
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
            collapse = headerCollapse,
            trailing = {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(RichXColors.TextPrimary)
                        .pressable { showAdd = true }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = RichXColors.Bg, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Conta", color = RichXColors.Bg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        )

        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().frostSource(hazeState),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 180.dp + topInset, bottom = 210.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        if (data.accounts.isEmpty()) {
            item {
                EmptyState(
                    title = "Nenhuma conta conectada",
                    subtitle = "Adicione o token da sua conta para começar a usar o Rich Presence.",
                    action = {
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(RichXColors.TextPrimary)
                                .clickable { showAdd = true }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Adicionar conta", color = RichXColors.Bg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                )
            }
        } else {
            items(data.accounts, key = { it.id }) { account ->
                val active = account.id == data.activeAccountId
                GlassCard(
                    Modifier.fillMaxWidth(),
                    color = RichXColors.Surface,
                    shape = RoundedCornerShape(26.dp),
                    padding = PaddingValues(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(RichXColors.SurfaceSoft)
                                .border(1.dp, if (active) RichXColors.TextPrimary.copy(alpha = 0.65f) else RichXColors.Stroke, CircleShape)
                        ) {
                            GifAsyncImage(
                                model = account.avatarUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                account.displayName,
                                color = RichXColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                account.handle,
                                color = RichXColors.TextSecondary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (active) {
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(RichXColors.TextPrimary.copy(alpha = 0.10f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(RichXColors.TextPrimary))
                                Spacer(Modifier.width(6.dp))
                                MonoLabel("EM USO", color = RichXColors.TextPrimary, fontSize = 9)
                            }
                        } else {
                            Text(
                                "Usar",
                                color = RichXColors.Bg,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(RichXColors.TextPrimary)
                                    .clickable { onSwitch(account.id) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Desconectar",
                            tint = RichXColors.TextTertiary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { toRemove = account }
                        )
                    }
                }
            }
        }

        if (data.accounts.isNotEmpty()) {
            item {
                GlassCard(
                    Modifier.fillMaxWidth().clickable { showAdd = true },
                    color = RichXColors.Card,
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(46.dp).clip(CircleShape).background(RichXColors.SurfaceSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = RichXColors.TextPrimary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Adicionar outra conta", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text("Troque de conta sem sair do app", color = RichXColors.TextSecondary, fontSize = 13.sp)
                        }
                        MonoLabel("ADICIONAR", color = RichXColors.TextTertiary, fontSize = 9)
                    }
                }
            }
        }

        item {
            GlassCard(
                Modifier.fillMaxWidth().clickable { showHelp = true },
                color = RichXColors.Card,
                padding = PaddingValues(18.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = RichXColors.TextSecondary, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Como obter o token", color = RichXColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Passo a passo pelo navegador, com segurança",
                            color = RichXColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    MonoLabel("ABRIR", color = RichXColors.TextTertiary, fontSize = 9)
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = null,
                    tint = RichXColors.TextTertiary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Ao alternar de conta, o RichX reconecta o gateway. Nenhum token sai do aparelho.",
                    color = RichXColors.TextTertiary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
    }
}

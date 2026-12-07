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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.richx.app.data.Account
import com.richx.app.data.AppData
import com.richx.app.ui.components.EmptyState
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.RichTextField
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.theme.RichXColors

@Composable
fun AccountsScreen(
    data: AppData,
    onSwitch: (String) -> Unit,
    onRemove: (String) -> Unit,
    onAdd: (String, (Result<Account>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showAdd by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var toRemove by remember { mutableStateOf<Account?>(null) }
    var token by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { if (!loading) showAdd = false },
            containerColor = RichXColors.SurfaceElevated,
            title = { Text("Conectar conta do Discord", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text(
                        "Cole o token da sua conta. Ele fica salvo apenas neste dispositivo.",
                        color = RichXColors.TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(14.dp))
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
                                .background(Color.White.copy(alpha = 0.08f))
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
                    if (error != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(error ?: "", color = RichXColors.Red, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !loading && token.isNotBlank(),
                    onClick = {
                        loading = true
                        error = null
                        onAdd(token) { result ->
                            loading = false
                            result.onSuccess {
                                showAdd = false
                                token = ""
                                Toast.makeText(context, "Conta @${it.username} conectada", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                error = it.message ?: "Não foi possível conectar"
                            }
                        }
                    }
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text("Conectar", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!loading) showAdd = false }) {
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
                    Text("Entendi", color = Color.White, fontWeight = FontWeight.SemiBold)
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

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 210.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenHeader(
                title = "Contas",
                subtitle = "Várias contas conectadas, uma presença por vez",
                trailing = {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { showAdd = true }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Conta", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            )
        }

        if (data.accounts.isEmpty()) {
            item {
                EmptyState(
                    title = "Nenhuma conta conectada",
                    subtitle = "Adicione o token da sua conta para começar a usar o Rich Presence.",
                    action = {
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { showAdd = true }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Adicionar conta", color = Color.Black, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                )
            }
        } else {
            items(data.accounts, key = { it.id }) { account ->
                val active = account.id == data.activeAccountId
                GlassCard(
                    Modifier.fillMaxWidth(),
                    color = Color(0xFF1C1C1E),
                    shape = RoundedCornerShape(26.dp),
                    padding = PaddingValues(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(RichXColors.SurfaceSoft)
                                .border(1.dp, if (active) Color.White.copy(alpha = 0.65f) else RichXColors.Stroke, CircleShape)
                        ) {
                            AsyncImage(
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
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(Color.White))
                                Spacer(Modifier.width(6.dp))
                                MonoLabel("EM USO", color = Color.White, fontSize = 9)
                            }
                        } else {
                            Text(
                                "Usar",
                                color = Color.Black,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White)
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
                    color = Color(0xFF1A1A1C),
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF2C2C2E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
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
                color = Color(0xFF1A1A1C),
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

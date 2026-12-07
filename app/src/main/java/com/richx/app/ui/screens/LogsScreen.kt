package com.richx.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.richx.app.ui.components.EmptyState
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.theme.RichXColors

@Composable
fun LogsScreen(
    lines: List<String>,
    onBack: () -> Unit,
    onClear: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .background(RichXColors.Bg)
            .statusBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Voltar", tint = RichXColors.TextPrimary)
            }
            Column(Modifier.weight(1f)) {
                Text("Logs", color = RichXColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                MonoLabel("DIAGNÓSTICO", color = RichXColors.TextTertiary, fontSize = 9)
            }
            TextButton(
                onClick = {
                    clipboard.setText(AnnotatedString(lines.joinToString("\n")))
                    Toast.makeText(context, "Logs copiados", Toast.LENGTH_SHORT).show()
                },
                enabled = lines.isNotEmpty()
            ) {
                Text("Copiar", color = if (lines.isEmpty()) RichXColors.TextTertiary else RichXColors.TextPrimary)
            }
            IconButton(onClick = onClear, enabled = lines.isNotEmpty()) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Limpar",
                    tint = if (lines.isEmpty()) RichXColors.TextTertiary else RichXColors.TextSecondary
                )
            }
        }

        if (lines.isEmpty()) {
            Column(Modifier.padding(20.dp)) {
                EmptyState(
                    title = "Nenhum log ainda",
                    subtitle = "Aplique um preset com imagem e volte aqui para copiar o diagnóstico."
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(lines) { line ->
                    Text(
                        text = line,
                        color = RichXColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

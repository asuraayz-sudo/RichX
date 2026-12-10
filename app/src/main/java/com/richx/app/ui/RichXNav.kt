package com.richx.app.ui

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.LocalImageLoader
import com.richx.app.RichXApp
import com.richx.app.ui.components.NowPlayingPill
import com.richx.app.ui.components.RichXBottomBar
import com.richx.app.ui.motion.reveal
import com.richx.app.ui.screens.AccountsScreen
import com.richx.app.ui.screens.DiscordScreen
import com.richx.app.ui.screens.AppearanceScreen
import com.richx.app.ui.screens.AutomationScreen
import com.richx.app.ui.screens.HomeScreen
import com.richx.app.ui.screens.LogsScreen
import com.richx.app.ui.screens.PresetEditorScreen
import com.richx.app.ui.screens.PresetsScreen
import com.richx.app.ui.screens.AppIntegrationScreen
import com.richx.app.ui.screens.AppsIntegrationScreen
import com.richx.app.ui.screens.IntegrationsScreen
import com.richx.app.ui.screens.LanguageScreen
import com.richx.app.ui.screens.SettingsScreen
import com.richx.app.ui.theme.RichXColors
import com.richx.app.util.AppLog
import com.richx.app.util.ApkInstaller
import com.richx.app.util.UpdateChecker
import java.io.File

@Composable
fun RichXRoot() {
    val viewModel: AppViewModel = viewModel()
    val data by viewModel.data.collectAsStateWithLifecycle()
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    val logs by AppLog.lines.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val topLevel = setOf("home", "presets", "accounts", "settings")
    val app = context.applicationContext as RichXApp
    var update by remember { mutableStateOf<UpdateChecker.Update?>(null) }
    var updatePhase by remember { mutableStateOf("idle") }
    var updateProgress by remember { mutableStateOf(0) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var updateApk by remember { mutableStateOf<File?>(null) }
    var updateAttempt by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { update = UpdateChecker.check(context) }
    LaunchedEffect(update?.url, updateAttempt) {
        val pending = update ?: return@LaunchedEffect
        updatePhase = "downloading"
        updateProgress = 0
        updateError = null
        val result = runCatching {
            ApkInstaller.download(context, pending.url) { updateProgress = it }
        }
        result.onSuccess { file ->
            updateApk = file
            if (ApkInstaller.canInstall(context)) {
                updatePhase = "installing"
                runCatching { ApkInstaller.install(context, file) }
                    .onSuccess { update = null }
                    .onFailure {
                        updatePhase = "permission"
                        updateError = it.message
                    }
            } else {
                updatePhase = "permission"
                ApkInstaller.openInstallPermission(context)
            }
        }.onFailure {
            updatePhase = "error"
            updateError = it.message ?: "Falha ao baixar a atualização"
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, updatePhase, updateApk) {
        val observer = LifecycleEventObserver { _, event ->
            val file = updateApk
            if (event == Lifecycle.Event.ON_RESUME && updatePhase == "permission" &&
                file != null && ApkInstaller.canInstall(context)
            ) {
                updatePhase = "installing"
                runCatching { ApkInstaller.install(context, file) }
                    .onSuccess { update = null }
                    .onFailure {
                        updatePhase = "permission"
                        updateError = it.message
                    }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val animatedImageLoader = LocalImageLoader.current
    val staticImageLoader = remember(app) { app.staticImageLoader }
    val freezeAllGifs = data.freezeGifs && data.freezeGifsEverywhere
    val freezeHomeGifs = data.freezeGifs && !data.freezeGifsEverywhere

    val toggleEnabled: (Boolean) -> Unit = { want ->
        if (!want) {
            viewModel.stopPresence()
        } else if (data.activeAccount == null) {
            navController.navigate("accounts")
        } else if (data.activePreset == null) {
            navController.navigate("presets")
        } else {
            viewModel.setEnabled(true)
        }
    }

    CompositionLocalProvider(
        LocalImageLoader provides if (freezeAllGifs) staticImageLoader else animatedImageLoader,
        LocalAppLanguage provides data.language
    ) {
    Box(Modifier.fillMaxSize().background(RichXColors.Bg)) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(tween(340)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = tween(420, easing = FastOutSlowInEasing)
                )
            },
            exitTransition = {
                fadeOut(tween(200)) + scaleOut(
                    targetScale = 1.03f,
                    animationSpec = tween(300)
                )
            },
            popEnterTransition = {
                fadeIn(tween(260)) + scaleIn(
                    initialScale = 0.96f,
                    animationSpec = tween(320, easing = FastOutSlowInEasing)
                )
            },
            popExitTransition = {
                fadeOut(tween(180)) + scaleOut(
                    targetScale = 0.96f,
                    animationSpec = tween(260)
                )
            }
        ) {
            composable("home") {
                CompositionLocalProvider(
                    LocalImageLoader provides if (freezeHomeGifs) staticImageLoader else animatedImageLoader
                ) {
                    HomeScreen(
                        data = data,
                        connection = connection,
                        onOpenDiscord = { navController.navigate("discord") },
                        onOpenEditor = { id -> navController.navigate("editor?presetId=$id") },
                        onApplyPreset = viewModel::applyPreset,
                        onStop = viewModel::stopPresence,
                        onOpenAccounts = { navController.navigate("accounts") },
                        onNewPreset = { navController.navigate("editor") },
                        onToggleEnabled = toggleEnabled,
                        profileBannerBackground = data.profileBannerBackground
                    )
                }
            }

            composable("presets") {
                PresetsScreen(
                    data = data,
                    onOpenEditor = { id -> navController.navigate("editor?presetId=$id") },
                    onApply = viewModel::applyPreset,
                    onStop = viewModel::stopPresence,
                    onNew = { navController.navigate("editor") }
                )
            }

            composable("accounts") {
                AccountsScreen(
                    data = data,
                    onSwitch = viewModel::switchAccount,
                    onRemove = viewModel::removeAccount,
                    onAdd = viewModel::addAccount,
                    onAddWithPassword = viewModel::addAccountWithPassword,
                    onVerifyMfa = viewModel::verifyMfa,
                    onRequestSms = viewModel::requestSmsCode
                )
            }

            composable("settings") {
                SettingsScreen(
                    data = data,
                    onOpenAppearance = { navController.navigate("appearance") },
                    onOpenDiscord = { navController.navigate("discord") },
                    onOpenAccounts = { navController.navigate("accounts") },
                    onOpenPresets = { navController.navigate("presets") },
                    onOpenLogs = { navController.navigate("logs") },
                    onOpenAutomation = { navController.navigate("automation") },
                    onOpenIntegrations = { navController.navigate("integrations") },
                    onOpenLanguage = { navController.navigate("language") },
                    onExportBackup = viewModel::exportBackup,
                    onImportBackup = viewModel::importBackup
                )
            }

            composable("language") {
                LanguageScreen(
                    language = data.language,
                    onBack = { navController.popBackStack() },
                    onSelect = viewModel::setLanguage
                )
            }

            composable("integrations") {
                IntegrationsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenApps = { navController.navigate("integrations/apps") }
                )
            }

            composable("integrations/apps") {
                AppsIntegrationScreen(
                    data = data,
                    onBack = { navController.popBackStack() },
                    onOpenApp = { pkg, label ->
                        navController.navigate("integration/app/${android.net.Uri.encode(pkg)}/${android.net.Uri.encode(label)}")
                    }
                )
            }

            composable("integration/app/{pkg}/{label}") { entry ->
                val pkg = android.net.Uri.decode(entry.arguments?.getString("pkg").orEmpty())
                val label = android.net.Uri.decode(entry.arguments?.getString("label").orEmpty())
                AppIntegrationScreen(
                    data = data,
                    packageName = pkg,
                    label = label,
                    onBack = { navController.popBackStack() },
                    onSave = viewModel::saveAppIntegration,
                    onRemove = viewModel::removeAppIntegration
                )
            }

            composable("automation") {
                AutomationScreen(
                    data = data,
                    onBack = { navController.popBackStack() },
                    onSave = viewModel::saveAutomation
                )
            }

            composable("appearance") {
                AppearanceScreen(
                    data = data,
                    onBack = { navController.popBackStack() },
                    onTheme = { light ->
                        viewModel.setLightTheme(light)
                        (context as? Activity)?.recreate()
                    },
                    onTilt = viewModel::setTilt,
                    onArtworkBackground = viewModel::setArtworkBackground,
                    onFreezeGifs = viewModel::setFreezeGifs,
                    onFreezeGifsEverywhere = viewModel::setFreezeGifsEverywhere,
                    onProfileBannerBackground = viewModel::setProfileBannerBackground
                )
            }

            composable("logs") {
                LogsScreen(
                    lines = logs,
                    onBack = { navController.popBackStack() },
                    onClear = AppLog::clear
                )
            }

            composable("discord") {
                DiscordScreen(
                    data = data,
                    connection = connection,
                    onBack = { navController.popBackStack() },
                    onToggleEnabled = toggleEnabled,
                    onOpenAccounts = { navController.navigate("accounts") },
                    onOpenPresets = { navController.navigate("presets") },
                    onEditPreset = { id -> navController.navigate("editor?presetId=$id") },
                    onSignOut = {
                        data.activeAccount?.let { viewModel.removeAccount(it.id) }
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = "editor?presetId={presetId}",
                arguments = listOf(navArgument("presetId") {
                    type = NavType.StringType
                    defaultValue = ""
                })
            ) { entry ->
                val presetId = entry.arguments?.getString("presetId").orEmpty().takeIf { it.isNotBlank() }
                PresetEditorScreen(
                    data = data,
                    presetId = presetId,
                    onBack = { navController.popBackStack() },
                    onSave = viewModel::savePreset,
                    onDelete = viewModel::deletePreset
                )
            }
        }

        val showChrome = topLevel.contains(route.orEmpty()) || route == "discord"
        if (showChrome) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(250.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to RichXColors.Bg.copy(alpha = 0.9f),
                            1f to RichXColors.Bg
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                .reveal(3),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = data.activePreset != null,
                    enter = fadeIn(tween(260)) + slideInVertically(tween(360)) { it / 3 },
                    exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 3 }
                ) {
                    data.activePreset?.let { preset ->
                        NowPlayingPill(
                            preset = preset,
                            active = data.enabled,
                            onClick = { navController.navigate("editor?presetId=${preset.id}") },
                            onToggle = {
                                if (data.enabled) viewModel.stopPresence() else viewModel.applyPreset(preset.id)
                            }
                        )
                    }
                }
                RichXBottomBar(
                    currentRoute = route,
                    onNavigate = { target ->
                        val popped = navController.popBackStack(target, inclusive = false)
                        if (!popped) {
                            navController.navigate(target) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    }
}

    update?.let { pending ->
        AlertDialog(
            onDismissRequest = { if (updatePhase != "installing") update = null },
            containerColor = RichXColors.SurfaceElevated,
            title = {
                Text(
                    if (updatePhase == "error") "Falha na atualização" else "Atualizando RichX",
                    color = RichXColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Versão ${pending.version} disponível.",
                        color = RichXColors.TextSecondary
                    )
                    when (updatePhase) {
                        "downloading" -> Text(
                            if (updateProgress > 0) "Baixando... $updateProgress%" else "Baixando...",
                            color = RichXColors.TextPrimary
                        )
                        "permission" -> Text(
                            if (ApkInstaller.canInstall(context)) {
                                "Toque em Instalar para concluir."
                            } else {
                                "Permita instalar apps desconhecidos para o RichX e volte."
                            },
                            color = RichXColors.TextPrimary
                        )
                        "installing" -> Text("Abrindo instalador...", color = RichXColors.TextPrimary)
                        "error" -> Text(
                            updateError ?: "Não foi possível baixar a atualização.",
                            color = RichXColors.TextSecondary
                        )
                    }
                }
            },
            confirmButton = {
                when (updatePhase) {
                    "permission" -> TextButton(onClick = {
                        val file = updateApk
                        if (file != null && ApkInstaller.canInstall(context)) {
                            updatePhase = "installing"
                            runCatching { ApkInstaller.install(context, file) }
                                .onSuccess { update = null }
                                .onFailure { updateError = it.message }
                        } else {
                            ApkInstaller.openInstallPermission(context)
                        }
                    }) {
                        Text(
                            if (ApkInstaller.canInstall(context)) "Instalar" else "Permitir",
                            color = RichXColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    "error" -> TextButton(onClick = {
                        updateAttempt += 1
                    }) {
                        Text("Tentar novamente", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    else -> {}
                }
            },
            dismissButton = {
                if (updatePhase != "installing") {
                    TextButton(onClick = { update = null }) {
                        Text(
                            if (updatePhase == "downloading") "Cancelar" else "Depois",
                            color = RichXColors.TextSecondary
                        )
                    }
                }
            }
        )
    }
}

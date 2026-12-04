package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ReconDatabase
import com.example.data.ReconRepository
import com.example.ui.AutoDorkQueueDialog
import com.example.ui.DorkLabScreen
import com.example.ui.InAppDorkWebViewDialog
import com.example.ui.ReconViewModel
import com.example.ui.ReconWorkbenchScreen
import com.example.ui.SavedReconLogScreen
import com.example.ui.WorkbenchTab
import com.example.ui.openExternalUrl
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = ReconDatabase.getInstance(applicationContext)
        val repository = ReconRepository(database.reconDao())

        setContent {
            MyApplicationTheme {
                val viewModel: ReconViewModel = viewModel(
                    factory = ReconViewModel.Factory(repository)
                )
                ReconPulseApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun ReconPulseApp(viewModel: ReconViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allAddons by viewModel.allAddons.collectAsStateWithLifecycle()
    val generatedDorks by viewModel.generatedDorks.collectAsStateWithLifecycle()
    val history by viewModel.historyList.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var activeWebViewTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = SlateSurface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = uiState.activeTab == WorkbenchTab.RECON,
                    onClick = { viewModel.selectTab(WorkbenchTab.RECON) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = "Recon Console"
                        )
                    },
                    label = { Text("Recon Console") },
                    modifier = Modifier.testTag("nav_tab_recon"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ObsidianBg,
                        selectedTextColor = CyanPrimary,
                        indicatorColor = CyanPrimary,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = uiState.activeTab == WorkbenchTab.DORK_LAB,
                    onClick = { viewModel.selectTab(WorkbenchTab.DORK_LAB) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = stringResource(R.string.tab_dork_lab)
                        )
                    },
                    label = { Text(stringResource(R.string.tab_dork_lab)) },
                    modifier = Modifier.testTag("nav_tab_dork_lab"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ObsidianBg,
                        selectedTextColor = CyanPrimary,
                        indicatorColor = CyanPrimary,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = uiState.activeTab == WorkbenchTab.SAVED_LOG,
                    onClick = { viewModel.selectTab(WorkbenchTab.SAVED_LOG) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = stringResource(R.string.tab_cases)
                        )
                    },
                    label = { Text("${stringResource(R.string.tab_cases)} (${history.size})") },
                    modifier = Modifier.testTag("nav_tab_saved_log"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ObsidianBg,
                        selectedTextColor = CyanPrimary,
                        indicatorColor = CyanPrimary,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.activeTab) {
                WorkbenchTab.RECON -> {
                    ReconWorkbenchScreen(
                        uiState = uiState,
                        allAddons = allAddons,
                        generatedDorks = generatedDorks,
                        onSelectMode = viewModel::selectMode,
                        onUpdateTargetInput = viewModel::updateTargetInput,
                        onRunScan = { viewModel.executeReconScan() },
                        onApplySample = viewModel::applyQuickSample,
                        onPivot = viewModel::pivotToTarget,
                        onSelectEngine = viewModel::selectSearchEngine,
                        onToggleAddon = viewModel::toggleDorkAddon,
                        onToggleAllAddons = viewModel::toggleAllAddonsForCurrentMode,
                        onDeleteCustomAddon = viewModel::deleteCustomAddon,
                        onToggleAdvancedModifiers = viewModel::toggleAdvancedModifiers,
                        onUpdateSiteRestriction = viewModel::updateSiteRestriction,
                        onUpdateExcludeTerms = viewModel::updateExcludeTerms,
                        onToggleFilterOnlyFound = viewModel::toggleFilterOnlyFound,
                        onOpenAutoQueue = viewModel::openAutoQueueLauncher,
                        onOpenInAppBrowser = { title, url ->
                            activeWebViewTarget = title to url
                        },
                        onExportDossier = {
                            val dossier = viewModel.buildExportDossierText()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "ReconPulse OSINT Dossier")
                                putExtra(Intent.EXTRA_TEXT, dossier)
                            }
                            context.startActivity(
                                Intent.createChooser(sendIntent, "Export OSINT Dossier")
                            )
                        },
                        onShowMessage = { msg ->
                            coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }

                WorkbenchTab.DORK_LAB -> {
                    DorkLabScreen(
                        uiState = uiState,
                        onBackToRecon = { viewModel.selectTab(WorkbenchTab.RECON) },
                        onUpdateLabMode = viewModel::updateLabMode,
                        onUpdateLabTargetPreview = viewModel::updateLabTargetPreview,
                        onUpdateLabTitle = viewModel::updateLabTitle,
                        onUpdateLabCategory = viewModel::updateLabCategory,
                        onUpdateLabDescription = viewModel::updateLabDescription,
                        onUpdateLabTemplate = viewModel::updateLabQueryTemplate,
                        onAppendOperator = viewModel::appendOperatorToLabTemplate,
                        onSaveCustomAddon = viewModel::saveCustomAddonFromLab,
                        onExecutePreviewInApp = { title, url ->
                            activeWebViewTarget = title to url
                        },
                        onShowMessage = { msg ->
                            coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }

                WorkbenchTab.SAVED_LOG -> {
                    SavedReconLogScreen(
                        history = history,
                        onBackToRecon = { viewModel.selectTab(WorkbenchTab.RECON) },
                        onReloadScan = { query, mode ->
                            viewModel.applyQuickSample(query, mode)
                        },
                        onDeleteItem = viewModel::deleteHistoryItem,
                        onClearAll = viewModel::clearAllHistory
                    )
                }
            }
        }
    }

    if (uiState.showAutoQueueSheet) {
        AutoDorkQueueDialog(
            dorks = generatedDorks,
            currentIndex = uiState.autoQueueIndex,
            onStep = { delta -> viewModel.advanceAutoQueueIndex(delta, generatedDorks.size) },
            onDismiss = viewModel::closeAutoQueueLauncher,
            onLaunchInApp = { title, url ->
                activeWebViewTarget = title to url
            },
            onShowMessage = { msg ->
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    activeWebViewTarget?.let { (title, url) ->
        InAppDorkWebViewDialog(
            title = title,
            url = url,
            onDismiss = { activeWebViewTarget = null },
            onOpenExternal = { extUrl ->
                openExternalUrl(context, extUrl) { err ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(err) }
                }
            }
        )
    }
}

package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DorkAddonTemplate
import com.example.model.GeneratedDorkUrl
import com.example.model.LiveProbeResult
import com.example.model.ProbeStatus
import com.example.model.ReconMode
import com.example.model.SearchEngine
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReconWorkbenchScreen(
    uiState: ReconUiState,
    allAddons: List<DorkAddonTemplate>,
    generatedDorks: List<GeneratedDorkUrl>,
    onSelectMode: (ReconMode) -> Unit,
    onUpdateTargetInput: (String) -> Unit,
    onRunScan: () -> Unit,
    onApplySample: (String, ReconMode) -> Unit,
    onPivot: (String, ReconMode) -> Unit,
    onSelectEngine: (SearchEngine) -> Unit,
    onToggleAddon: (String) -> Unit,
    onToggleAllAddons: (Boolean) -> Unit,
    onDeleteCustomAddon: (String) -> Unit,
    onToggleAdvancedModifiers: () -> Unit,
    onUpdateSiteRestriction: (String) -> Unit,
    onUpdateExcludeTerms: (String) -> Unit,
    onToggleFilterOnlyFound: () -> Unit,
    onOpenAutoQueue: () -> Unit,
    onOpenInAppBrowser: (String, String) -> Unit,
    onExportDossier: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val modeAddons = remember(allAddons, uiState.selectedMode) {
        allAddons.filter { it.mode == uiState.selectedMode }
    }
    val enabledModeAddonCount = remember(modeAddons, uiState.enabledAddonIds) {
        modeAddons.count { it.id in uiState.enabledAddonIds }
    }
    val visibleProbes = remember(uiState.liveProbeResults, uiState.filterOnlyFoundProbes) {
        if (uiState.filterOnlyFoundProbes) {
            uiState.liveProbeResults.filter { it.status == ProbeStatus.FOUND }
        } else {
            uiState.liveProbeResults
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("recon_workbench_list"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Tactical Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_osint_banner_1796417848302),
                    contentDescription = "OSINT Global Reconnaissance Topology Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBg.copy(alpha = 0.45f),
                                    ObsidianBg.copy(alpha = 0.88f),
                                    ObsidianBg
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = CyanPrimary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldSuccess)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "LIVE OSINT & DORK URL GENERATOR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPrimary
                                )
                            }
                        }

                        IconButton(
                            onClick = onExportDossier,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("export_dossier_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.action_batch_export),
                                tint = CyanPrimary
                            )
                        }
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Multi-vector username, email & phone footprinting with automated dork matrix",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // 2. Mode Selector (Username / Email / Phone) + Sample Target Presets
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReconMode.entries.forEach { mode ->
                        val isSelected = uiState.selectedMode == mode
                        val icon = when (mode) {
                            ReconMode.USERNAME -> Icons.Default.PersonSearch
                            ReconMode.EMAIL -> Icons.Default.AlternateEmail
                            ReconMode.PHONE -> Icons.Default.PhoneAndroid
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectMode(mode) }
                                .testTag("mode_tab_${mode.name.lowercase()}"),
                            color = if (isSelected) CyanPrimary.copy(alpha = 0.18f) else SlateSurface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) CyanPrimary else SlateBorder
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = mode.label,
                                    tint = if (isSelected) CyanPrimary else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) CyanPrimary else TextSecondary
                                )
                            }
                        }
                    }
                }

                // Quick Target Presets Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "QUICK TARGETS:",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    val samples = when (uiState.selectedMode) {
                        ReconMode.USERNAME -> listOf("torvalds", "octocat", "antirez", "gvanrossum")
                        ReconMode.EMAIL -> listOf("torvalds@linux-foundation.org", "security@github.com", "press@mozilla.com")
                        ReconMode.PHONE -> listOf("+1 415 555 0199", "+44 20 7946 0921", "+1 800 555 0100")
                    }
                    samples.forEach { sample ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onApplySample(sample, uiState.selectedMode) }
                                .testTag("sample_chip_${sample.filter { it.isLetterOrDigit() }}"),
                            color = SlateSurfaceElevated,
                            border = BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = sample,
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Target Input Console + Search Engine Selector + Advanced Modifiers
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val hintText = when (uiState.selectedMode) {
                        ReconMode.USERNAME -> stringResource(R.string.input_hint_username)
                        ReconMode.EMAIL -> stringResource(R.string.input_hint_email)
                        ReconMode.PHONE -> stringResource(R.string.input_hint_phone)
                    }

                    OutlinedTextField(
                        value = uiState.targetInput,
                        onValueChange = onUpdateTargetInput,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("target_input_field"),
                        placeholder = {
                            Text(
                                text = hintText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Radar,
                                contentDescription = "Target Identifier",
                                tint = CyanPrimary
                            )
                        },
                        trailingIcon = {
                            if (uiState.targetInput.isNotEmpty()) {
                                IconButton(
                                    onClick = { onUpdateTargetInput("") },
                                    modifier = Modifier.testTag("clear_input_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear target input",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboardController?.hide()
                                onRunScan()
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanPrimary,
                            unfocusedBorderColor = SlateBorder,
                            focusedContainerColor = ObsidianBg,
                            unfocusedContainerColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Search Engine Selector Row + Advanced Dork Filter Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = "Search Engine",
                                tint = AmberSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            SearchEngine.entries.forEach { engine ->
                                val selected = uiState.selectedEngine == engine
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectEngine(engine) },
                                    label = {
                                        Text(
                                            text = engine.displayName,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    modifier = Modifier.testTag("engine_chip_${engine.name.lowercase()}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberSecondary.copy(alpha = 0.2f),
                                        selectedLabelColor = AmberSecondary,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        selectedBorderColor = AmberSecondary,
                                        borderColor = SlateBorder
                                    )
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleAdvancedModifiers,
                            modifier = Modifier.testTag("toggle_advanced_modifiers_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Advanced Dork Modifiers",
                                tint = if (uiState.showAdvancedModifiers) CyanPrimary else TextSecondary
                            )
                        }
                    }

                    // Collapsible Global Dork Modifiers (site: filter & -exclude terms)
                    AnimatedVisibility(visible = uiState.showAdvancedModifiers) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianBg)
                                .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "GLOBAL DORK SCOPE MODIFIERS (OPTIONAL)",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = uiState.siteRestriction,
                                    onValueChange = onUpdateSiteRestriction,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("site_restriction_input"),
                                    label = { Text("Force site: (e.g. gov)", style = MaterialTheme.typography.labelSmall) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.labelMedium.copy(color = TextPrimary)
                                )
                                OutlinedTextField(
                                    value = uiState.excludeTerms,
                                    onValueChange = onUpdateExcludeTerms,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("exclude_terms_input"),
                                    label = { Text("Exclude (-term)", style = MaterialTheme.typography.labelSmall) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.labelMedium.copy(color = TextPrimary)
                                )
                            }
                        }
                    }

                    // Primary Execute Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                keyboardController?.hide()
                                onRunScan()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("run_recon_button"),
                            enabled = !uiState.isScanning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPrimary,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (uiState.isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianBg
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_running_probes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Radar,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_run_recon),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenAutoQueue,
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("auto_queue_launcher_button"),
                            border = BorderStroke(1.5.dp, AmberSecondary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberSecondary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesomeMotion,
                                contentDescription = "Auto-Run Dork Queue",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Auto-Dork (${generatedDorks.size})",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // 4. Optional Google Dork Add-Ons Toggle Matrix
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.section_dork_addons),
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberSecondary
                            )
                            Text(
                                text = "$enabledModeAddonCount of ${modeAddons.size} add-ons armed • URLs update automatically",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }

                        val allEnabled = enabledModeAddonCount == modeAddons.size
                        TextButton(
                            onClick = { onToggleAllAddons(!allEnabled) },
                            modifier = Modifier.testTag("toggle_all_addons_button")
                        ) {
                            Text(
                                text = if (allEnabled) "Disable All" else "Enable All",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanPrimary
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        modeAddons.forEach { addon ->
                            val isEnabled = addon.id in uiState.enabledAddonIds
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleAddon(addon.id) }
                                    .testTag("dork_addon_chip_${addon.id}"),
                                color = if (isEnabled) AmberSecondary.copy(alpha = 0.16f) else ObsidianBg,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isEnabled) AmberSecondary else SlateBorder
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isEnabled) AmberSecondary else TextMuted)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "[${addon.categoryTag}] ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isEnabled) AmberSecondary else TextMuted
                                    )
                                    Text(
                                        text = addon.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isEnabled) TextPrimary else TextSecondary
                                    )
                                    if (addon.isCustom) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete custom add-on",
                                            tint = CoralError,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onDeleteCustomAddon(addon.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Handle Permutation Pivots (when in Username mode & scanned)
        if (uiState.selectedMode == ReconMode.USERNAME && uiState.usernamePermutations.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "HANDLE PERMUTATION PIVOTS (TAP TO SCAN VARIATION)",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.usernamePermutations.forEach { alias ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onPivot(alias, ReconMode.USERNAME) },
                                color = SlateSurfaceElevated,
                                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "@$alias",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Live Telemetry & Direct Platform Probes Section
        if (uiState.liveProbeResults.isNotEmpty()) {
            item {
                val foundCount = uiState.liveProbeResults.count { it.status == ProbeStatus.FOUND }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.section_live_telemetry),
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanPrimary
                        )
                        Text(
                            text = "$foundCount positive hit(s) across ${uiState.liveProbeResults.size} live probes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    FilterChip(
                        selected = uiState.filterOnlyFoundProbes,
                        onClick = onToggleFilterOnlyFound,
                        label = {
                            Text(
                                text = "Hits Only ($foundCount)",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        modifier = Modifier.testTag("filter_found_probes_chip")
                    )
                }
            }

            items(visibleProbes, key = { it.id }) { probe ->
                LiveProbeCard(
                    probe = probe,
                    onOpenUrl = { url -> openExternalUrl(context, url, onShowMessage) },
                    onInspectInApp = { url -> onOpenInAppBrowser(probe.platformName, url) },
                    onPivot = onPivot,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // 7. Automatically Generated Google Dork URL Matrix
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.section_generated_dorks),
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberSecondary
                    )
                    val targetDisplay = uiState.targetInput.ifBlank {
                        when (uiState.selectedMode) {
                            ReconMode.USERNAME -> "torvalds (preview)"
                            ReconMode.EMAIL -> "security@github.com (preview)"
                            ReconMode.PHONE -> "+1 415 555 0199 (preview)"
                        }
                    }
                    Text(
                        text = "${generatedDorks.size} automatic ${uiState.selectedEngine.displayName} dork URL(s) for $targetDisplay",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        items(generatedDorks, key = { it.addonId }) { dork ->
            GeneratedDorkCard(
                dork = dork,
                onExecuteBrowser = { openExternalUrl(context, dork.encodedSearchUrl, onShowMessage) },
                onExecuteInApp = { onOpenInAppBrowser(dork.title, dork.encodedSearchUrl) },
                onCopyDork = {
                    copyToClipboard(context, "Dork Query", dork.rawDorkQuery)
                    onShowMessage("Copied raw dork query to clipboard")
                },
                onCopyUrl = {
                    copyToClipboard(context, "Dork Search URL", dork.encodedSearchUrl)
                    onShowMessage("Copied encoded ${dork.engine.displayName} URL to clipboard")
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
fun LiveProbeCard(
    probe: LiveProbeResult,
    onOpenUrl: (String) -> Unit,
    onInspectInApp: (String) -> Unit,
    onPivot: (String, ReconMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(probe.status == ProbeStatus.FOUND && probe.details.isNotEmpty()) }

    val (badgeColor, statusIcon, statusLabel) = when (probe.status) {
        ProbeStatus.FOUND -> Triple(EmeraldSuccess, Icons.Default.CheckCircle, "VERIFIED")
        ProbeStatus.WARNING -> Triple(AmberSecondary, Icons.Default.WarningAmber, "ALERT")
        ProbeStatus.INFO -> Triple(CyanPrimary, Icons.Default.Info, "TELEMETRY")
        ProbeStatus.NOT_FOUND -> Triple(TextMuted, Icons.Default.Close, "NO MATCH")
        ProbeStatus.ERROR -> Triple(CoralError, Icons.Default.ErrorOutline, "TIMEOUT")
        ProbeStatus.CHECKING -> Triple(CyanPrimary, Icons.Default.Radar, "PROBING")
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("probe_card_${probe.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (probe.status == ProbeStatus.FOUND) SlateSurfaceElevated else SlateSurface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (probe.status == ProbeStatus.FOUND) EmeraldSuccess.copy(alpha = 0.5f) else SlateBorder
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = statusLabel,
                        tint = badgeColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = probe.platformName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = badgeColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (probe.latencyMs > 0) {
                    Text(
                        text = "${probe.latencyMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Text(
                text = probe.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            AnimatedVisibility(visible = expanded && probe.details.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianBg)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    probe.details.forEach { (key, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$key:",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = value,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (probe.targetUrl != null || (probe.pivotQuery != null && probe.pivotMode != null)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (probe.pivotQuery != null && probe.pivotMode != null) {
                        OutlinedButton(
                            onClick = { onPivot(probe.pivotQuery, probe.pivotMode) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, AmberSecondary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberSecondary),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Pivot",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Pivot to @${probe.pivotQuery}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    if (probe.targetUrl != null) {
                        OutlinedButton(
                            onClick = { onInspectInApp(probe.targetUrl) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanPrimary),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "In-App Preview",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "In-App View",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        OutlinedButton(
                            onClick = { onOpenUrl(probe.targetUrl) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Launch,
                                contentDescription = "External Browser",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Browser",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GeneratedDorkCard(
    dork: GeneratedDorkUrl,
    onExecuteBrowser: () -> Unit,
    onExecuteInApp: () -> Unit,
    onCopyDork: () -> Unit,
    onCopyUrl: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dork_card_${dork.addonId}"),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = AmberSecondary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = dork.categoryTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dork.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                Text(
                    text = dork.engine.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanPrimary
                )
            }

            Text(
                text = dork.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            // Monospace Raw Dork Code Block
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianBg)
                    .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = dork.rawDorkQuery,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = CyanPrimary
                    )
                    HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))
                    Text(
                        text = dork.encodedSearchUrl,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onExecuteInApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanPrimary,
                        contentColor = ObsidianBg
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("execute_dork_inapp_${dork.addonId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Run Dork in App",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Run Dork",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onExecuteBrowser,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberSecondary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("execute_dork_browser_${dork.addonId}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Launch,
                        contentDescription = "Launch External Browser",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Browser",
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                OutlinedButton(
                    onClick = onCopyDork,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Dork Query",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Dork",
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                OutlinedButton(
                    onClick = onCopyUrl,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Text(
                        text = "URL",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun openExternalUrl(context: Context, url: String, onError: (String) -> Unit) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        onError("Unable to launch external browser for URL")
    }
}

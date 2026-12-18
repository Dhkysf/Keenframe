package io.github.dhkysf.keenframe.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.dhkysf.keenframe.R
import io.github.dhkysf.keenframe.core.guide.Composition
import io.github.dhkysf.keenframe.core.scan.ModelChoice
import io.github.dhkysf.keenframe.core.scan.ScanProvider
import io.github.dhkysf.keenframe.core.scan.isValidCustomModelId
import io.github.dhkysf.keenframe.scan.TestKeyState
import io.github.dhkysf.keenframe.scan.scanErrorMessage
import io.github.dhkysf.keenframe.scan.scanPrivacyNotice

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    mirrorFrontCamera: Boolean,
    onMirrorFrontCameraChange: (Boolean) -> Unit,
    glassBlurEnabled: Boolean,
    onGlassBlurEnabledChange: (Boolean) -> Unit,
    gridEnabled: Boolean,
    onGridEnabledChange: (Boolean) -> Unit,
    levelEnabled: Boolean,
    onLevelEnabledChange: (Boolean) -> Unit,
    exposureHintsEnabled: Boolean,
    onExposureHintsEnabledChange: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsEnabledChange: (Boolean) -> Unit,
    subjectGuideEnabled: Boolean,
    onSubjectGuideEnabledChange: (Boolean) -> Unit,
    composition: Composition,
    onCompositionChange: (Composition) -> Unit,
    scanProvider: ScanProvider,
    onScanProviderChange: (ScanProvider) -> Unit,
    hasApiKey: Boolean,
    apiKeyLast4: String,
    keyCorruptedSeq: Long,
    keySaveErrorSeq: Long,
    onConsumeKeySaveError: () -> Unit,
    testKeyState: TestKeyState,
    onSaveApiKey: (String) -> Unit,
    onRemoveApiKey: () -> Unit,
    onTestApiKey: () -> Unit,
    scanModelChoice: ModelChoice,
    onScanModelChoiceChange: (ModelChoice) -> Unit,
    scanCustomModelId: String,
    onScanCustomModelIdChange: (String) -> Unit,
    onOpenCameraReport: () -> Unit,
    onShowIntro: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val corruptedText = stringResource(R.string.scan_key_corrupted)
    val saveErrorText = stringResource(R.string.scan_key_save_failed)
    var showKeyDialog by remember { mutableStateOf(false) }
    var showRemoveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(keyCorruptedSeq) {
        if (keyCorruptedSeq > 0L) {
            snackbarHostState.showSnackbar(corruptedText)
        }
    }

    LaunchedEffect(keySaveErrorSeq) {
        if (keySaveErrorSeq > 0L) {
            try {
                snackbarHostState.showSnackbar(saveErrorText)
            } finally {
                onConsumeKeySaveError()
            }
        }
    }

    val versionName = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.settings)) },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Text(text = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            SectionHeader(title = stringResource(R.string.settings_section_camera))
            SwitchSettingRow(
                title = stringResource(R.string.setting_mirror_front_camera),
                help = stringResource(R.string.setting_mirror_front_camera_help),
                checked = mirrorFrontCamera,
                onCheckedChange = onMirrorFrontCameraChange
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionHeader(title = stringResource(R.string.settings_section_appearance))
            SwitchSettingRow(
                title = stringResource(R.string.setting_glass_blur),
                help = stringResource(R.string.setting_glass_blur_help),
                checked = glassBlurEnabled,
                onCheckedChange = onGlassBlurEnabledChange
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionHeader(title = stringResource(R.string.settings_section_guide))
            SwitchSettingRow(
                title = stringResource(R.string.setting_guide_grid),
                help = stringResource(R.string.setting_guide_grid_help),
                checked = gridEnabled,
                onCheckedChange = onGridEnabledChange
            )
            SwitchSettingRow(
                title = stringResource(R.string.setting_guide_level),
                help = stringResource(R.string.setting_guide_level_help),
                checked = levelEnabled,
                onCheckedChange = onLevelEnabledChange
            )
            SwitchSettingRow(
                title = stringResource(R.string.setting_guide_exposure),
                help = stringResource(R.string.setting_guide_exposure_help),
                checked = exposureHintsEnabled,
                onCheckedChange = onExposureHintsEnabledChange
            )
            SwitchSettingRow(
                title = stringResource(R.string.setting_guide_haptics),
                help = stringResource(R.string.setting_guide_haptics_help),
                checked = hapticsEnabled,
                onCheckedChange = onHapticsEnabledChange
            )
            SwitchSettingRow(
                title = stringResource(R.string.setting_guide_subject),
                help = stringResource(R.string.setting_guide_subject_help),
                checked = subjectGuideEnabled,
                onCheckedChange = onSubjectGuideEnabledChange
            )
            CompositionSettingRow(
                composition = composition,
                onCompositionChange = onCompositionChange
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            AiScanSettingsSection(
                scanProvider = scanProvider,
                onScanProviderChange = onScanProviderChange,
                hasApiKey = hasApiKey,
                apiKeyLast4 = apiKeyLast4,
                testKeyState = testKeyState,
                onAddOrReplaceKey = { showKeyDialog = true },
                onRemoveKey = { showRemoveDialog = true },
                onTestKey = onTestApiKey,
                onGetFreeKey = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://aistudio.google.com/apikey".toUri())
                    try {
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        // No browser available
                    }
                },
                modelChoice = scanModelChoice,
                onModelChoiceChange = onScanModelChoiceChange,
                customModelId = scanCustomModelId,
                onCustomModelIdChange = onScanCustomModelIdChange
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionHeader(title = stringResource(R.string.settings_section_about))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_app_version),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = versionName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenCameraReport)
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.camera_report),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onShowIntro)
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_show_intro),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }

    if (showKeyDialog) {
        ApiKeyDialog(
            provider = scanProvider,
            onDismiss = { showKeyDialog = false },
            onSave = { raw ->
                showKeyDialog = false
                onSaveApiKey(raw)
            }
        )
    }

    if (showRemoveDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            title = { Text(text = stringResource(R.string.scan_remove_key_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.scan_remove_key_message,
                        scanProvider.displayName
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveDialog = false
                        onRemoveApiKey()
                    }
                ) {
                    Text(text = stringResource(R.string.scan_remove_key))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) {
                    Text(text = stringResource(R.string.scan_cancel))
                }
            }
        )
    }
}

@Composable
private fun AiScanSettingsSection(
    scanProvider: ScanProvider,
    onScanProviderChange: (ScanProvider) -> Unit,
    hasApiKey: Boolean,
    apiKeyLast4: String,
    testKeyState: TestKeyState,
    onAddOrReplaceKey: () -> Unit,
    onRemoveKey: () -> Unit,
    onTestKey: () -> Unit,
    onGetFreeKey: () -> Unit,
    modelChoice: ModelChoice,
    onModelChoiceChange: (ModelChoice) -> Unit,
    customModelId: String,
    onCustomModelIdChange: (String) -> Unit
) {
    SectionHeader(title = stringResource(R.string.settings_section_ai_scan))

    ProviderSettingRow(
        provider = scanProvider,
        onProviderChange = onScanProviderChange
    )

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        val helperText = when (scanProvider) {
            ScanProvider.OPENROUTER -> stringResource(R.string.scan_provider_help_openrouter)
            ScanProvider.OPENAI, ScanProvider.ANTHROPIC ->
                stringResource(R.string.scan_provider_help_paid)
            ScanProvider.GEMINI -> null
        }
        if (helperText != null) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.scan_api_key_label, scanProvider.displayName),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = if (hasApiKey) {
                        stringResource(R.string.scan_api_key_masked, apiKeyLast4)
                    } else {
                        stringResource(R.string.scan_api_key_none)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = onAddOrReplaceKey,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(
                    text = stringResource(
                        if (hasApiKey) R.string.scan_replace_key else R.string.scan_add_key
                    )
                )
            }
        }

        if (hasApiKey) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onTestKey,
                    enabled = testKeyState !is TestKeyState.Testing,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    if (testKeyState is TestKeyState.Testing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(text = stringResource(R.string.scan_testing_key))
                    } else {
                        Text(text = stringResource(R.string.scan_test_key))
                    }
                }
                TextButton(
                    onClick = onRemoveKey,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.scan_remove_key),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        when (testKeyState) {
            is TestKeyState.Success -> {
                Text(
                    text = stringResource(
                        R.string.scan_test_key_ok,
                        testKeyState.provider.displayName
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            is TestKeyState.Error -> {
                Text(
                    text = scanErrorMessage(testKeyState.provider, testKeyState.code),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            else -> Unit
        }

        if (scanProvider == ScanProvider.GEMINI) {
            TextButton(
                onClick = onGetFreeKey,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(text = stringResource(R.string.scan_get_free_key))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.scan_model_label),
            style = MaterialTheme.typography.bodyLarge
        )

        val options = listOf(
            ModelChoice.FAST to stringResource(R.string.scan_model_fast, scanProvider.fast.modelId),
            ModelChoice.BETTER to stringResource(
                R.string.scan_model_better,
                scanProvider.better.modelId
            ),
            ModelChoice.CUSTOM to stringResource(R.string.scan_model_custom)
        )
        options.forEach { (choice, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = modelChoice == choice,
                        role = Role.RadioButton,
                        onClick = { onModelChoiceChange(choice) }
                    )
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = modelChoice == choice,
                    onClick = null
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        if (modelChoice == ModelChoice.CUSTOM) {
            var customDraft by remember(scanProvider, customModelId) {
                mutableStateOf(customModelId)
            }
            val trimmed = customDraft.trim()
            val isValid = trimmed.isNotEmpty() && isValidCustomModelId(scanProvider, trimmed)
            val invalidRes = if (scanProvider == ScanProvider.OPENROUTER) {
                R.string.scan_model_custom_invalid_openrouter
            } else {
                R.string.scan_model_custom_invalid
            }
            OutlinedTextField(
                value = customDraft,
                onValueChange = { next ->
                    customDraft = next
                    val nextTrimmed = next.trim()
                    if (isValidCustomModelId(scanProvider, nextTrimmed)) {
                        onCustomModelIdChange(nextTrimmed)
                    }
                },
                label = {
                    Text(
                        text = stringResource(
                            R.string.scan_model_custom_hint,
                            scanProvider.fast.modelId
                        )
                    )
                },
                isError = customDraft.isNotEmpty() && !isValid,
                supportingText = if (customDraft.isNotEmpty() && !isValid) {
                    { Text(text = stringResource(invalidRes)) }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = scanPrivacyNotice(scanProvider),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProviderSettingRow(
    provider: ScanProvider,
    onProviderChange: (ScanProvider) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = true }
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.scan_provider_label),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = provider.displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            ScanProvider.entries.forEach { option ->
                val isSelected = option == provider
                DropdownMenuItem(
                    text = { Text(text = option.displayName) },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onProviderChange(option)
                    },
                    modifier = Modifier.semantics { selected = isSelected }
                )
            }
        }
    }
}

@Composable
private fun ApiKeyDialog(
    provider: ScanProvider,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var showEmptyError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.scan_key_dialog_title, provider.displayName))
        },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    showEmptyError = false
                },
                label = { Text(text = stringResource(R.string.scan_key_dialog_hint)) },
                placeholder = { Text(text = provider.keyHint) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false
                ),
                singleLine = true,
                isError = showEmptyError,
                supportingText = if (showEmptyError) {
                    { Text(text = stringResource(R.string.scan_key_empty_error)) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = input.trim()
                    if (trimmed.isEmpty()) {
                        showEmptyError = true
                    } else {
                        onSave(trimmed)
                    }
                }
            ) {
                Text(text = stringResource(R.string.scan_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.scan_cancel))
            }
        }
    )
}

@Composable
private fun SwitchSettingRow(
    title: String,
    help: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = help,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}

@Composable
private fun CompositionSettingRow(
    composition: Composition,
    onCompositionChange: (Composition) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val labelFor: @Composable (Composition) -> String = { comp ->
        when (comp) {
            Composition.THIRDS -> stringResource(R.string.composition_thirds)
            Composition.CENTER -> stringResource(R.string.composition_center)
        }
    }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = true }
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.setting_guide_composition),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = labelFor(composition),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            Composition.entries.forEach { option ->
                val isSelected = option == composition
                DropdownMenuItem(
                    text = { Text(text = labelFor(option)) },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onCompositionChange(option)
                    },
                    modifier = Modifier.semantics { selected = isSelected }
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

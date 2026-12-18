package io.github.dhkysf.keenframe.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import io.github.dhkysf.keenframe.R
import io.github.dhkysf.keenframe.core.guide.Composition

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    mirrorFrontCamera: Boolean,
    onMirrorFrontCameraChange: (Boolean) -> Unit,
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
    onOpenCameraReport: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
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
        }
    }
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

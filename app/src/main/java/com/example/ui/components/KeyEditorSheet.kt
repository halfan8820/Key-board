package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomKeyEntity
import com.example.hid.HidKeyCatalog
import com.example.hid.HidModifiers
import com.example.hid.KeyCategory
import com.example.ui.theme.KeycapAccents
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.accentForKey

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KeyEditorSheet(
    keyToEdit: CustomKeyEntity?,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (label: String, subtitle: String, modifiers: Int, keyCode: Int, colorKey: String) -> Unit,
    onDelete: (CustomKeyEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var label by remember(keyToEdit) { mutableStateOf(keyToEdit?.label ?: "") }
    var subtitle by remember(keyToEdit) { mutableStateOf(keyToEdit?.subtitle ?: "") }
    var modifiers by remember(keyToEdit) { mutableIntStateOf(keyToEdit?.modifiers ?: HidModifiers.NONE) }
    var keyCode by remember(keyToEdit) { mutableIntStateOf(keyToEdit?.keyCode ?: 0x2C) }
    var colorKey by remember(keyToEdit) { mutableStateOf(keyToEdit?.colorKey ?: "orange") }
    var selectedCategory by remember { mutableStateOf(HidKeyCatalog.findByCode(keyCode).category) }
    var labelError by remember { mutableStateOf(false) }

    val activeAccent = accentForKey(colorKey)
    val comboPreview = HidKeyCatalog.formatCombo(modifiers, keyCode)
    val hexPreview = HidKeyCatalog.formatHex(modifiers, keyCode)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = StudioTextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(StudioBorder)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (keyToEdit == null) R.string.editor_title_new else R.string.editor_title_edit
                    ),
                    style = MaterialTheme.typography.headlineSmall
                )
                if (keyToEdit != null && canDelete) {
                    IconButton(
                        onClick = { onDelete(keyToEdit) },
                        modifier = Modifier.testTag("editor_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = StatusAlert
                        )
                    }
                }
            }

            // Live Keycap Preview Banner
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = activeAccent.surfaceTop,
                border = BorderStroke(1.5.dp, activeAccent.primary.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label.trim().uppercase().ifBlank { HidKeyCatalog.findByCode(keyCode).shortName },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = StudioTextPrimary
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioTextSecondary
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = activeAccent.primary.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, activeAccent.primary.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = comboPreview,
                                style = MaterialTheme.typography.labelLarge,
                                color = activeAccent.glow,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = hexPreview,
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextMuted
                        )
                    }
                }
            }

            // Quick Presets Strip
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.editor_section_presets),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioTextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HidKeyCatalog.presets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    label = preset.label
                                    subtitle = preset.subtitle
                                    modifiers = preset.modifiers
                                    keyCode = preset.keyCode
                                    colorKey = preset.colorKey
                                    selectedCategory = HidKeyCatalog.findByCode(preset.keyCode).category
                                    labelError = false
                                }
                        ) {
                            Text(
                                text = HidKeyCatalog.formatCombo(preset.modifiers, preset.keyCode),
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioTextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Label & Subtitle Inputs
            OutlinedTextField(
                value = label,
                onValueChange = {
                    if (it.length <= 14) {
                        label = it
                        labelError = false
                    }
                },
                label = { Text(stringResource(R.string.editor_field_label)) },
                placeholder = { Text(stringResource(R.string.editor_field_label_hint)) },
                isError = labelError,
                supportingText = if (labelError) {
                    { Text(stringResource(R.string.editor_error_empty_label)) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = activeAccent.primary,
                    unfocusedBorderColor = StudioBorder,
                    focusedContainerColor = StudioSurfaceHigh,
                    unfocusedContainerColor = StudioSurfaceHigh
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_label_input")
            )

            OutlinedTextField(
                value = subtitle,
                onValueChange = { if (it.length <= 36) subtitle = it },
                label = { Text(stringResource(R.string.editor_field_subtitle)) },
                placeholder = { Text(stringResource(R.string.editor_field_subtitle_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = activeAccent.primary,
                    unfocusedBorderColor = StudioBorder,
                    focusedContainerColor = StudioSurfaceHigh,
                    unfocusedContainerColor = StudioSurfaceHigh
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_subtitle_input")
            )

            // Modifier Toggles
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.editor_section_modifiers),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioTextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modSpecs = listOf(
                        "CTRL" to HidModifiers.CTRL,
                        "SHIFT" to HidModifiers.SHIFT,
                        "ALT" to HidModifiers.ALT,
                        "CMD" to HidModifiers.META
                    )
                    modSpecs.forEach { (name, flag) ->
                        val active = (modifiers and flag) != 0
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) activeAccent.primary else StudioSurfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (active) activeAccent.glow else StudioBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { modifiers = HidModifiers.toggle(modifiers, flag) }
                                .testTag("editor_mod_$name")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) activeAccent.onAccent else StudioTextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Key Category Tabs + Primary Key Picker
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.editor_section_primary_key),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioTextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) activeAccent.primary.copy(alpha = 0.22f) else StudioSurfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) activeAccent.primary else StudioBorder
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { selectedCategory = cat }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) activeAccent.glow else StudioTextSecondary
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HidKeyCatalog.keysForCategory(selectedCategory).forEach { spec ->
                        val isSelected = spec.code == keyCode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) activeAccent.primary else StudioSurfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) activeAccent.glow else StudioBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    keyCode = spec.code
                                    if (label.isBlank()) {
                                        label = spec.shortName
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = spec.shortName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) activeAccent.onAccent else StudioTextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Keycap Accent Color Swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.editor_section_color),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioTextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    KeycapAccents.forEach { swatch ->
                        val selected = swatch.key == colorKey
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { colorKey = swatch.key },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 40.dp else 32.dp)
                                    .clip(CircleShape)
                                    .background(swatch.primary)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) StudioTextPrimary else swatch.glow.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = swatch.label,
                                        tint = swatch.onAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Save / Cancel Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StudioBorder)
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = StudioTextPrimary
                    )
                }
                Button(
                    onClick = {
                        val finalLabel = label.trim()
                        if (finalLabel.isEmpty()) {
                            labelError = true
                        } else {
                            onSave(finalLabel, subtitle.trim(), modifiers, keyCode, colorKey)
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("editor_save_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeAccent.primary,
                        contentColor = activeAccent.onAccent
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

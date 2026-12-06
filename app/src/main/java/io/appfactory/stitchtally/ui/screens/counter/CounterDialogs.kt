package io.appfactory.stitchtally.ui.screens.counter

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.domain.model.CraftType

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NewProjectDialog(onDismiss: () -> Unit, onCreate: (NewProjectDraft) -> Unit) {
    var title by remember { mutableStateOf("") }
    var craft by remember { mutableStateOf(CraftType.KNITTING) }
    var targetRows by remember { mutableStateOf("60") }
    var stitches by remember { mutableStateOf("84") }
    var needle by remember { mutableStateOf("4.5 mm / US 7") }
    var yarn by remember { mutableStateOf("Merino DK") }

    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_new_project_title)) },
        text = {
            NewProjectFormFields(
                title = title,
                craft = craft,
                targetRows = targetRows,
                stitches = stitches,
                needle = needle,
                yarn = yarn,
                onTitle = { title = it },
                onCraft = { craft = it },
                onTargetRows = { targetRows = it.filter(Char::isDigit) },
                onStitches = { stitches = it.filter(Char::isDigit) },
                onNeedle = { needle = it },
                onYarn = { yarn = it },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onCreate(
                        NewProjectDraft(
                            title = title,
                            craftType = craft,
                            targetRows = targetRows.toIntOrNull() ?: 60,
                            stitches = stitches.toIntOrNull() ?: 84,
                            needleLabel = needle,
                            yarnLabel = yarn,
                        ),
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_new_project"),
            ) {
                Text(stringResource(R.string.action_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_new_project")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun NewProjectFormFields(
    title: String,
    craft: CraftType,
    targetRows: String,
    stitches: String,
    needle: String,
    yarn: String,
    onTitle: (String) -> Unit,
    onCraft: (CraftType) -> Unit,
    onTargetRows: (String) -> Unit,
    onStitches: (String) -> Unit,
    onNeedle: (String) -> Unit,
    onYarn: (String) -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = onTitle,
            label = { Text(stringResource(R.string.field_project_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_project_title"),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CraftType.entries.forEach { option ->
                FilterChip(
                    selected = craft == option,
                    onClick = { onCraft(option) },
                    label = { Text(stringResource(option.labelRes), maxLines = 1) },
                    modifier = Modifier.testTag("chip_new_craft_${option.name.lowercase()}"),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = targetRows,
                onValueChange = onTargetRows,
                label = { Text(stringResource(R.string.field_target_rows)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = stitches,
                onValueChange = onStitches,
                label = { Text(stringResource(R.string.field_stitches)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = needle,
            onValueChange = onNeedle,
            label = { Text(stringResource(R.string.field_needle_hook_size)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = yarn,
            onValueChange = onYarn,
            label = { Text(stringResource(R.string.field_yarn_colorway)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AddLinkedCounterDialog(onDismiss: () -> Unit, onAdd: (String, Int, Boolean) -> Unit) {
    var name by remember { mutableStateOf("") }
    var repeatLen by remember { mutableStateOf("8") }
    var linked by remember { mutableStateOf(true) }

    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_add_counter_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.field_counter_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_counter_name"),
                )
                OutlinedTextField(
                    value = repeatLen,
                    onValueChange = { repeatLen = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.field_repeat_length)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_counter_repeat"),
                )
                Row(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("switch_auto_advance")
                        .toggleable(
                            value = linked,
                            role = Role.Switch,
                            onValueChange = { linked = it },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.switch_auto_advance), modifier = Modifier.weight(1f))
                    Switch(checked = linked, onCheckedChange = null)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(name, repeatLen.toIntOrNull() ?: 8, linked)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_linked_counter"),
            ) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_linked_counter")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AddMilestoneDialog(defaultRow: Int, onDismiss: () -> Unit, onAdd: (Int, String, String) -> Unit) {
    var triggerRow by remember { mutableStateOf((defaultRow + 4).toString()) }
    var title by remember { mutableStateOf("") }
    var instruction by remember { mutableStateOf("") }

    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_add_milestone_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = triggerRow,
                    onValueChange = { triggerRow = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.field_trigger_row)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_milestone_row"),
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.field_milestone_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_milestone_title"),
                )
                OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text(stringResource(R.string.field_pattern_instruction)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("input_milestone_instruction"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(triggerRow.toIntOrNull() ?: 1, title, instruction)
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_milestone"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_milestone")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

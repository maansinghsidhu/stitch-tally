package io.appfactory.stitchtally.ui.screens.counter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.domain.model.CraftType

@Composable
fun NewProjectDialog(onDismiss: () -> Unit, onCreate: (NewProjectDraft) -> Unit) {
    var title by remember { mutableStateOf("") }
    var craft by remember { mutableStateOf(CraftType.KNITTING) }
    var targetRows by remember { mutableStateOf("60") }
    var stitches by remember { mutableStateOf("84") }
    var needle by remember { mutableStateOf("4.5 mm / US 7") }
    var yarn by remember { mutableStateOf("Merino DK") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Craft Project") },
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
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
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
            label = { Text("Project Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_project_title"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CraftType.entries.forEach { option ->
                FilterChip(
                    selected = craft == option,
                    onClick = { onCraft(option) },
                    label = { Text(option.label, maxLines = 1) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = targetRows,
                onValueChange = onTargetRows,
                label = { Text("Target Rows") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = stitches,
                onValueChange = onStitches,
                label = { Text("Stitches") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = needle,
            onValueChange = onNeedle,
            label = { Text("Needle or Hook Size") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = yarn,
            onValueChange = onYarn,
            label = { Text("Yarn & Colorway") },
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
        title = { Text("Add Repeat / Shaping Counter") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Counter Name (e.g. Cable Twist)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_counter_name"),
                )
                OutlinedTextField(
                    value = repeatLen,
                    onValueChange = { repeatLen = it.filter(Char::isDigit) },
                    label = { Text("Repeat Length (rows)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_counter_repeat"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Auto-advance with primary row", modifier = Modifier.weight(1f))
                    Switch(checked = linked, onCheckedChange = { linked = it })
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
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AddMilestoneDialog(defaultRow: Int, onDismiss: () -> Unit, onAdd: (Int, String, String) -> Unit) {
    var triggerRow by remember { mutableStateOf((defaultRow + 4).toString()) }
    var title by remember { mutableStateOf("") }
    var instruction by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Row Milestone Note") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = triggerRow,
                    onValueChange = { triggerRow = it.filter(Char::isDigit) },
                    label = { Text("Trigger Row #") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_milestone_row"),
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Milestone Title (e.g. Color B)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_milestone_title"),
                )
                OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text("Pattern Instruction") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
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
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

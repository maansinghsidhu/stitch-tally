package io.appfactory.stitchtally.ui.screens.counter

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.RowMilestoneNote
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.ui.components.ProBadgePill
import io.appfactory.stitchtally.ui.components.ProPreviewGateCard
import io.appfactory.stitchtally.ui.components.StitchTapRingCanvas
import io.appfactory.stitchtally.ui.theme.TabularMetricStyle

@Composable
fun CounterScreen(
    state: CounterUiState,
    onSelectProject: (Long) -> Unit,
    onCreateProject: (NewProjectDraft) -> Unit,
    onDeleteActiveProject: () -> Unit,
    onStepRow: (Int) -> Unit,
    onUndo: () -> Unit,
    onAddLinkedCounter: (String, Int, Boolean) -> Unit,
    onMutateLinkedCounter: (LinkedCounter, LinkedCounterAction) -> Unit,
    onAddMilestone: (Int, String, String) -> Unit,
    onUpdateMilestone: (RowMilestoneNote, Boolean) -> Unit,
    onUiFlag: (CounterUiFlag) -> Unit,
    onEnableProPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showNewProjectDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteProjectDialog by rememberSaveable { mutableStateOf(false) }
    var showAddCounterDialog by rememberSaveable { mutableStateOf(false) }
    var showAddMilestoneDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("counter_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header_bar") {
            ProjectSelectorRow(
                projects = state.projects,
                activeProjectId = state.activeProject?.id,
                onSelectProject = onSelectProject,
                onNewProjectClick = { showNewProjectDialog = true },
            )
        }
        if (!state.preferences.onboardingTipDismissed) {
            item(key = "onboarding_tip") {
                AtelierOnboardingTip(onDismiss = { onUiFlag(CounterUiFlag.DISMISS_TIP) })
            }
        }
        val activeProject = state.activeProject
        if (activeProject == null) {
            item(key = "empty_projects") {
                EmptyProjectCard(onCreateClick = { showNewProjectDialog = true })
            }
        } else {
            val callbacks =
                ActiveProjectCallbacks(
                    onStepRow = onStepRow,
                    onUndo = onUndo,
                    onMutateLinkedCounter = onMutateLinkedCounter,
                    onUpdateMilestone = onUpdateMilestone,
                    onUiFlag = onUiFlag,
                    onEnableProPreview = onEnableProPreview,
                    onOpenAddCounter = { showAddCounterDialog = true },
                    onOpenAddMilestone = { showAddMilestoneDialog = true },
                    onOpenDeleteProject = { showDeleteProjectDialog = true },
                )
            activeProjectItems(
                state = state,
                activeProject = activeProject,
                callbacks = callbacks,
            )
        }
    }

    CounterDialogsHost(
        state = state,
        showNewProjectDialog = showNewProjectDialog,
        showDeleteProjectDialog = showDeleteProjectDialog,
        showAddCounterDialog = showAddCounterDialog,
        showAddMilestoneDialog = showAddMilestoneDialog,
        onDismissNew = { showNewProjectDialog = false },
        onCreateProject = onCreateProject,
        onDismissDelete = { showDeleteProjectDialog = false },
        onConfirmDelete = {
            showDeleteProjectDialog = false
            onDeleteActiveProject()
        },
        onDismissAddCounter = { showAddCounterDialog = false },
        onAddLinkedCounter = onAddLinkedCounter,
        onDismissAddMilestone = { showAddMilestoneDialog = false },
        onAddMilestone = onAddMilestone,
    )
}

@Composable
private fun CounterDialogsHost(
    state: CounterUiState,
    showNewProjectDialog: Boolean,
    showDeleteProjectDialog: Boolean,
    showAddCounterDialog: Boolean,
    showAddMilestoneDialog: Boolean,
    onDismissNew: () -> Unit,
    onCreateProject: (NewProjectDraft) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissAddCounter: () -> Unit,
    onAddLinkedCounter: (String, Int, Boolean) -> Unit,
    onDismissAddMilestone: () -> Unit,
    onAddMilestone: (Int, String, String) -> Unit,
) {
    if (showNewProjectDialog) {
        NewProjectDialog(onDismiss = onDismissNew, onCreate = onCreateProject)
    }
    if (showDeleteProjectDialog && state.activeProject != null) {
        DeleteProjectConfirmDialog(
            projectTitle = state.activeProject.title,
            onDismiss = onDismissDelete,
            onConfirm = onConfirmDelete,
        )
    }
    if (showAddCounterDialog) {
        AddLinkedCounterDialog(onDismiss = onDismissAddCounter, onAdd = onAddLinkedCounter)
    }
    if (showAddMilestoneDialog && state.activeProject != null && state.tier == AppTier.PRO) {
        AddMilestoneDialog(
            defaultRow = state.activeProject.currentRow,
            onDismiss = onDismissAddMilestone,
            onAdd = onAddMilestone,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DeleteProjectConfirmDialog(projectTitle: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_delete_project_title)) },
        text = {
            Text(
                stringResource(R.string.dialog_delete_project_body, projectTitle),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_delete_project")) {
                Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private data class ActiveProjectCallbacks(
    val onStepRow: (Int) -> Unit,
    val onUndo: () -> Unit,
    val onMutateLinkedCounter: (LinkedCounter, LinkedCounterAction) -> Unit,
    val onUpdateMilestone: (RowMilestoneNote, Boolean) -> Unit,
    val onUiFlag: (CounterUiFlag) -> Unit,
    val onEnableProPreview: () -> Unit,
    val onOpenAddCounter: () -> Unit,
    val onOpenAddMilestone: () -> Unit,
    val onOpenDeleteProject: () -> Unit,
)

private fun LazyListScope.activeProjectItems(
    state: CounterUiState,
    activeProject: CounterProject,
    callbacks: ActiveProjectCallbacks,
) {
    val firstLinked = state.linkedCounters.firstOrNull { it.isLinkedToPrimary } ?: state.linkedCounters.firstOrNull()
    val matchingMilestone =
        if (state.tier == AppTier.PRO) {
            state.activeMilestoneBanner ?: state.milestones.firstOrNull {
                it.triggerRow == activeProject.currentRow && !it.isCompleted
            }
        } else {
            null
        }

    item(key = "active_project_meta") {
        ActiveProjectMetaStrip(
            project = activeProject,
            keepAwake = state.preferences.keepScreenAwake,
            onToggleKeepAwake = { callbacks.onUiFlag(CounterUiFlag.TOGGLE_KEEP_AWAKE) },
            onDeleteProject = callbacks.onOpenDeleteProject,
        )
    }
    if (matchingMilestone != null) {
        item(key = "milestone_alert_${matchingMilestone.id}") {
            MilestoneAlertBanner(
                note = matchingMilestone,
                onDismiss = { callbacks.onUiFlag(CounterUiFlag.DISMISS_BANNER) },
            )
        }
    }
    item(key = "tap_ring") {
        StitchTapRingCanvas(
            currentRow = activeProject.currentRow,
            targetRows = activeProject.targetRows,
            beadCount = firstLinked?.repeatLength ?: 8,
            filledBeads = firstLinked?.currentValue ?: (activeProject.currentRow % 8),
            canUndo = state.canUndo,
            hapticsEnabled = state.preferences.hapticsEnabled,
            milestoneActive = matchingMilestone != null,
            onIncrement = { callbacks.onStepRow(1) },
            onDecrement = { callbacks.onStepRow(-1) },
            onUndo = callbacks.onUndo,
        )
    }
    item(key = "linked_section_header") {
        SectionHeaderRow(
            title = stringResource(R.string.counter_linked_section_title),
            actionLabel = stringResource(R.string.counter_add_repeat),
            actionTag = "btn_add_linked_counter",
            onAction = callbacks.onOpenAddCounter,
        )
    }
    if (state.linkedCounters.isEmpty()) {
        item(key = "empty_linked") {
            Text(
                text = stringResource(R.string.counter_empty_linked),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        items(items = state.linkedCounters, key = { "linked_${it.id}" }) { counter ->
            LinkedCounterCard(
                counter = counter,
                onAction = { action -> callbacks.onMutateLinkedCounter(counter, action) },
            )
        }
    }
    item(key = "milestones_section") {
        MilestonesSection(
            tier = state.tier,
            currentRow = activeProject.currentRow,
            milestones = state.milestones,
            onAddClick = callbacks.onOpenAddMilestone,
            onUpdateMilestone = callbacks.onUpdateMilestone,
            onEnableProPreview = callbacks.onEnableProPreview,
        )
    }
}

@Composable
private fun ProjectSelectorRow(
    projects: List<CounterProject>,
    activeProjectId: Long?,
    onSelectProject: (Long) -> Unit,
    onNewProjectClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onNewProjectClick, modifier = Modifier.testTag("btn_new_project")) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.counter_new_project), maxLines = 1)
            }
        }
        if (projects.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                projects.forEach { project ->
                    FilterChip(
                        selected = project.id == activeProjectId,
                        onClick = { onSelectProject(project.id) },
                        label = { Text(project.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("chip_project_${project.id}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun AtelierOnboardingTip(onDismiss: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.counter_onboarding_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp).testTag("btn_dismiss_tip")) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.counter_dismiss_tip_cd),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun ActiveProjectMetaStrip(
    project: CounterProject,
    keepAwake: Boolean,
    onToggleKeepAwake: () -> Unit,
    onDeleteProject: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${stringResource(project.craftType.labelRes)} · ${project.needleOrHookLabel}",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.counter_meta_yarn_stitches, project.yarnLabel, project.currentStitches),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AssistChip(
            onClick = onToggleKeepAwake,
            label = {
                Text(
                    stringResource(if (keepAwake) R.string.counter_awake_on else R.string.counter_awake_off),
                    maxLines = 1,
                )
            },
            leadingIcon = { Icon(Icons.Rounded.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("chip_keep_awake"),
        )
        IconButton(onClick = onDeleteProject, modifier = Modifier.size(48.dp).testTag("btn_delete_project")) {
            Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.counter_delete_project_cd, project.title),
            )
        }
    }
}

@Composable
private fun MilestoneAlertBanner(note: RowMilestoneNote, onDismiss: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("milestone_alert_banner"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.counter_milestone_banner_title, note.triggerRow, note.title),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(text = note.instruction, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp).testTag("btn_dismiss_milestone_banner"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.counter_dismiss_milestone_cd))
            }
        }
    }
}

@Composable
private fun LinkedCounterCard(counter: LinkedCounter, onAction: (LinkedCounterAction) -> Unit) {
    val progress =
        if (counter.repeatLength > 0) {
            (counter.currentValue.toFloat() / counter.repeatLength.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    val modeLabel =
        stringResource(
            if (counter.isLinkedToPrimary) R.string.counter_mode_auto_linked else R.string.counter_mode_manual,
        )
    Card(
        modifier = Modifier.fillMaxWidth().testTag("linked_counter_card_${counter.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = counter.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.counter_repeats_status, counter.completedRepeats, modeLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${counter.currentValue}/${counter.repeatLength}",
                    style = TabularMetricStyle,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            LinkedCounterControls(counter = counter, onAction = onAction)
        }
    }
}

@Composable
private fun LinkedCounterControls(counter: LinkedCounter, onAction: (LinkedCounterAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = { onAction(LinkedCounterAction.DECREMENT) },
                modifier = Modifier.testTag("btn_linked_dec_${counter.id}"),
            ) {
                Icon(
                    Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.counter_linked_decrement_cd, counter.name),
                )
            }
            IconButton(
                onClick = { onAction(LinkedCounterAction.INCREMENT) },
                modifier = Modifier.testTag("btn_linked_inc_${counter.id}"),
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.counter_increment_cd, counter.name),
                )
            }
            IconButton(
                onClick = { onAction(LinkedCounterAction.RESET) },
                modifier = Modifier.testTag("btn_linked_reset_${counter.id}"),
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.counter_reset_cd, counter.name),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = { onAction(LinkedCounterAction.TOGGLE_LINK) },
                modifier = Modifier.testTag("btn_linked_link_${counter.id}"),
            ) {
                Icon(
                    imageVector = if (counter.isLinkedToPrimary) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                    contentDescription = stringResource(R.string.counter_toggle_link_cd, counter.name),
                    tint =
                    if (counter.isLinkedToPrimary) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            IconButton(
                onClick = { onAction(LinkedCounterAction.DELETE) },
                modifier = Modifier.testTag("btn_linked_del_${counter.id}"),
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.counter_delete_cd, counter.name),
                )
            }
        }
    }
}

@Composable
private fun MilestonesSection(
    tier: AppTier,
    currentRow: Int,
    milestones: List<RowMilestoneNote>,
    onAddClick: () -> Unit,
    onUpdateMilestone: (RowMilestoneNote, Boolean) -> Unit,
    onEnableProPreview: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.counter_milestones_title),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ProBadgePill()
            }
            if (tier == AppTier.PRO) {
                TextButton(onClick = onAddClick, modifier = Modifier.testTag("btn_add_milestone")) {
                    Text(stringResource(R.string.counter_add_note), maxLines = 1)
                }
            }
        }
        if (tier != AppTier.PRO) {
            ProPreviewGateCard(
                title = stringResource(R.string.counter_milestones_gate_title),
                description = stringResource(R.string.counter_milestones_gate_desc),
                highlights =
                listOf(
                    stringResource(R.string.counter_milestones_gate_h1),
                    stringResource(R.string.counter_milestones_gate_h2),
                    stringResource(R.string.counter_milestones_gate_h3),
                ),
                onEnableProPreview = onEnableProPreview,
            )
        } else if (milestones.isEmpty()) {
            Text(
                text = stringResource(R.string.counter_milestones_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            milestones.forEach { note ->
                MilestoneNoteRow(note = note, currentRow = currentRow, onUpdate = onUpdateMilestone)
            }
        }
    }
}

@Composable
private fun MilestoneNoteRow(note: RowMilestoneNote, currentRow: Int, onUpdate: (RowMilestoneNote, Boolean) -> Unit) {
    val isReached = currentRow >= note.triggerRow
    Surface(
        color =
        if (note.triggerRow == currentRow) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onUpdate(note, false) },
                modifier = Modifier.testTag("btn_milestone_toggle_${note.id}"),
            ) {
                Icon(
                    imageVector =
                    if (note.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = stringResource(R.string.counter_toggle_milestone_cd, note.title),
                    tint =
                    if (note.isCompleted || isReached) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                val isCurrentRow = note.triggerRow == currentRow
                Text(
                    text = stringResource(R.string.counter_milestone_row_title, note.triggerRow, note.title),
                    style = MaterialTheme.typography.titleSmall,
                    color =
                    if (isCurrentRow) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = note.instruction,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                    if (isCurrentRow) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            IconButton(
                onClick = { onUpdate(note, true) },
                modifier = Modifier.testTag("btn_milestone_del_${note.id}"),
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.counter_delete_milestone_cd),
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(title: String, actionLabel: String, actionTag: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onAction, modifier = Modifier.testTag(actionTag)) {
            Text(actionLabel, maxLines = 1)
        }
    }
}

@Composable
private fun EmptyProjectCard(onCreateClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.counter_empty_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.counter_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onCreateClick,
                modifier = Modifier.testTag("btn_empty_create_project"),
            ) { Text(stringResource(R.string.counter_empty_cta)) }
        }
    }
}

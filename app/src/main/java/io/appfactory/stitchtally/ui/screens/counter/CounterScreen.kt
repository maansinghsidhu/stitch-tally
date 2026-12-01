package io.appfactory.stitchtally.ui.screens.counter

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onCreateProject: (String, io.appfactory.stitchtally.domain.model.CraftType, Int, Int, String, String) -> Unit,
    onStepRow: (Int) -> Unit,
    onUndo: () -> Unit,
    onAddLinkedCounter: (String, Int, Boolean) -> Unit,
    onMutateLinkedCounter: (LinkedCounter, LinkedCounterAction) -> Unit,
    onAddMilestone: (Int, String, String) -> Unit,
    onToggleMilestone: (RowMilestoneNote) -> Unit,
    onDeleteMilestone: (Long) -> Unit,
    onToggleKeepAwake: () -> Unit,
    onDismissTip: () -> Unit,
    onDismissBanner: () -> Unit,
    onEnableProPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showAddCounterDialog by remember { mutableStateOf(false) }
    var showAddMilestoneDialog by remember { mutableStateOf(false) }

    val activeProject = state.activeProject
    val firstLinked = state.linkedCounters.firstOrNull { it.isLinkedToPrimary } ?: state.linkedCounters.firstOrNull()
    val matchingMilestone =
        state.activeMilestoneBanner ?: activeProject?.let { proj ->
            state.milestones.firstOrNull { it.triggerRow == proj.currentRow && !it.isCompleted }
        }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("counter_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header_bar") {
            ProjectSelectorRow(
                projects = state.projects,
                activeProjectId = activeProject?.id,
                onSelectProject = onSelectProject,
                onNewProjectClick = { showNewProjectDialog = true },
            )
        }

        if (!state.preferences.onboardingTipDismissed) {
            item(key = "onboarding_tip") {
                AtelierOnboardingTip(onDismiss = onDismissTip)
            }
        }

        if (activeProject == null) {
            item(key = "empty_projects") {
                EmptyProjectCard(onCreateClick = { showNewProjectDialog = true })
            }
        } else {
            item(key = "active_project_meta") {
                ActiveProjectMetaStrip(
                    project = activeProject,
                    keepAwake = state.preferences.keepScreenAwake,
                    onToggleKeepAwake = onToggleKeepAwake,
                )
            }

            if (matchingMilestone != null) {
                item(key = "milestone_alert_${matchingMilestone.id}") {
                    MilestoneAlertBanner(
                        note = matchingMilestone,
                        onDismiss = onDismissBanner,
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
                    onIncrement = { onStepRow(1) },
                    onDecrement = { onStepRow(-1) },
                    onUndo = onUndo,
                )
            }

            item(key = "linked_section_header") {
                SectionHeaderRow(
                    title = "Linked Repeats & Shaping",
                    actionLabel = "Add Repeat",
                    actionTag = "btn_add_linked_counter",
                    onAction = { showAddCounterDialog = true },
                )
            }

            if (state.linkedCounters.isEmpty()) {
                item(key = "empty_linked") {
                    Text(
                        text = "No repeat counters yet. Add a cable, raglan, or stripe repeat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(items = state.linkedCounters, key = { "linked_${it.id}" }) { counter ->
                    LinkedCounterCard(
                        counter = counter,
                        onAction = { action -> onMutateLinkedCounter(counter, action) },
                    )
                }
            }

            item(key = "milestones_section") {
                MilestonesSection(
                    tier = state.tier,
                    currentRow = activeProject.currentRow,
                    milestones = state.milestones,
                    onAddClick = { showAddMilestoneDialog = true },
                    onToggle = onToggleMilestone,
                    onDelete = onDeleteMilestone,
                    onEnableProPreview = onEnableProPreview,
                )
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onCreate = onCreateProject,
        )
    }
    if (showAddCounterDialog) {
        AddLinkedCounterDialog(
            onDismiss = { showAddCounterDialog = false },
            onAdd = onAddLinkedCounter,
        )
    }
    if (showAddMilestoneDialog && activeProject != null) {
        AddMilestoneDialog(
            defaultRow = activeProject.currentRow,
            onDismiss = { showAddMilestoneDialog = false },
            onAdd = onAddMilestone,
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
                text = "StitchTally",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = onNewProjectClick,
                modifier = Modifier.testTag("btn_new_project"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Project", maxLines = 1)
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
                        label = {
                            Text(
                                text = project.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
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
                text = "Tap the Stitch Ring to advance your row and all linked cable/shaping repeats together.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp).testTag("btn_dismiss_tip"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss tip",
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
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${project.craftType.label} · ${project.needleOrHookLabel}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${project.yarnLabel} · ${project.currentStitches} sts",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AssistChip(
            onClick = onToggleKeepAwake,
            label = { Text(if (keepAwake) "Awake On" else "Awake Off", maxLines = 1) },
            leadingIcon = {
                Icon(Icons.Rounded.LightMode, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            modifier = Modifier.testTag("chip_keep_awake"),
        )
    }
}

@Composable
private fun MilestoneAlertBanner(
    note: RowMilestoneNote,
    onDismiss: () -> Unit,
) {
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
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Row ${note.triggerRow} Milestone · ${note.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = note.instruction,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss milestone alert")
            }
        }
    }
}

@Composable
private fun LinkedCounterCard(
    counter: LinkedCounter,
    onAction: (LinkedCounterAction) -> Unit,
) {
    val progress =
        if (counter.repeatLength > 0) {
            (counter.currentValue.toFloat() / counter.repeatLength.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    Card(
        modifier = Modifier.fillMaxWidth().testTag("linked_counter_card_${counter.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = counter.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Repeats done: ${counter.completedRepeats} · " +
                            if (counter.isLinkedToPrimary) "Auto-linked" else "Manual",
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { onAction(LinkedCounterAction.DECREMENT) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrement ${counter.name}")
                    }
                    IconButton(onClick = { onAction(LinkedCounterAction.INCREMENT) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increment ${counter.name}")
                    }
                    IconButton(onClick = { onAction(LinkedCounterAction.RESET) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset ${counter.name}")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { onAction(LinkedCounterAction.TOGGLE_LINK) }) {
                        Icon(
                            imageVector = if (counter.isLinkedToPrimary) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                            contentDescription = "Toggle link for ${counter.name}",
                            tint =
                                if (counter.isLinkedToPrimary) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }
                    IconButton(onClick = { onAction(LinkedCounterAction.DELETE) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${counter.name}")
                    }
                }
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
    onToggle: (RowMilestoneNote) -> Unit,
    onDelete: (Long) -> Unit,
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
                    text = "Pattern Row Notes",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ProBadgePill()
            }
            if (tier == AppTier.PRO) {
                TextButton(onClick = onAddClick, modifier = Modifier.testTag("btn_add_milestone")) {
                    Text("+ Note", maxLines = 1)
                }
            }
        }

        if (tier != AppTier.PRO) {
            ProPreviewGateCard(
                title = "Row Milestones & Chart Notes",
                description =
                    "Schedule automatic alerts like \"Change to Color B on Row 24\" or sleeve division reminders.",
                highlights =
                    listOf(
                        "Automatic row-trigger banners & long-press haptics",
                        "Checkable chart progress log per project",
                        "Included in Printable Project Card PDF export",
                    ),
                onEnableProPreview = onEnableProPreview,
            )
        } else if (milestones.isEmpty()) {
            Text(
                text = "No row milestones yet. Tap + Note to schedule your next shaping or color change.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            milestones.forEach { note ->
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
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { onToggle(note) }) {
                            Icon(
                                imageVector =
                                    if (note.isCompleted) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.RadioButtonUnchecked
                                    },
                                contentDescription = "Toggle milestone ${note.title}",
                                tint =
                                    if (note.isCompleted || isReached) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    },
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Row ${note.triggerRow} · ${note.title}",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = note.instruction,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDelete(note.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete milestone")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    actionTag: String,
    onAction: () -> Unit,
) {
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
            Text("Start Your Pattern Book", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Create a knitting or crochet project with linked cable, shaping, and colorwork counters.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onCreateClick) {
                Text("Create First Project")
            }
        }
    }
}

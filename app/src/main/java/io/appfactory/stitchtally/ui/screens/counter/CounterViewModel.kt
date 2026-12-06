package io.appfactory.stitchtally.ui.screens.counter

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.stitchtally.AppContainer
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.data.preferences.StitchPreferences
import io.appfactory.stitchtally.data.preferences.StitchPreferencesRepository
import io.appfactory.stitchtally.data.repository.CraftExtrasRepository
import io.appfactory.stitchtally.data.repository.StitchTallyRepository
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.RowChangeSnapshot
import io.appfactory.stitchtally.domain.model.RowMilestoneNote
import io.appfactory.stitchtally.platform.AppLocaleManager
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.EntitlementRepository
import io.appfactory.stitchtally.platform.StitchTallyWidgetUpdater
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NewProjectDraft(
    val title: String,
    val craftType: CraftType,
    val targetRows: Int,
    val stitches: Int,
    val needleLabel: String,
    val yarnLabel: String,
)

enum class LinkedCounterAction {
    INCREMENT,
    DECREMENT,
    RESET,
    TOGGLE_LINK,
    DELETE,
}

enum class CounterUiFlag {
    TOGGLE_KEEP_AWAKE,
    DISMISS_TIP,
    DISMISS_BANNER,
    DELETE_ACTIVE_PROJECT,
}

data class CounterUiState(
    val projects: List<CounterProject> = emptyList(),
    val activeProject: CounterProject? = null,
    val linkedCounters: List<LinkedCounter> = emptyList(),
    val milestones: List<RowMilestoneNote> = emptyList(),
    val preferences: StitchPreferences = StitchPreferences(),
    val tier: AppTier = AppTier.FREE,
    val canUndo: Boolean = false,
    val activeMilestoneBanner: RowMilestoneNote? = null,
    val toastMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class CounterViewModel(
    private val stitchRepository: StitchTallyRepository,
    private val craftExtrasRepository: CraftExtrasRepository,
    private val preferencesRepository: StitchPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val appContext: Context? = null,
) : ViewModel() {
    private val undoStack = MutableStateFlow<List<RowChangeSnapshot>>(emptyList())
    private val milestoneBanner = MutableStateFlow<RowMilestoneNote?>(null)
    private val dismissedBannerKey = MutableStateFlow<Pair<Long, Int>?>(null)
    private val toastMessage = MutableStateFlow<String?>(null)

    private val activeProjectFlow =
        combine(
            stitchRepository.observeProjects(),
            preferencesRepository.preferences,
        ) { projects, prefs ->
            projects.firstOrNull { it.id == prefs.activeProjectId } ?: projects.firstOrNull()
        }

    private val activeDetailsFlow =
        activeProjectFlow.flatMapLatest { project ->
            if (project == null) {
                flowOf(
                    Triple<CounterProject?, List<LinkedCounter>, List<RowMilestoneNote>>(
                        null,
                        emptyList(),
                        emptyList(),
                    ),
                )
            } else {
                combine(
                    craftExtrasRepository.observeLinkedCounters(project.id),
                    craftExtrasRepository.observeMilestones(project.id),
                ) { counters, notes ->
                    Triple(project, counters, notes)
                }
            }
        }

    private val persistentFlow =
        combine(
            stitchRepository.observeProjects(),
            activeDetailsFlow,
            preferencesRepository.preferences,
            entitlementRepository.tier,
        ) { projects, details, prefs, tier ->
            PersistentState(projects, details.first, details.second, details.third, prefs, tier)
        }

    val uiState: StateFlow<CounterUiState> =
        combine(
            persistentFlow,
            undoStack,
            milestoneBanner,
            dismissedBannerKey,
            toastMessage,
        ) { base, stack, banner, dismissedKey, toast ->
            val project = base.activeProject
            val isDismissed =
                dismissedKey != null &&
                    project != null &&
                    dismissedKey == (project.id to project.currentRow)
            val resolvedBanner =
                if (base.tier != AppTier.PRO || isDismissed) {
                    null
                } else {
                    banner ?: base.milestones.firstOrNull {
                        it.triggerRow == project?.currentRow && !it.isCompleted
                    }
                }
            CounterUiState(
                projects = base.projects,
                activeProject = project,
                linkedCounters = base.linkedCounters,
                milestones = base.milestones,
                preferences = base.preferences,
                tier = base.tier,
                canUndo = stack.isNotEmpty(),
                activeMilestoneBanner = resolvedBanner,
                toastMessage = toast,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = CounterUiState(),
        )

    init {
        viewModelScope.launch {
            stitchRepository.ensureStarterDataSeeded()
        }
    }

    fun selectProject(projectId: Long) {
        viewModelScope.launch {
            undoStack.value = emptyList()
            milestoneBanner.value = null
            dismissedBannerKey.value = null
            preferencesRepository.setActiveProjectId(projectId)
            refreshWidget()
        }
    }

    fun createProject(draft: NewProjectDraft) {
        if (draft.title.isBlank()) return
        viewModelScope.launch {
            undoStack.value = emptyList()
            dismissedBannerKey.value = null
            stitchRepository.createProject(
                CounterProject(
                    title = draft.title.trim(),
                    craftType = draft.craftType,
                    targetRows = draft.targetRows.coerceAtLeast(1),
                    currentStitches = draft.stitches.coerceAtLeast(1),
                    needleOrHookLabel = draft.needleLabel.ifBlank { "4.5 mm / US 7" },
                    yarnLabel = draft.yarnLabel.ifBlank { "Merino DK" },
                ),
            )
            val trimmed = draft.title.trim()
            toastMessage.value =
                AppLocaleManager.resolveString(appContext, R.string.toast_project_created, trimmed)
                    ?: "Created \"$trimmed\""
            refreshWidget()
        }
    }

    fun stepPrimaryRow(delta: Int) {
        val state = uiState.value
        val project = state.activeProject ?: return
        viewModelScope.launch {
            val snapshot = RowChangeSnapshot(project.currentRow, state.linkedCounters)
            val result = stitchRepository.stepProjectPrimaryRow(project.id, delta) ?: return@launch
            if (result.project.currentRow != project.currentRow) {
                undoStack.update { (it + snapshot).takeLast(MAX_UNDO_STEPS) }
                dismissedBannerKey.value = null
            }
            if (state.tier == AppTier.PRO && result.triggeredMilestones.isNotEmpty()) {
                milestoneBanner.value = result.triggeredMilestones.last()
            } else if (delta < 0) {
                milestoneBanner.value = null
            }
            if (result.wrappedCounterNames.isNotEmpty()) {
                val joined = result.wrappedCounterNames.joinToString()
                toastMessage.value =
                    AppLocaleManager.resolveString(appContext, R.string.toast_repeat_completed, joined)
                        ?: "Repeat completed: $joined"
            }
            refreshWidget()
        }
    }

    fun undoLastRowStep() {
        val project = uiState.value.activeProject ?: return
        val last = undoStack.value.lastOrNull() ?: return
        viewModelScope.launch {
            undoStack.update { it.dropLast(1) }
            milestoneBanner.value = null
            dismissedBannerKey.value = null
            stitchRepository.restoreRowSnapshot(project.id, last.previousRow, last.previousCounters)
            refreshWidget()
        }
    }

    fun addLinkedCounter(name: String, repeatLength: Int, isLinked: Boolean) {
        val project = uiState.value.activeProject ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            craftExtrasRepository.saveLinkedCounter(
                LinkedCounter(
                    projectId = project.id,
                    name = name.trim(),
                    repeatLength = repeatLength.coerceIn(1, 500),
                    isLinkedToPrimary = isLinked,
                    resetOnRepeat = true,
                ),
            )
            refreshWidget()
        }
    }

    fun mutateLinkedCounter(counter: LinkedCounter, action: LinkedCounterAction) {
        viewModelScope.launch {
            when (action) {
                LinkedCounterAction.INCREMENT -> craftExtrasRepository.mutateLinkedCounter(counter, delta = 1)
                LinkedCounterAction.DECREMENT -> craftExtrasRepository.mutateLinkedCounter(counter, delta = -1)
                LinkedCounterAction.RESET -> craftExtrasRepository.mutateLinkedCounter(counter, reset = true)
                LinkedCounterAction.TOGGLE_LINK -> craftExtrasRepository.mutateLinkedCounter(counter, toggleLink = true)
                LinkedCounterAction.DELETE -> craftExtrasRepository.mutateLinkedCounter(counter, delete = true)
            }
            refreshWidget()
        }
    }

    fun addMilestone(triggerRow: Int, title: String, instruction: String) {
        val state = uiState.value
        val project = state.activeProject ?: return
        if (state.tier != AppTier.PRO || title.isBlank()) return
        val safeRow = triggerRow.coerceAtLeast(1)
        viewModelScope.launch {
            craftExtrasRepository.mutateMilestone(
                note =
                RowMilestoneNote(
                    projectId = project.id,
                    triggerRow = safeRow,
                    title = title.trim(),
                    instruction =
                    instruction.trim().ifBlank {
                        AppLocaleManager.resolveString(appContext, R.string.milestone_default_instruction, safeRow)
                            ?: "Check pattern chart on row $safeRow."
                    },
                ),
                insert = true,
            )
            toastMessage.value =
                AppLocaleManager.resolveString(appContext, R.string.toast_milestone_saved, safeRow)
                    ?: "Milestone saved for Row $safeRow"
        }
    }

    fun updateMilestone(note: RowMilestoneNote, delete: Boolean = false) {
        viewModelScope.launch {
            craftExtrasRepository.mutateMilestone(
                note = note,
                toggleComplete = !delete,
                delete = delete,
            )
        }
    }

    fun handleUiFlag(flag: CounterUiFlag) {
        viewModelScope.launch {
            when (flag) {
                CounterUiFlag.TOGGLE_KEEP_AWAKE ->
                    preferencesRepository.setKeepScreenAwake(!uiState.value.preferences.keepScreenAwake)
                CounterUiFlag.DISMISS_TIP -> preferencesRepository.dismissOnboardingTip()
                CounterUiFlag.DISMISS_BANNER -> {
                    milestoneBanner.value = null
                    toastMessage.value = null
                    uiState.value.activeProject?.let { project ->
                        dismissedBannerKey.value = project.id to project.currentRow
                    }
                }
                CounterUiFlag.DELETE_ACTIVE_PROJECT -> {
                    val project = uiState.value.activeProject ?: return@launch
                    undoStack.value = emptyList()
                    milestoneBanner.value = null
                    dismissedBannerKey.value = null
                    stitchRepository.deleteProject(project.id)
                    toastMessage.value =
                        AppLocaleManager.resolveString(appContext, R.string.toast_project_deleted, project.title)
                            ?: "Deleted \"${project.title}\""
                    refreshWidget()
                }
            }
        }
    }

    private suspend fun refreshWidget() {
        appContext?.let { StitchTallyWidgetUpdater.refreshAll(it) }
    }

    private data class PersistentState(
        val projects: List<CounterProject>,
        val activeProject: CounterProject?,
        val linkedCounters: List<LinkedCounter>,
        val milestones: List<RowMilestoneNote>,
        val preferences: StitchPreferences,
        val tier: AppTier,
    )

    companion object {
        private const val MAX_UNDO_STEPS = 25

        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val container = AppContainer.from(context)
                return CounterViewModel(
                    stitchRepository = container.stitchRepository,
                    craftExtrasRepository = container.craftExtrasRepository,
                    preferencesRepository = container.preferencesRepository,
                    entitlementRepository = container.entitlementRepository,
                    appContext = context.applicationContext,
                ) as T
            }
        }
    }
}

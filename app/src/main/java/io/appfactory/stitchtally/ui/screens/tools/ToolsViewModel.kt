package io.appfactory.stitchtally.ui.screens.tools

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.stitchtally.AppContainer
import io.appfactory.stitchtally.data.preferences.StitchPreferencesRepository
import io.appfactory.stitchtally.domain.ai.AiAdvisorResponse
import io.appfactory.stitchtally.domain.ai.PatternAdviceRequest
import io.appfactory.stitchtally.domain.ai.YarnSubAdviceRequest
import io.appfactory.stitchtally.domain.engine.GaugeAndNeedleCalculator
import io.appfactory.stitchtally.domain.engine.GaugeCalculationInput
import io.appfactory.stitchtally.domain.engine.GaugeCalculationResult
import io.appfactory.stitchtally.domain.engine.ShapingMode
import io.appfactory.stitchtally.domain.engine.StitchSpacingCalculator
import io.appfactory.stitchtally.domain.engine.StitchSpacingResult
import io.appfactory.stitchtally.domain.engine.YarnSubInput
import io.appfactory.stitchtally.domain.engine.YarnSubResult
import io.appfactory.stitchtally.domain.engine.YarnSubstitutionCalculator
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import io.appfactory.stitchtally.platform.AiAdvisorRepository
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.EntitlementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ToolsUiState(
    val tier: AppTier = AppTier.FREE,
    val unit: MeasurementUnit = MeasurementUnit.METRIC_CM,
    val aiEngineSummary: String = "",
    val spacingCraft: CraftType = CraftType.KNITTING,
    val spacingMode: ShapingMode = ShapingMode.DECREASE,
    val spacingStitches: String = "48",
    val spacingChange: String = "6",
    val spacingResult: StitchSpacingResult =
        StitchSpacingCalculator.calculate(48, 6, ShapingMode.DECREASE, CraftType.KNITTING),
    val gaugeSwatchSts: String = "22",
    val gaugeSwatchRows: String = "30",
    val gaugeSwatchW: String = "10",
    val gaugeSwatchH: String = "10",
    val gaugeTargetW: String = "52",
    val gaugeTargetL: String = "60",
    val gaugePatternSts: String = "22",
    val gaugeResult: GaugeCalculationResult =
        GaugeAndNeedleCalculator.calculateGauge(
            GaugeCalculationInput(22.0, 30.0, 10.0, 10.0, 52.0, 60.0, 22.0),
        ),
    val sizeChartCraft: CraftType = CraftType.KNITTING,
    val sizeChartQuery: String = "",
    val subPatternWeight: YarnWeightCategory = YarnWeightCategory.DK,
    val subPatternMeters: String = "220",
    val subPatternSkeins: String = "5",
    val subAltWeight: YarnWeightCategory = YarnWeightCategory.WORSTED,
    val subAltMeters: String = "180",
    val subFiberNote: String = "Merino wool",
    val subResult: YarnSubResult =
        YarnSubstitutionCalculator.estimate(
            YarnSubInput(
                patternWeight = YarnWeightCategory.DK,
                patternMetersPerSkein = 220,
                patternSkeinsRequired = 5.0,
                subWeight = YarnWeightCategory.WORSTED,
                subMetersPerSkein = 180,
            ),
        ),
    val aiQuestion: String = "",
    val aiLoading: Boolean = false,
    val aiResponse: AiAdvisorResponse? = null,
)

class ToolsViewModel(
    private val preferencesRepository: StitchPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val aiAdvisorRepository: AiAdvisorRepository,
) : ViewModel() {
    private val formState = MutableStateFlow(ToolsUiState(aiEngineSummary = aiAdvisorRepository.engineSummary))

    val uiState: StateFlow<ToolsUiState> =
        combine(
            formState,
            entitlementRepository.tier,
            preferencesRepository.preferences,
        ) { form, tier, prefs ->
            val gauge =
                GaugeAndNeedleCalculator.calculateGauge(
                    GaugeCalculationInput(
                        swatchStitches = form.gaugeSwatchSts.toDoubleOrNull() ?: 0.0,
                        swatchRows = form.gaugeSwatchRows.toDoubleOrNull() ?: 0.0,
                        swatchWidth = form.gaugeSwatchW.toDoubleOrNull() ?: 0.0,
                        swatchHeight = form.gaugeSwatchH.toDoubleOrNull() ?: 0.0,
                        targetWidth = form.gaugeTargetW.toDoubleOrNull() ?: 0.0,
                        targetLength = form.gaugeTargetL.toDoubleOrNull() ?: 0.0,
                        patternStitchesPer10Cm = form.gaugePatternSts.toDoubleOrNull(),
                        unit = prefs.preferredUnit,
                    ),
                )
            form.copy(
                tier = tier,
                unit = prefs.preferredUnit,
                gaugeResult = gauge,
                aiEngineSummary = aiAdvisorRepository.engineSummary,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = formState.value,
        )

    fun updateSpacing(
        craftType: CraftType = formState.value.spacingCraft,
        mode: ShapingMode = formState.value.spacingMode,
        stitches: String = formState.value.spacingStitches,
        change: String = formState.value.spacingChange,
    ) {
        val result =
            StitchSpacingCalculator.calculate(
                currentStitches = stitches.toIntOrNull() ?: 0,
                changeCount = change.toIntOrNull() ?: 0,
                mode = mode,
                craftType = craftType,
            )
        formState.update {
            it.copy(
                spacingCraft = craftType,
                spacingMode = mode,
                spacingStitches = stitches,
                spacingChange = change,
                spacingResult = result,
            )
        }
    }

    fun updateForm(transform: (ToolsUiState) -> ToolsUiState) {
        formState.update { current ->
            val next = transform(current)
            val gauge =
                GaugeAndNeedleCalculator.calculateGauge(
                    GaugeCalculationInput(
                        swatchStitches = next.gaugeSwatchSts.toDoubleOrNull() ?: 0.0,
                        swatchRows = next.gaugeSwatchRows.toDoubleOrNull() ?: 0.0,
                        swatchWidth = next.gaugeSwatchW.toDoubleOrNull() ?: 0.0,
                        swatchHeight = next.gaugeSwatchH.toDoubleOrNull() ?: 0.0,
                        targetWidth = next.gaugeTargetW.toDoubleOrNull() ?: 0.0,
                        targetLength = next.gaugeTargetL.toDoubleOrNull() ?: 0.0,
                        patternStitchesPer10Cm = next.gaugePatternSts.toDoubleOrNull(),
                        unit = uiState.value.unit,
                    ),
                )
            val sub =
                YarnSubstitutionCalculator.estimate(
                    YarnSubInput(
                        patternWeight = next.subPatternWeight,
                        patternMetersPerSkein = next.subPatternMeters.toIntOrNull() ?: 0,
                        patternSkeinsRequired = next.subPatternSkeins.toDoubleOrNull() ?: 0.0,
                        subWeight = next.subAltWeight,
                        subMetersPerSkein = next.subAltMeters.toIntOrNull() ?: 0,
                    ),
                )
            next.copy(gaugeResult = gauge, subResult = sub)
        }
    }

    fun requestAiShapingAdvice() {
        val current = formState.value
        viewModelScope.launch {
            formState.update { it.copy(aiLoading = true) }
            val response =
                aiAdvisorRepository.advisePatternShaping(
                    PatternAdviceRequest(
                        craftType = current.spacingCraft,
                        currentStitches = current.spacingStitches.toIntOrNull() ?: 48,
                        changeCount = current.spacingChange.toIntOrNull() ?: 6,
                        shapingMode = current.spacingMode,
                        patternQuestion = current.aiQuestion,
                    ),
                )
            formState.update { it.copy(aiLoading = false, aiResponse = response) }
        }
    }

    fun requestAiYarnSubAdvice() {
        val current = formState.value
        viewModelScope.launch {
            formState.update { it.copy(aiLoading = true) }
            val response =
                aiAdvisorRepository.adviseYarnSubstitution(
                    YarnSubAdviceRequest(
                        patternWeight = current.subPatternWeight,
                        patternMetersPerSkein = current.subPatternMeters.toIntOrNull() ?: 220,
                        patternSkeinsRequired = current.subPatternSkeins.toDoubleOrNull() ?: 5.0,
                        subWeight = current.subAltWeight,
                        subMetersPerSkein = current.subAltMeters.toIntOrNull() ?: 180,
                        fiberNote = current.subFiberNote,
                    ),
                )
            formState.update { it.copy(aiLoading = false, aiResponse = response) }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val container = AppContainer.from(context)
                return ToolsViewModel(
                    preferencesRepository = container.preferencesRepository,
                    entitlementRepository = container.entitlementRepository,
                    aiAdvisorRepository = container.aiAdvisorRepository,
                ) as T
            }
        }
    }
}

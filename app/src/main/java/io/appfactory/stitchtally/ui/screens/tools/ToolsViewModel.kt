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
            form.copy(
                tier = tier,
                unit = prefs.preferredUnit,
                aiEngineSummary = aiAdvisorRepository.engineSummary,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = formState.value,
        )

    fun updateSpacingInputs(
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

    fun updateGaugeInputs(
        swatchSts: String = formState.value.gaugeSwatchSts,
        swatchRows: String = formState.value.gaugeSwatchRows,
        swatchW: String = formState.value.gaugeSwatchW,
        swatchH: String = formState.value.gaugeSwatchH,
        targetW: String = formState.value.gaugeTargetW,
        targetL: String = formState.value.gaugeTargetL,
        patternSts: String = formState.value.gaugePatternSts,
    ) {
        val result =
            GaugeAndNeedleCalculator.calculateGauge(
                GaugeCalculationInput(
                    swatchStitches = swatchSts.toDoubleOrNull() ?: 0.0,
                    swatchRows = swatchRows.toDoubleOrNull() ?: 0.0,
                    swatchWidth = swatchW.toDoubleOrNull() ?: 0.0,
                    swatchHeight = swatchH.toDoubleOrNull() ?: 0.0,
                    targetWidth = targetW.toDoubleOrNull() ?: 0.0,
                    targetLength = targetL.toDoubleOrNull() ?: 0.0,
                    patternStitchesPer10Cm = patternSts.toDoubleOrNull(),
                    unit = uiState.value.unit,
                ),
            )
        formState.update {
            it.copy(
                gaugeSwatchSts = swatchSts,
                gaugeSwatchRows = swatchRows,
                gaugeSwatchW = swatchW,
                gaugeSwatchH = swatchH,
                gaugeTargetW = targetW,
                gaugeTargetL = targetL,
                gaugePatternSts = patternSts,
                gaugeResult = result,
            )
        }
    }

    fun updateSizeChartFilter(
        craftType: CraftType = formState.value.sizeChartCraft,
        query: String = formState.value.sizeChartQuery,
    ) {
        formState.update { it.copy(sizeChartCraft = craftType, sizeChartQuery = query) }
    }

    fun updateYarnSubInputs(
        patternWeight: YarnWeightCategory = formState.value.subPatternWeight,
        patternMeters: String = formState.value.subPatternMeters,
        patternSkeins: String = formState.value.subPatternSkeins,
        subWeight: YarnWeightCategory = formState.value.subAltWeight,
        subMeters: String = formState.value.subAltMeters,
        fiberNote: String = formState.value.subFiberNote,
        aiQuestion: String = formState.value.aiQuestion,
    ) {
        val result =
            YarnSubstitutionCalculator.estimate(
                YarnSubInput(
                    patternWeight = patternWeight,
                    patternMetersPerSkein = patternMeters.toIntOrNull() ?: 0,
                    patternSkeinsRequired = patternSkeins.toDoubleOrNull() ?: 0.0,
                    subWeight = subWeight,
                    subMetersPerSkein = subMeters.toIntOrNull() ?: 0,
                ),
            )
        formState.update {
            it.copy(
                subPatternWeight = patternWeight,
                subPatternMeters = patternMeters,
                subPatternSkeins = patternSkeins,
                subAltWeight = subWeight,
                subAltMeters = subMeters,
                subFiberNote = fiberNote,
                aiQuestion = aiQuestion,
                subResult = result,
            )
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
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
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

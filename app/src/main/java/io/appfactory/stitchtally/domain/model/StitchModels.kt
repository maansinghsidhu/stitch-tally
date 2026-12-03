package io.appfactory.stitchtally.domain.model

import androidx.annotation.StringRes
import io.appfactory.stitchtally.R
import kotlinx.serialization.Serializable

@Serializable
enum class CraftType(val label: String) {
    KNITTING("Knitting"),
    CROCHET("Crochet"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                KNITTING -> R.string.craft_knitting
                CROCHET -> R.string.craft_crochet
            }
}

@Serializable
enum class YarnWeightCategory(
    val code: Int,
    val label: String,
    val typicalMetersPer100g: Int,
    val typicalStitchesPer10Cm: Int,
    val recommendedNeedleMm: String,
) {
    LACE(0, "Lace (0)", 700, 34, "1.5–2.25 mm"),
    FINGERING(1, "Fingering / Sock (1)", 400, 28, "2.25–3.25 mm"),
    SPORT(2, "Sport / Baby (2)", 300, 24, "3.25–3.75 mm"),
    DK(3, "DK / Light Worsted (3)", 230, 22, "3.75–4.5 mm"),
    WORSTED(4, "Worsted / Medium (4)", 180, 18, "4.5–5.5 mm"),
    ARAN(4, "Aran / Heavy Worsted (4)", 160, 16, "5.0–5.5 mm"),
    BULKY(5, "Bulky / Chunky (5)", 120, 14, "5.5–8.0 mm"),
    SUPER_BULKY(6, "Super Bulky (6)", 80, 9, "8.0–12.0 mm"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                LACE -> R.string.yarn_weight_lace
                FINGERING -> R.string.yarn_weight_fingering
                SPORT -> R.string.yarn_weight_sport
                DK -> R.string.yarn_weight_dk
                WORSTED -> R.string.yarn_weight_worsted
                ARAN -> R.string.yarn_weight_aran
                BULKY -> R.string.yarn_weight_bulky
                SUPER_BULKY -> R.string.yarn_weight_super_bulky
            }

    @get:StringRes
    val shortLabelRes: Int
        get() =
            when (this) {
                LACE -> R.string.yarn_weight_short_lace
                FINGERING -> R.string.yarn_weight_short_fingering
                SPORT -> R.string.yarn_weight_short_sport
                DK -> R.string.yarn_weight_short_dk
                WORSTED -> R.string.yarn_weight_short_worsted
                ARAN -> R.string.yarn_weight_short_aran
                BULKY -> R.string.yarn_weight_short_bulky
                SUPER_BULKY -> R.string.yarn_weight_short_super_bulky
            }
}

@Serializable
enum class MeasurementUnit(val label: String, val shortLabel: String) {
    METRIC_CM("Metric (cm / m)", "cm"),
    IMPERIAL_IN("Imperial (in / yd)", "in"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                METRIC_CM -> R.string.unit_metric
                IMPERIAL_IN -> R.string.unit_imperial
            }

    @get:StringRes
    val shortLabelRes: Int
        get() =
            when (this) {
                METRIC_CM -> R.string.unit_short_cm
                IMPERIAL_IN -> R.string.unit_short_in
            }
}

@Serializable
enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SYSTEM -> R.string.theme_system
                LIGHT -> R.string.theme_light
                DARK -> R.string.theme_dark
            }
}

@Serializable
data class CounterProject(
    val id: Long = 0L,
    val title: String,
    val craftType: CraftType = CraftType.KNITTING,
    val currentRow: Int = 0,
    val targetRows: Int = 60,
    val currentStitches: Int = 84,
    val needleOrHookLabel: String = "4.5 mm / US 7",
    val yarnLabel: String = "Merino DK",
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class LinkedCounter(
    val id: Long = 0L,
    val projectId: Long,
    val name: String,
    val currentValue: Int = 0,
    val repeatLength: Int = 8,
    val completedRepeats: Int = 0,
    val isLinkedToPrimary: Boolean = true,
    val stepPerRow: Int = 1,
    val resetOnRepeat: Boolean = true,
)

@Serializable
data class RowMilestoneNote(
    val id: Long = 0L,
    val projectId: Long,
    val triggerRow: Int,
    val title: String,
    val instruction: String,
    val isCompleted: Boolean = false,
)

@Serializable
data class YarnSkein(
    val id: Long = 0L,
    val brandName: String,
    val colorway: String,
    val dyeLot: String = "",
    val weightCategory: YarnWeightCategory = YarnWeightCategory.DK,
    val fiberContent: String = "100% Merino Wool",
    val totalSkeins: Double = 3.0,
    val remainingSkeins: Double = 3.0,
    val metersPerSkein: Int = 220,
    val gramsPerSkein: Int = 100,
    val allocatedProjectId: Long? = null,
    val notes: String = "",
) {
    val remainingMeters: Int
        get() = (remainingSkeins.coerceAtLeast(0.0) * metersPerSkein).toInt()

    val remainingYards: Int
        get() = (remainingMeters * METERS_TO_YARDS).toInt()

    companion object {
        const val METERS_TO_YARDS: Double = 1.09361
    }
}

data class RowChangeSnapshot(val previousRow: Int, val previousCounters: List<LinkedCounter>)

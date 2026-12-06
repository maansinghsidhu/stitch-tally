package io.appfactory.stitchtally

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.stitchtally.domain.ai.OfflinePatternAiHeuristic
import io.appfactory.stitchtally.domain.ai.PatternAdviceRequest
import io.appfactory.stitchtally.domain.ai.YarnSubAdviceRequest
import io.appfactory.stitchtally.domain.engine.GaugeAdviceType
import io.appfactory.stitchtally.domain.engine.ShapingMode
import io.appfactory.stitchtally.domain.engine.WeightHintKey
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import io.appfactory.stitchtally.platform.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

        assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
        val enSettings = enContext.getString(R.string.nav_settings)
        val arSettings = arContext.getString(R.string.nav_settings)
        assertTrue(arSettings.isNotBlank())
        assertNotEquals(enSettings, arSettings)
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val enSettings = AppLocaleManager.createLocalizedContext(appContext, "en").getString(R.string.nav_settings)
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val appName = localized.getString(R.string.app_name)
            val settingsTitle = localized.getString(R.string.nav_settings)
            val langTitle = localized.getString(R.string.settings_language_title)
            val buySkeins = localized.getString(R.string.tools_buy_skeins_summary, 4, 880)
            val errDec = localized.getString(R.string.spacing_err_excess_dec, 12, 20, 10)
            val drapeExact = localized.getString(R.string.yarn_sub_drape_exact, 98)
            val shapingAdvice =
                OfflinePatternAiHeuristic.advisePatternShaping(
                    PatternAdviceRequest(
                        craftType = CraftType.KNITTING,
                        currentStitches = 48,
                        changeCount = 6,
                        shapingMode = ShapingMode.DECREASE,
                        patternQuestion = "raglan",
                    ),
                    context = localized,
                )
            val yarnAdvice =
                OfflinePatternAiHeuristic.adviseYarnSubstitution(
                    YarnSubAdviceRequest(
                        patternWeight = YarnWeightCategory.DK,
                        patternMetersPerSkein = 220,
                        patternSkeinsRequired = 5.0,
                        subWeight = YarnWeightCategory.WORSTED,
                        subMetersPerSkein = 180,
                    ),
                    context = localized,
                )
            assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
            assertFalse("Blank nav_settings for ${locale.languageTag}", settingsTitle.isBlank())
            assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
            assertFalse("Blank tools_buy_skeins_summary for ${locale.languageTag}", buySkeins.isBlank())
            assertFalse("Blank spacing_err_excess_dec for ${locale.languageTag}", errDec.isBlank())
            assertFalse("Blank yarn_sub_drape_exact for ${locale.languageTag}", drapeExact.isBlank())
            assertFalse("Blank shaping headline for ${locale.languageTag}", shapingAdvice.headline.isBlank())
            assertFalse("Blank yarn sub plain for ${locale.languageTag}", yarnAdvice.plainInstructions.isBlank())
            assertNotEquals("Untranslated nav_settings for ${locale.languageTag}", enSettings, settingsTitle)
            GaugeAdviceType.entries.forEach { advice ->
                assertFalse(localized.getString(advice.resId).isBlank())
            }
            WeightHintKey.entries.forEach { hint ->
                assertFalse(localized.getString(hint.resId).isBlank())
            }
        }
    }
}

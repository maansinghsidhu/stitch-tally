package io.appfactory.stitchtally.platform

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.domain.ai.AiAdvisorResponse
import io.appfactory.stitchtally.domain.ai.OfflinePatternAiHeuristic
import io.appfactory.stitchtally.domain.ai.PatternAdviceRequest
import io.appfactory.stitchtally.domain.ai.YarnSubAdviceRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Play-flavor implementation of [AiAdvisorRepository] powered by Firebase AI Logic (Gemini).
 * Automatically falls back to the deterministic local [OfflinePatternAiHeuristic] when
 * `src/play/google-services.json` is not yet provisioned or the device is offline.
 */
class PlatformAiAdvisorRepository(private val context: Context) : AiAdvisorRepository {
    private val isFirebaseReady: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    override val engineSummary: String
        get() {
            val localized = AppLocaleManager.wrapContext(context)
            return if (isFirebaseReady) {
                localized.getString(R.string.ai_engine_play_gemini)
            } else {
                localized.getString(R.string.ai_engine_play_fallback)
            }
        }

    override suspend fun advisePatternShaping(request: PatternAdviceRequest): AiAdvisorResponse {
        val localBaseline =
            OfflinePatternAiHeuristic.advisePatternShaping(
                request = request,
                sourceLabel = engineSummary,
                context = context,
            )
        if (!isFirebaseReady) return localBaseline

        val prompt =
            "You are a concise knitting and crochet pattern editor. " +
                "Translate this ${request.craftType.label} shaping row into plain, encouraging step-by-step " +
                "instructions in under 80 words. Current stitches: ${request.currentStitches}, " +
                "action: ${request.shapingMode.label} by ${request.changeCount}. " +
                "Baseline formula: ${localBaseline.plainInstructions}. " +
                "Extra question: ${request.patternQuestion.ifBlank { "None" }}."

        return generateWithGeminiOrFallback(prompt, localBaseline)
    }

    override suspend fun adviseYarnSubstitution(request: YarnSubAdviceRequest): AiAdvisorResponse {
        val localBaseline =
            OfflinePatternAiHeuristic.adviseYarnSubstitution(
                request = request,
                sourceLabel = engineSummary,
                context = context,
            )
        if (!isFirebaseReady) return localBaseline

        val prompt =
            "You are a concise yarn substitution expert. In under 80 words, advise on substituting " +
                "${request.subWeight.label} (${request.subMetersPerSkein} m/skein) for " +
                "${request.patternWeight.label} (${request.patternSkeinsRequired} skeins x " +
                "${request.patternMetersPerSkein} m). Fiber notes: ${request.fiberNote.ifBlank { "Wool" }}. " +
                "Baseline math: ${localBaseline.plainInstructions}"

        return generateWithGeminiOrFallback(prompt, localBaseline)
    }

    private suspend fun generateWithGeminiOrFallback(prompt: String, fallback: AiAdvisorResponse): AiAdvisorResponse =
        withContext(Dispatchers.IO) {
            runCatching {
                val model =
                    Firebase
                        .ai(backend = GenerativeBackend.googleAI())
                        .generativeModel(GEMINI_MODEL)
                val response = model.generateContent(prompt)
                val text = response.text?.trim().orEmpty()
                if (text.isNotEmpty()) {
                    fallback.copy(
                        plainInstructions = text,
                        sourceLabel = "Firebase AI Logic (Gemini)",
                        isCloudGemini = true,
                    )
                } else {
                    fallback
                }
            }.getOrElse { error ->
                Log.w(TAG, "Gemini request fell back to local heuristic", error)
                fallback
            }
        }

    private companion object {
        const val TAG = "PlatformAiAdvisor"
        const val GEMINI_MODEL = "gemini-2.5-flash"
    }
}

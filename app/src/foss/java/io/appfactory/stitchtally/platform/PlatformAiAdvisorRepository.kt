package io.appfactory.stitchtally.platform

import android.content.Context
import io.appfactory.stitchtally.domain.ai.AiAdvisorResponse
import io.appfactory.stitchtally.domain.ai.OfflinePatternAiHeuristic
import io.appfactory.stitchtally.domain.ai.PatternAdviceRequest
import io.appfactory.stitchtally.domain.ai.YarnSubAdviceRequest

/**
 * 100% offline FOSS implementation of [AiAdvisorRepository].
 * Uses deterministic fiber-arts math & rules with zero Firebase, GMS, or network calls.
 */
@Suppress("UnusedPrivateProperty")
class PlatformAiAdvisorRepository(
    private val context: Context,
) : AiAdvisorRepository {
    override val engineSummary: String = "Offline Smart Heuristic Engine (FOSS)"

    override suspend fun advisePatternShaping(request: PatternAdviceRequest): AiAdvisorResponse =
        OfflinePatternAiHeuristic.advisePatternShaping(
            request = request,
            sourceLabel = engineSummary,
        )

    override suspend fun adviseYarnSubstitution(request: YarnSubAdviceRequest): AiAdvisorResponse =
        OfflinePatternAiHeuristic.adviseYarnSubstitution(
            request = request,
            sourceLabel = engineSummary,
        )
}

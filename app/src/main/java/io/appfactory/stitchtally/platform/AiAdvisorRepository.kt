package io.appfactory.stitchtally.platform

import io.appfactory.stitchtally.domain.ai.AiAdvisorResponse
import io.appfactory.stitchtally.domain.ai.PatternAdviceRequest
import io.appfactory.stitchtally.domain.ai.YarnSubAdviceRequest

/**
 * Dual-flavor AI Advisor interface for Pro tier:
 * - `src/play/`: Firebase AI Logic (Gemini) with deterministic local fallback when unprovisioned.
 * - `src/foss/`: 100% offline rule-based Smart Heuristic Engine (zero GMS / Firebase imports).
 */
interface AiAdvisorRepository {
    val engineSummary: String

    suspend fun advisePatternShaping(request: PatternAdviceRequest): AiAdvisorResponse

    suspend fun adviseYarnSubstitution(request: YarnSubAdviceRequest): AiAdvisorResponse
}

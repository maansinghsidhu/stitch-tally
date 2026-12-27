package io.appfactory.stitchtally.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository {
        @Suppress("UNUSED_EXPRESSION")
        context
        return PlatformAccountAuthRepository()
    }

    fun createCloudSyncRepository(context: Context): CloudSyncRepository {
        @Suppress("UNUSED_EXPRESSION")
        context
        return PlatformCloudSyncRepository()
    }

    fun createAiAdvisorRepository(context: Context): AiAdvisorRepository = PlatformAiAdvisorRepository(context)

    fun createEntitlementRepository(context: Context): EntitlementRepository =
        LocalPreviewEntitlementRepository(context)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}

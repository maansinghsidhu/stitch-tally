package io.appfactory.stitchtally.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository = PlatformAccountAuthRepository(context)

    fun createCloudSyncRepository(context: Context): CloudSyncRepository = PlatformCloudSyncRepository(context)

    fun createAiAdvisorRepository(context: Context): AiAdvisorRepository = PlatformAiAdvisorRepository(context)

    fun createEntitlementRepository(context: Context): EntitlementRepository =
        PlatformEntitlementRepository(context)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}

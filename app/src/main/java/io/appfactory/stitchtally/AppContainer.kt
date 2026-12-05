package io.appfactory.stitchtally

import android.content.Context
import io.appfactory.stitchtally.data.local.StitchTallyDatabase
import io.appfactory.stitchtally.data.preferences.StitchPreferencesRepository
import io.appfactory.stitchtally.data.repository.CraftExtrasRepository
import io.appfactory.stitchtally.data.repository.StitchTallyRepository
import io.appfactory.stitchtally.platform.AccountAuthRepository
import io.appfactory.stitchtally.platform.AiAdvisorRepository
import io.appfactory.stitchtally.platform.CloudSyncRepository
import io.appfactory.stitchtally.platform.EntitlementRepository
import io.appfactory.stitchtally.platform.FlavorPlatformFactory
import io.appfactory.stitchtally.platform.InAppReviewHelper
import io.appfactory.stitchtally.platform.LocalPreviewEntitlementRepository

/**
 * Lightweight manual dependency container for fast builds and zero annotation bloat.
 */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val database: StitchTallyDatabase by lazy { StitchTallyDatabase.build(appContext) }
    val preferencesRepository: StitchPreferencesRepository by lazy { StitchPreferencesRepository(appContext) }
    val stitchRepository: StitchTallyRepository by lazy {
        StitchTallyRepository(
            projectDao = database.projectDao(),
            linkedCounterDao = database.linkedCounterDao(),
            milestoneDao = database.milestoneDao(),
            yarnStashDao = database.yarnStashDao(),
            preferencesRepository = preferencesRepository,
            database = database,
        )
    }
    val craftExtrasRepository: CraftExtrasRepository by lazy {
        CraftExtrasRepository(
            linkedCounterDao = database.linkedCounterDao(),
            milestoneDao = database.milestoneDao(),
            yarnStashDao = database.yarnStashDao(),
        )
    }
    val entitlementRepository: EntitlementRepository by lazy {
        LocalPreviewEntitlementRepository(appContext)
    }
    val accountAuthRepository: AccountAuthRepository by lazy {
        FlavorPlatformFactory.createAccountAuthRepository(appContext)
    }
    val cloudSyncRepository: CloudSyncRepository by lazy {
        FlavorPlatformFactory.createCloudSyncRepository(appContext)
    }
    val aiAdvisorRepository: AiAdvisorRepository by lazy {
        FlavorPlatformFactory.createAiAdvisorRepository(appContext)
    }
    val inAppReviewHelper: InAppReviewHelper by lazy {
        FlavorPlatformFactory.createInAppReviewHelper()
    }

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun from(context: Context): AppContainer = instance ?: synchronized(this) {
            instance ?: AppContainer(context).also { instance = it }
        }
    }
}

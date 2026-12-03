package io.appfactory.stitchtally.platform

import android.app.Activity

/**
 * Flavor-isolated in-app review helper.
 * Play flavor uses Google Play In-App Review API; FOSS flavor is a no-op.
 */
interface InAppReviewHelper {
    fun requestReviewIfEligible(activity: Activity)
}

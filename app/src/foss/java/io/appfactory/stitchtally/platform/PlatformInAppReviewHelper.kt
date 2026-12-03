package io.appfactory.stitchtally.platform

import android.app.Activity

/**
 * Zero-Play-Services no-op implementation for the FOSS flavor.
 */
class PlatformInAppReviewHelper : InAppReviewHelper {
    override fun requestReviewIfEligible(activity: Activity) {
        // No-op in FOSS flavor; users can rate or star via GitHub/F-Droid.
    }
}

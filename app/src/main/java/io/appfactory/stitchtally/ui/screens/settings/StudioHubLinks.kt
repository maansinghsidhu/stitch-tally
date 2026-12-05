package io.appfactory.stitchtally.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.platform.AppLocaleManager
import io.appfactory.stitchtally.ui.findActivity

internal object StudioHubLinks {
    const val PRIVACY_POLICY_URL =
        "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#stitch-tally"
    const val DELETE_ACCOUNT_URL =
        "https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#stitch-tally"

    fun openExternalUrl(context: Context, url: String, onErrorStatus: ((String) -> Unit)? = null): Boolean {
        val result =
            runCatching {
                val activity = context.findActivity()
                val intent =
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        if (activity == null) {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                (activity ?: context).startActivity(intent)
            }
        if (result.isFailure) {
            val localized = AppLocaleManager.wrapContext(context)
            val fallback = localized.getString(R.string.status_open_link_failed, url)
            onErrorStatus?.invoke(fallback)
        }
        return result.isSuccess
    }
}

package io.appfactory.stitchtally.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.platform.LaunchExtras

enum class StitchDestination(val route: String, val label: String, val icon: ImageVector, val testTag: String) {
    COUNTER(LaunchExtras.TAB_COUNTER, "Counter", Icons.Rounded.RadioButtonChecked, "nav_counter"),
    TOOLS(LaunchExtras.TAB_TOOLS, "Tools", Icons.Rounded.Calculate, "nav_tools"),
    STASH(LaunchExtras.TAB_STASH, "Stash", Icons.Rounded.Inventory2, "nav_stash"),
    SETTINGS(LaunchExtras.TAB_SETTINGS, "Settings", Icons.Rounded.Settings, "nav_settings"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                COUNTER -> R.string.nav_counter
                TOOLS -> R.string.nav_tools
                STASH -> R.string.nav_stash
                SETTINGS -> R.string.nav_settings
            }
}

enum class AtelierModalRoute {
    NONE,
    AUTH,
    SUBSCRIPTION,
}

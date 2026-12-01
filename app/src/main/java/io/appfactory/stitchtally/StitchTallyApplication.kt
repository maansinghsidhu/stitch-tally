package io.appfactory.stitchtally

import android.app.Application

class StitchTallyApplication : Application() {
    val container: AppContainer by lazy { AppContainer.from(this) }
}

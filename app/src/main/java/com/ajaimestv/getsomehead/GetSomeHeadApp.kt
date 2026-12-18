package com.ajaimestv.getsomehead

import android.app.Application
import com.ajaimestv.getsomehead.data.LibraryRepository
import com.ajaimestv.getsomehead.widget.WordWidget

class GetSomeHeadApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Cuando cambian los datos en la app (palabra nueva, librería...), se repinta el widget.
        LibraryRepository.get(this).onChanged = { WordWidget.refreshAll(this) }
    }
}

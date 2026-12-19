package com.ajaimestv.getsomehead.widget

import com.ajaimestv.getsomehead.ui.theme.ThemeStyles
import com.ajaimestv.getsomehead.data.WordRarity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.ui.unit.DpSize
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.ajaimestv.getsomehead.MainActivity
import com.ajaimestv.getsomehead.data.LibraryRepository
import com.ajaimestv.getsomehead.data.WordOfTheDay
import com.ajaimestv.getsomehead.data.WordFrequency
import com.ajaimestv.getsomehead.ui.components.CalendarCardData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Widget de pantalla de inicio: la misma hoja de calendario que en la app. */
class WordWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = LibraryRepository.get(context)
        repository.refresh()
        val state = repository.state.value
        val today = state.today
        // Hasta que se arranca la hoja en la app, el widget no chiva la palabra (decisión de Alberto).
        val data = if (state.todayHidden) {
            CalendarCardData.from(today, WordOfTheDay.todayInMadrid()).copy(word = "¿ ? ?", libraryName = "")
        } else {
            val rarity = today?.let { WordRarity.of(it, WordFrequency.load(context)) }
            CalendarCardData.from(today, WordOfTheDay.todayInMadrid()).copy(rarity = rarity)
        }
        scheduleMidnightUpdate(context)

        provideContent {
            val size: DpSize = LocalSize.current
            val bitmap = CardRenderer.render(context, data, size.width.value, size.height.value, ThemeStyles.of(state.selectedThemeId))
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = if (state.todayHidden) "Hoy: palabra por descubrir" else "Hoy: cabeza de ${data.word}",
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()),
            )
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        /** Vuelve a pintar todos los widgets (por ejemplo, cuando cambia la palabra en la app). */
        fun refreshAll(context: Context) {
            val app = context.applicationContext
            scope.launch { WordWidget().updateAll(app) }
        }

        /** Programa un aviso justo después de la medianoche de Madrid para cambiar la palabra. */
        fun scheduleMidnightUpdate(context: Context) {
            val alarms = context.getSystemService(AlarmManager::class.java) ?: return
            val at = System.currentTimeMillis() + WordOfTheDay.millisUntilNextMidnight() + 30_000
            alarms.setAndAllowWhileIdle(AlarmManager.RTC, at, midnightIntent(context))
        }

        fun cancelMidnightUpdate(context: Context) {
            context.getSystemService(AlarmManager::class.java)?.cancel(midnightIntent(context))
        }

        private fun midnightIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, MidnightReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class WordWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WordWidget()

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WordWidget.cancelMidnightUpdate(context)
    }
}

/** Recibe el aviso de medianoche y repinta los widgets con la palabra del nuevo día. */
class MidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                WordWidget().updateAll(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}

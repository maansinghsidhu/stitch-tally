package io.appfactory.stitchtally.platform

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.appfactory.stitchtally.AppContainer
import io.appfactory.stitchtally.MainActivity
import io.appfactory.stitchtally.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class StitchWidgetSnapshot(
    val projectTitle: String,
    val currentRow: Int,
    val targetRows: Int,
    val linkedSummary: String,
)

private object StitchWidgetPalette {
    val canvas = ColorProvider(day = Color(0xFFFBF7F2), night = Color(0xFF161522))
    val tile = ColorProvider(day = Color(0xFFEFE7DC), night = Color(0xFF26253A))
    val ink = ColorProvider(day = Color(0xFF231D1A), night = Color(0xFFF4EDE4))
    val mutedInk = ColorProvider(day = Color(0xFF5F534C), night = Color(0xFFB8B0C2))
    val primary = ColorProvider(day = Color(0xFFBE185D), night = Color(0xFFF472B6))
    val onPrimary = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF4A0523))
    val secondary = ColorProvider(day = Color(0xFF047857), night = Color(0xFF34D399))
}

class StitchTallyWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val localized = AppLocaleManager.wrapContext(context)
        val snapshot = loadSnapshot(localized)
        provideContent {
            StitchWidgetContent(context = localized, snapshot = snapshot)
        }
    }

    private suspend fun loadSnapshot(context: Context): StitchWidgetSnapshot = withContext(Dispatchers.IO) {
        runCatching {
            val container = AppContainer.from(context)
            val repo = container.stitchRepository
            repo.ensureStarterDataSeeded()
            val project = repo.getActiveProjectSync()
            if (project == null) {
                StitchWidgetSnapshot(
                    context.getString(R.string.app_name),
                    0,
                    0,
                    context.getString(R.string.widget_empty_summary),
                )
            } else {
                val counters = container.craftExtrasRepository.getLinkedCountersSync(project.id)
                val firstLinked = counters.firstOrNull { it.isLinkedToPrimary } ?: counters.firstOrNull()
                val summary =
                    if (firstLinked != null) {
                        "${firstLinked.name}: ${firstLinked.currentValue}/${firstLinked.repeatLength}"
                    } else {
                        "${context.getString(project.craftType.labelRes)} · ${project.needleOrHookLabel}"
                    }
                StitchWidgetSnapshot(
                    projectTitle = project.title,
                    currentRow = project.currentRow,
                    targetRows = project.targetRows,
                    linkedSummary = summary,
                )
            }
        }.getOrElse { error ->
            Log.w(TAG, "Unable to load widget snapshot", error)
            StitchWidgetSnapshot(
                context.getString(R.string.app_name),
                0,
                0,
                context.getString(R.string.widget_error_summary),
            )
        }
    }

    @Composable
    private fun StitchWidgetContent(context: Context, snapshot: StitchWidgetSnapshot) {
        val openIntent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(LaunchExtras.EXTRA_START_TAB, LaunchExtras.TAB_COUNTER)
            }
        Column(
            modifier =
            GlanceModifier
                .fillMaxSize()
                .background(StitchWidgetPalette.canvas)
                .cornerRadius(22.dp)
                .padding(12.dp),
        ) {
            WidgetHeaderRow(context = context, snapshot = snapshot, openIntent = openIntent)
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = snapshot.linkedSummary,
                style = TextStyle(color = StitchWidgetPalette.mutedInk, fontSize = 11.sp),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(10.dp))
            WidgetStepButtons(context = context)
        }
    }

    @Composable
    private fun WidgetHeaderRow(context: Context, snapshot: StitchWidgetSnapshot, openIntent: Intent) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = snapshot.projectTitle,
                style =
                TextStyle(
                    color = StitchWidgetPalette.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            val rowLabel =
                if (snapshot.targetRows > 0) {
                    context.getString(R.string.widget_row_target, snapshot.currentRow, snapshot.targetRows)
                } else {
                    context.getString(R.string.widget_row_single, snapshot.currentRow)
                }
            Text(
                text = rowLabel,
                style =
                TextStyle(
                    color = StitchWidgetPalette.secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun WidgetStepButtons(context: Context) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier =
                GlanceModifier
                    .defaultWeight()
                    .background(StitchWidgetPalette.tile)
                    .cornerRadius(14.dp)
                    .padding(vertical = 10.dp)
                    .clickable(actionRunCallback<DecrementRowAction>()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = context.getString(R.string.widget_btn_decrement),
                    style =
                    TextStyle(
                        color = StitchWidgetPalette.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Column(
                modifier =
                GlanceModifier
                    .defaultWeight()
                    .background(StitchWidgetPalette.primary)
                    .cornerRadius(14.dp)
                    .padding(vertical = 10.dp)
                    .clickable(actionRunCallback<IncrementRowAction>()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = context.getString(R.string.widget_btn_increment),
                    style =
                    TextStyle(
                        color = StitchWidgetPalette.onPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }

    private companion object {
        const val TAG = "StitchTallyWidget"
    }
}

class IncrementRowAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        withContext(Dispatchers.IO) {
            AppContainer.from(context).stitchRepository.stepActiveProjectPrimaryRow(1)
        }
        StitchTallyWidgetUpdater.refreshAll(context)
    }
}

class DecrementRowAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        withContext(Dispatchers.IO) {
            AppContainer.from(context).stitchRepository.stepActiveProjectPrimaryRow(-1)
        }
        StitchTallyWidgetUpdater.refreshAll(context)
    }
}

class StitchTallyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StitchTallyWidget()
}

object StitchTallyWidgetUpdater {
    private const val TAG = "StitchTallyWidgetUpdater"

    suspend fun refreshAll(context: Context) {
        runCatching {
            StitchTallyWidget().updateAll(context)
        }.onFailure { error ->
            Log.w(TAG, "Widget refresh skipped", error)
        }
    }
}

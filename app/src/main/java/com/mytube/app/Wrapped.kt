package com.mytube.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** A video played on this phone, logged when it opens (not when it finishes). */
data class Played(val id: String, val title: String, val channel: String, val seconds: Long, val day: Long)

data class WrappedSummary(val plays: Int, val minutes: Long, val days: Int, val top: List<Pair<String, Long>>)

/**
 * Private watching stats, kept on the phone (no account, no sync). RecentVideos feeds it as each
 * video opens; the Library tile shows the last 7 or 30 days.
 */
object Wrapped {
    private const val MAX = 1_500
    private var prefs: SharedPreferences? = null
    var plays by mutableStateOf(emptyList<Played>())
        private set

    fun init(context: Context) {
        val p = context.getSharedPreferences("wrapped", Context.MODE_PRIVATE).also { prefs = it }
        plays = runCatching {
            val a = JSONArray(p.getString("plays", "[]") ?: "[]")
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                Played(o.getString("i"), o.optString("t"), o.optString("c"), o.getLong("s"), o.getLong("d"))
            }
        }.getOrDefault(emptyList())
    }

    fun add(video: VideoItem) {
        if (GuestMode.active) return
        plays = (plays + Played(video.id, video.title, video.channel, video.durationSec, LocalDate.now().toEpochDay())).takeLast(MAX)
        val a = JSONArray()
        plays.forEach { a.put(JSONObject().put("i", it.id).put("t", it.title).put("c", it.channel).put("s", it.seconds).put("d", it.day)) }
        prefs?.edit()?.putString("plays", a.toString())?.apply()
    }

    fun summary(days: Int) = summarize(plays, days, LocalDate.now().toEpochDay())

    internal fun summarize(list: List<Played>, days: Int, today: Long): WrappedSummary {
        val inRange = list.filter { it.day >= today - days + 1 }
        val minutes = inRange.sumOf { it.seconds } / 60
        val top = inRange.filter { it.channel.isNotBlank() }
            .groupBy { it.channel }
            .map { (channel, plays) -> channel to plays.sumOf { it.seconds } }
            .sortedByDescending { it.second }
            .take(5)
        return WrappedSummary(inRange.size, minutes, inRange.map { it.day }.distinct().size, top)
    }
}

/** Library's tile: the year-in-review look, but just this phone's own numbers. */
@Composable
fun WrappedTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .height(78.dp)
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .background(c.tertiaryContainer)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(c.tertiary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.QueryStats, null, tint = c.onTertiary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.wrapped_title), color = c.onTertiaryContainer, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            Text(
                stringResource(R.string.wrapped_line), color = c.onTertiaryContainer.copy(alpha = 0.78f),
                fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = c.onTertiaryContainer.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrappedSheet(onDismiss: () -> Unit) {
    var days by remember { mutableIntStateOf(7) }
    val s = Wrapped.summary(days)
    val c = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text(stringResource(R.string.wrapped_title), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
            Text(stringResource(R.string.wrapped_line), color = c.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 3.dp, bottom = 14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 30).forEach { n ->
                    Text(
                        stringResource(if (n == 7) R.string.wrapped_week else R.string.wrapped_month),
                        color = if (days == n) c.onPrimary else c.onSurfaceVariant,
                        fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (days == n) c.primary else c.surfaceContainerHighest)
                            .pressable { days = n }
                            .padding(horizontal = 15.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Text(s.minutes.toString(), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 56.sp, color = c.primary, letterSpacing = (-2).sp)
            Text(stringResource(R.string.wrapped_minutes), color = c.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                Stat(s.plays.toString(), stringResource(R.string.ui_videos))
                Stat(s.days.toString(), stringResource(R.string.wrapped_days))
            }
            if (s.top.isEmpty()) {
                Text(stringResource(R.string.wrapped_empty), color = c.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 24.dp))
            } else {
                Spacer(Modifier.height(24.dp))
                Text(stringResource(R.string.wrapped_top), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(Modifier.height(10.dp))
                val max = s.top.first().second.coerceAtLeast(1L)
                s.top.forEach { (channel, seconds) ->
                    Column(Modifier.padding(bottom = 10.dp)) {
                        Text(channel, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(5.dp))
                        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.surfaceContainerHighest)) {
                            Box(Modifier.fillMaxWidth(seconds.toFloat() / max).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.primary))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column {
        Text(value, fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

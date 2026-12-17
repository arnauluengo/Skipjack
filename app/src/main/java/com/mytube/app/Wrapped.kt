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
import androidx.compose.material.icons.rounded.Star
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
import java.time.LocalDateTime

/** A video played on this phone, logged when it opens (not when it finishes). */
data class Played(
    val id: String, val title: String, val channel: String, val seconds: Long, val day: Long,
    /** Hour of day 0–23 when it opened; -1 on plays logged before the hour was kept. */
    val hour: Int = -1,
)

data class WrappedSummary(
    val plays: Int, val minutes: Long, val days: Int, val top: List<Pair<String, Long>>,
    /** Seconds watched in each hour of the day, 0–23. */
    val hours: List<Long> = List(24) { 0L },
    /** Longest run of consecutive active days in the window. */
    val streak: Int = 0,
)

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
                Played(o.getString("i"), o.optString("t"), o.optString("c"), o.getLong("s"), o.getLong("d"), o.optInt("h", -1))
            }
        }.getOrDefault(emptyList())
    }

    fun add(video: VideoItem) {
        if (GuestMode.active) return
        val now = LocalDateTime.now()
        plays = (plays + Played(video.id, video.title, video.channel, video.durationSec, now.toLocalDate().toEpochDay(), now.hour)).takeLast(MAX)
        val a = JSONArray()
        plays.forEach { a.put(JSONObject().put("i", it.id).put("t", it.title).put("c", it.channel).put("s", it.seconds).put("d", it.day).put("h", it.hour)) }
        prefs?.edit()?.putString("plays", a.toString())?.apply()
    }

    fun summary(days: Int) = summarize(plays, days, LocalDate.now().toEpochDay())

    /** Dec 1–31: the yearly recap (like youtube.com/recap) is on offer. */
    fun recapAvailable(now: LocalDate = LocalDate.now()) = now.monthValue == 12

    fun recapYear(now: LocalDate = LocalDate.now()): Int? = if (recapAvailable(now)) now.year else null

    fun recap(year: Int = LocalDate.now().year) = recap(plays, year)

    internal fun recap(list: List<Played>, year: Int) =
        summarizeRange(list.filter { LocalDate.ofEpochDay(it.day).year == year })

    internal fun summarize(list: List<Played>, days: Int, today: Long) =
        summarizeRange(list.filter { it.day >= today - days + 1 })

    private fun summarizeRange(inRange: List<Played>): WrappedSummary {
        val minutes = inRange.sumOf { it.seconds } / 60
        val top = inRange.filter { it.channel.isNotBlank() }
            .groupBy { it.channel }
            .map { (channel, plays) -> channel to plays.sumOf { it.seconds } }
            .sortedByDescending { it.second }
            .take(5)
        val hours = LongArray(24)
        inRange.forEach { if (it.hour in 0..23) hours[it.hour] += it.seconds }
        val days = inRange.map { it.day }.distinct().sorted()
        var streak = 0
        var run = 0
        days.forEachIndexed { i, day ->
            run = if (i > 0 && day == days[i - 1] + 1) run + 1 else 1
            if (run > streak) streak = run
        }
        return WrappedSummary(inRange.size, minutes, days.size, top, hours.toList(), streak)
    }
}

/** December's extra Library tile: the yearly recap, like youtube.com/recap but local. */
@Composable
fun RecapTile(year: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .height(78.dp)
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .background(c.primaryContainer)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(c.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Star, null, tint = c.onPrimary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.wrapped_recap_title, year.toString()), color = c.onPrimaryContainer, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            Text(
                stringResource(R.string.wrapped_recap_line), color = c.onPrimaryContainer.copy(alpha = 0.78f),
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = c.onPrimaryContainer.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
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
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = c.onTertiaryContainer.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrappedSheet(startRecap: Boolean = false, onDismiss: () -> Unit) {
    val today = remember { LocalDate.now() }
    val hasRecap = Wrapped.recapAvailable(today)
    var days by remember { mutableIntStateOf(if (startRecap && hasRecap) -1 else 7) }
    val year = today.year
    val s = if (days == -1) Wrapped.recap(year) else Wrapped.summary(days)
    val c = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text(
                if (days == -1) stringResource(R.string.wrapped_recap_title, year.toString()) else stringResource(R.string.wrapped_title),
                fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp,
            )
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val choices = buildList {
                    add(7 to stringResource(R.string.wrapped_week))
                    add(30 to stringResource(R.string.wrapped_month))
                    if (hasRecap) add(-1 to stringResource(R.string.wrapped_recap_chip, year.toString()))
                }
                choices.forEach { (n, label) ->
                    Text(
                        label,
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
                Stat(s.streak.toString(), stringResource(R.string.wrapped_streak))
            }
            if (s.plays > 0) {
                Spacer(Modifier.height(24.dp))
                Text(stringResource(R.string.wrapped_hours), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(Modifier.height(10.dp))
                HourBars(s.hours)
                s.hours.indices.maxByOrNull { s.hours[it] }?.takeIf { s.hours[it] > 0 }?.let { peak ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.wrapped_busy_hour, "%02d:00".format(peak)),
                        color = c.onSurfaceVariant, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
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
private fun HourBars(hours: List<Long>) {
    val c = MaterialTheme.colorScheme
    val max = hours.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Row(
        Modifier.fillMaxWidth().height(52.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        hours.forEach { v ->
            val h = if (v <= 0L) 3.dp else (8 + 44 * (v.toFloat() / max)).dp
            Box(
                Modifier.weight(1f).height(h).clip(RoundedCornerShape(3.dp))
                    .background(if (v <= 0L) c.surfaceContainerHighest else c.primary),
            )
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

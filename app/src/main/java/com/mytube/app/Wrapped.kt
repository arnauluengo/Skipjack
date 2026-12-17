package com.mytube.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime

/** A video played on this phone, logged when it opens (not when it finishes). */
data class Played(
    val id: String, val title: String, val channel: String, val seconds: Long, val day: Long,
    /** Hour of day 0–23 when it opened; -1 when unknown. */
    val hour: Int = -1,
    val avatar: String? = null,
)

data class WrappedSummary(
    val plays: Int, val minutes: Long, val days: Int, val top: List<Pair<String, Long>>,
    /** Seconds watched in each hour of the day, 0–23 (this phone only). */
    val hours: List<Long> = List(24) { 0L },
    /** Longest run of consecutive active days on this phone. */
    val streak: Int = 0,
    val topVideo: Played? = null,
    val localPlays: Int = 0,
    val youtubePlays: Int = 0,
)

/**
 * Private watching stats. Local plays are kept on the phone; when signed in the Wrapped story also
 * folds in the account's YouTube watch history on the fly (nothing from that is stored here).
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
                Played(
                    o.getString("i"), o.optString("t"), o.optString("c"), o.getLong("s"), o.getLong("d"),
                    o.optInt("h", -1), o.optString("a").ifBlank { null },
                )
            }
        }.getOrDefault(emptyList())
    }

    fun add(video: VideoItem) {
        if (GuestMode.active) return
        val now = LocalDateTime.now()
        plays = (plays + Played(
            video.id, video.title, video.channel, video.durationSec, now.toLocalDate().toEpochDay(), now.hour, video.avatar,
        )).takeLast(MAX)
        val a = JSONArray()
        plays.forEach {
            a.put(
                JSONObject().put("i", it.id).put("t", it.title).put("c", it.channel).put("s", it.seconds)
                    .put("d", it.day).put("h", it.hour).put("a", it.avatar ?: ""),
            )
        }
        prefs?.edit()?.putString("plays", a.toString())?.apply()
    }

    /** Dec 1–31: the yearly Wrapped is on offer. */
    fun recapAvailable(now: LocalDate = LocalDate.now()) = now.monthValue == 12

    fun recapYear(now: LocalDate = LocalDate.now()): Int? = if (recapAvailable(now)) now.year else null

    fun recap(year: Int = LocalDate.now().year, history: List<HistoryPlay> = emptyList()) =
        recap(plays, year, historyPlayed(history))

    internal fun recap(local: List<Played>, year: Int, history: List<Played> = emptyList()): WrappedSummary {
        val localYear = local.filter { LocalDate.ofEpochDay(it.day).year == year }
        val seen = localYear.mapTo(HashSet()) { it.id }
        val extra = history.filter { it.id.isNotBlank() && seen.add(it.id) }
        val all = localYear + extra
        val minutes = all.sumOf { it.seconds } / 60
        val top = all.filter { it.channel.isNotBlank() }
            .groupBy { it.channel }
            .map { (channel, plays) -> channel to plays.sumOf { it.seconds } }
            .sortedByDescending { it.second }
            .take(5)
        val hours = LongArray(24)
        localYear.forEach { if (it.hour in 0..23) hours[it.hour] += it.seconds }
        val days = localYear.map { it.day }.distinct().sorted()
        var streak = 0
        var run = 0
        days.forEachIndexed { i, day ->
            run = if (i > 0 && day == days[i - 1] + 1) run + 1 else 1
            if (run > streak) streak = run
        }
        return WrappedSummary(
            plays = all.size,
            minutes = minutes,
            days = days.size,
            top = top,
            hours = hours.toList(),
            streak = streak,
            topVideo = all.maxByOrNull { it.seconds },
            localPlays = localYear.size,
            youtubePlays = extra.size,
        )
    }

    internal fun historyPlayed(list: List<HistoryPlay>): List<Played> = list.mapNotNull { hp ->
        val v = hp.item
        if (v.id.isBlank()) return@mapNotNull null
        Played(v.id, v.title, v.channel, watchedSeconds(v.durationSec, hp.percent), -1, -1, v.avatar)
    }

    internal fun watchedSeconds(duration: Long, percent: Int?): Long =
        if (duration <= 0) 0
        else if (percent != null && percent in 1..100) duration * percent / 100
        else duration
}

// Wrapped's own editorial palette: Skipjack red, ink and cream, so it reads the same on any theme.
private val WrappedRed = Color(0xFFD7261E)
private val WrappedRedDark = Color(0xFFB51B14)
private val WrappedInk = Color(0xFF121010)
private val WrappedCream = Color(0xFFF7F1E8)
private val WrappedCoral = Color(0xFFFF6A5E)

/** December's Library banner: a big, bold doorway into the yearly Wrapped. */
@Composable
fun WrappedBanner(year: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(148.dp)
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .clip(RoundedCornerShape(28.dp))
            .background(WrappedRed),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(WrappedRedDark, radius = size.height * 0.95f, center = Offset(size.width * 0.98f, size.height * 0.05f))
            drawCircle(WrappedRedDark.copy(alpha = 0.55f), radius = size.height * 0.55f, center = Offset(size.width * 0.76f, size.height * 1.02f))
            drawCircle(WrappedCream.copy(alpha = 0.10f), radius = size.height * 0.38f, center = Offset(size.width * 0.60f, size.height * 0.15f))
        }
        Row(Modifier.fillMaxSize().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.wrapped_word), color = WrappedCream, fontFamily = RoundedHeavy,
                    fontWeight = FontWeight.Black, fontSize = 34.sp, letterSpacing = (-1.2).sp,
                )
                Text(year.toString(), color = WrappedCream.copy(alpha = 0.82f), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.wrapped_banner_line), color = WrappedCream.copy(alpha = 0.9f),
                    fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.size(44.dp).clip(CircleShape).background(WrappedCream), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ChevronRight, null, tint = WrappedRed, modifier = Modifier.size(24.dp))
            }
        }
    }
}

private enum class StorySlide { Cover, Minutes, Stats, Hours, Channels, TopVideo, Outro, Empty }

/** Full-screen Spotify-style story: one bold card per page, swipe or let it move on by itself. */
@Composable
fun WrappedScreen(year: Int, onDismiss: () -> Unit) {
    var history by remember { mutableStateOf(emptyList<HistoryPlay>()) }
    var loading by remember { mutableStateOf(Account.signedIn && !GuestMode.active) }
    var fetched by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!loading) return@LaunchedEffect
        runCatching { InnerTube.historyPlays() }
            .onSuccess { history = it; fetched = true }
        loading = false
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(WrappedInk)) {
            if (loading) WrappedLoading(year)
            else WrappedStory(year, Wrapped.recap(year, history), fetched, onDismiss)
        }
    }
}

@Composable
private fun WrappedLoading(year: Int) {
    Box(
        Modifier.fillMaxSize().background(WrappedInk).systemBarsPadding().padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(R.string.wrapped_word), color = WrappedCream, fontFamily = RoundedHeavy,
                fontWeight = FontWeight.Black, fontSize = 32.sp, letterSpacing = (-1).sp,
            )
            Text(year.toString(), color = WrappedCoral, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(color = WrappedCoral, strokeWidth = 4.dp, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(18.dp))
            Text(
                stringResource(R.string.wrapped_loading), color = WrappedCream.copy(alpha = 0.8f),
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WrappedStory(year: Int, s: WrappedSummary, historyFetched: Boolean, onDismiss: () -> Unit) {
    val slides = remember(s) {
        buildList {
            add(StorySlide.Cover)
            if (s.plays == 0) add(StorySlide.Empty)
            else {
                add(StorySlide.Minutes)
                add(StorySlide.Stats)
                if (s.hours.any { it > 0 }) add(StorySlide.Hours)
                if (s.top.isNotEmpty()) add(StorySlide.Channels)
                if (s.topVideo != null) add(StorySlide.TopVideo)
                add(StorySlide.Outro)
            }
        }
    }
    val pager = rememberPagerState(pageCount = { slides.size })
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    LaunchedEffect(pager.currentPage, slides.size) {
        if (reduced || pager.currentPage == slides.lastIndex) return@LaunchedEffect
        delay(6_500)
        if (pager.currentPage < slides.lastIndex) pager.animateScrollToPage(pager.currentPage + 1)
    }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            val active = pager.currentPage == page
            val alpha by animateFloatAsState(if (active) 1f else 0.3f, tween(if (reduced) 0 else 320), label = "wrappedPage")
            val content: @Composable () -> Unit = {
                when (slides[page]) {
                    StorySlide.Cover -> CoverSlide(year, s, historyFetched)
                    StorySlide.Minutes -> MinutesSlide(s)
                    StorySlide.Stats -> StatsSlide(s)
                    StorySlide.Hours -> HoursSlide(s)
                    StorySlide.Channels -> ChannelsSlide(s)
                    StorySlide.TopVideo -> TopVideoSlide(s)
                    StorySlide.Outro -> OutroSlide(year, s, historyFetched)
                    StorySlide.Empty -> EmptySlide(year)
                }
            }
            Box(Modifier.fillMaxSize().alpha(alpha)) { content() }
        }
        WrappedTopBar(slides.size, pager.currentPage, onDismiss, Modifier.align(Alignment.TopCenter))
        if (!reduced && pager.currentPage < slides.lastIndex) {
            Row(
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 18.dp)
                    .clip(CircleShape).background(WrappedCream.copy(alpha = 0.14f))
                    .pressable { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
                    .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.wrapped_next), color = WrappedCream, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                Icon(Icons.Rounded.ChevronRight, null, tint = WrappedCream, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun WrappedTopBar(count: Int, current: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 12.dp, top = 10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(count) { i ->
                Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(WrappedCream.copy(alpha = 0.28f))) {
                    if (i <= current) Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(WrappedCream))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(WrappedCream.copy(alpha = 0.16f))
                    .pressable { onDismiss() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, stringResource(R.string.ui_close), tint = WrappedCream, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun SlideFrame(
    background: Color,
    decor: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(background)) {
        decor()
        Box(
            Modifier.fillMaxSize().systemBarsPadding().padding(start = 24.dp, end = 24.dp, top = 86.dp, bottom = 62.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) { content() }
        }
    }
}

@Composable
private fun CoverSlide(year: Int, s: WrappedSummary, historyFetched: Boolean) {
    SlideFrame(WrappedRed, decor = {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(WrappedRedDark, radius = size.width * 0.72f, center = Offset(size.width * 1.02f, size.height * 0.18f))
            drawCircle(WrappedRedDark.copy(alpha = 0.55f), radius = size.width * 0.46f, center = Offset(size.width * 0.08f, size.height * 0.95f))
            drawCircle(WrappedCream.copy(alpha = 0.08f), radius = size.width * 0.28f, center = Offset(size.width * 0.70f, size.height * 0.72f))
        }
    }) {
            Text(
                stringResource(R.string.wrapped_word).uppercase(), color = WrappedCream.copy(alpha = 0.75f),
                fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 3.5.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                year.toString(), color = WrappedCream, fontFamily = RoundedHeavy, fontWeight = FontWeight.Black,
                fontSize = 104.sp, letterSpacing = (-5).sp, lineHeight = 100.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.wrapped_cover_line), color = WrappedCream, fontFamily = RoundedHeavy,
                fontWeight = FontWeight.ExtraBold, fontSize = 25.sp, lineHeight = 30.sp, letterSpacing = (-0.6).sp,
            )
            Spacer(Modifier.height(22.dp))
            SourcePill(historyFetched, s.youtubePlays)
    }
}

@Composable
private fun SourcePill(historyFetched: Boolean, youtubePlays: Int) {
    Row(
        Modifier.clip(CircleShape).background(WrappedInk.copy(alpha = 0.22f)).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(if (historyFetched) R.string.wrapped_from_youtube else R.string.wrapped_local_only),
            color = WrappedCream, fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun MinutesSlide(s: WrappedSummary) {
    SlideFrame(WrappedInk) {
        Text(
            stringResource(R.string.wrapped_minutes).uppercase(), color = WrappedCoral,
            fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, letterSpacing = 2.2.sp,
        )
        Spacer(Modifier.height(10.dp))
        CountUp(s.minutes, fontSize = 96, color = WrappedCream)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.wrapped_minutes), color = WrappedCream.copy(alpha = 0.66f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(26.dp))
        Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(WrappedCoral.copy(alpha = 0.22f))) {
            Box(Modifier.fillMaxWidth(0.72f).height(10.dp).clip(CircleShape).background(WrappedCoral))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            stringResource(R.string.wrapped_between, s.plays.toString()), color = WrappedCream.copy(alpha = 0.86f),
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp,
        )
    }
}

@Composable
private fun StatsSlide(s: WrappedSummary) {
    SlideFrame(WrappedRed) {
        Text(
            stringResource(R.string.wrapped_year_label), color = WrappedCream.copy(alpha = 0.72f),
            fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 2.2.sp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.wrapped_cover_line), color = WrappedCream, fontFamily = RoundedHeavy,
            fontWeight = FontWeight.Black, fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = (-1.2).sp,
        )
        Spacer(Modifier.height(26.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(Modifier.weight(1f), s.plays.toString(), stringResource(R.string.ui_videos))
            StatCard(Modifier.weight(1f), s.days.toString(), stringResource(R.string.wrapped_days))
            StatCard(Modifier.weight(1f), s.streak.toString(), stringResource(R.string.wrapped_streak))
        }
    }
}

@Composable
private fun StatCard(modifier: Modifier, value: String, label: String) {
    Column(
        modifier.clip(RoundedCornerShape(22.dp)).background(WrappedInk.copy(alpha = 0.22f)).padding(horizontal = 12.dp, vertical = 16.dp),
    ) {
        Text(value, color = WrappedCream, fontFamily = RoundedHeavy, fontWeight = FontWeight.Black, fontSize = 28.sp, letterSpacing = (-0.8).sp)
        Spacer(Modifier.height(4.dp))
        Text(label, color = WrappedCream.copy(alpha = 0.78f), fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HoursSlide(s: WrappedSummary) {
    val reduced = rememberReducedMotion()
    val peak = s.hours.indices.maxByOrNull { s.hours[it] } ?: 0
    val grow by animateFloatAsState(if (reduced) 1f else 1f, tween(if (reduced) 0 else 700), label = "hoursGrow")
    SlideFrame(WrappedInk) {
        Text(
            stringResource(R.string.wrapped_hours), color = WrappedCream, fontFamily = RoundedHeavy,
            fontWeight = FontWeight.Black, fontSize = 28.sp, letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.wrapped_busy_hour, "%02d:00".format(peak)), color = WrappedCoral,
            fontWeight = FontWeight.ExtraBold, fontSize = 15.sp,
        )
        Spacer(Modifier.height(28.dp))
        HourBars(s.hours)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("00", color = WrappedCream.copy(alpha = 0.45f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("12", color = WrappedCream.copy(alpha = 0.45f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("23", color = WrappedCream.copy(alpha = 0.45f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HourBars(hours: List<Long>) {
    val reduced = rememberReducedMotion()
    val max = hours.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val shown by animateFloatAsState(if (reduced) 1f else 1f, tween(if (reduced) 0 else 700), label = "hourBars")
    Row(
        Modifier.fillMaxWidth().height(170.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        hours.forEach { v ->
            val frac = if (max <= 0) 0f else (v.toFloat() / max) * shown
            val h = if (v <= 0L) 4.dp else (12 + 158 * frac.coerceIn(0f, 1f)).dp
            Box(
                Modifier.weight(1f).height(h).clip(RoundedCornerShape(4.dp))
                    .background(if (v <= 0L) WrappedCream.copy(alpha = 0.12f) else if (v == max) WrappedCoral else WrappedCoral.copy(alpha = 0.55f)),
            )
        }
    }
}

@Composable
private fun ChannelsSlide(s: WrappedSummary) {
    val reduced = rememberReducedMotion()
    SlideFrame(WrappedRed) {
        Text(
            stringResource(R.string.wrapped_top), color = WrappedCream, fontFamily = RoundedHeavy,
            fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(22.dp))
        val max = s.top.firstOrNull()?.second?.coerceAtLeast(1L) ?: 1L
        s.top.forEachIndexed { i, (channel, seconds) ->
            val frac by animateFloatAsState(
                if (reduced) 1f else 1f, tween(if (reduced) 0 else 600), label = "channelBar",
            )
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "%02d".format(i + 1), color = WrappedCream.copy(alpha = 0.52f),
                    fontWeight = FontWeight.Black, fontSize = 13.sp, modifier = Modifier.width(28.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(channel, color = WrappedCream, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(WrappedInk.copy(alpha = 0.22f))) {
                        Box(Modifier.fillMaxWidth((seconds.toFloat() / max * frac).coerceIn(0f, 1f)).height(7.dp).clip(CircleShape).background(WrappedCream))
                    }
                }
            }
        }
    }
}

@Composable
private fun TopVideoSlide(s: WrappedSummary) {
    val v = s.topVideo ?: return
    SlideFrame(WrappedInk) {
        Text(
            stringResource(R.string.wrapped_top_video), color = WrappedCoral, fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp, letterSpacing = 1.8.sp,
        )
        Spacer(Modifier.height(14.dp))
        Thumbnail(
            "https://i.ytimg.com/vi/${v.id}/hqdefault.jpg",
            Modifier.fillMaxWidth().aspectRatio(16f / 9f), radius = 26,
        )
        Spacer(Modifier.height(18.dp))
        Text(
            v.title, color = WrappedCream, fontFamily = RoundedHeavy, fontWeight = FontWeight.Black,
            fontSize = 22.sp, lineHeight = 27.sp, letterSpacing = (-0.5).sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
        )
        if (v.channel.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(v.channel, color = WrappedCream.copy(alpha = 0.65f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun OutroSlide(year: Int, s: WrappedSummary, historyFetched: Boolean) {
    SlideFrame(WrappedRed) {
        Text(
            stringResource(R.string.wrapped_final_title, (year + 1).toString()), color = WrappedCream,
            fontFamily = RoundedHeavy, fontWeight = FontWeight.Black, fontSize = 42.sp, lineHeight = 46.sp, letterSpacing = (-1.5).sp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.wrapped_final_line), color = WrappedCream.copy(alpha = 0.84f),
            fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp,
        )
        Spacer(Modifier.height(24.dp))
        SourcePill(historyFetched, s.youtubePlays)
    }
}

@Composable
private fun EmptySlide(year: Int) {
    SlideFrame(WrappedInk) {
        Text(
            stringResource(R.string.wrapped_word).uppercase(), color = WrappedCoral, fontWeight = FontWeight.Black,
            fontSize = 13.sp, letterSpacing = 2.4.sp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            year.toString(), color = WrappedCream, fontFamily = RoundedHeavy, fontWeight = FontWeight.Black,
            fontSize = 76.sp, letterSpacing = (-3).sp,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.wrapped_empty), color = WrappedCream.copy(alpha = 0.75f),
            fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp,
        )
    }
}

@Composable
private fun CountUp(value: Long, fontSize: Int, color: Color) {
    val reduced = rememberReducedMotion()
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val shown by animateFloatAsState(
        if (started) value.toFloat() else 0f,
        tween(if (reduced) 0 else 1_050, easing = Motion.Emphasized),
        label = "wrappedCount",
    )
    Text(
        shown.toLong().toString(), color = color, fontFamily = RoundedHeavy, fontWeight = FontWeight.Black,
        fontSize = fontSize.sp, letterSpacing = (-3.5).sp, lineHeight = (fontSize * 0.92f).sp, maxLines = 1,
    )
}

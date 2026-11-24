package com.example.edgeguard.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.edgeguard.R
import com.example.edgeguard.history.DetectionRecord
import com.example.edgeguard.history.DetectionType
import com.example.edgeguard.history.HistoryRepository
import com.example.edgeguard.settings.AppPrefs
import com.example.edgeguard.ui.theme.EdgeGuardColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * History tab (Figma "Video detection history").
 *
 *  Tabs: All | Fake | AI Label | No alert
 *   - All       : "videos flagged" number, then one row (card) per warning, grouped by month and day.
 *                 Tap a card to read the advice for that kind of result.
 *   - Fake / AI Label / No alert : a short guide for that kind of result (with Read aloud).
 *     Older people often tap "I understand" on the pop-up without reading, so these pages are
 *     where they can read calmly, or have it read aloud.
 *   - "No alert" is NOT "safe": EdgeGuard only looks for AI labels and signs on the screen.
 */
@Composable
fun HistoryScreen() {
    val ctx = LocalContext.current
    val allRecords by HistoryRepository.get(ctx).records.collectAsState()
    val records = remember(allRecords) { allRecords.visibleRecords() }

    var filter by rememberSaveable { mutableIntStateOf(0) }          // 0 All, 1 Fake, 2 AI Label, 3 No alert
    var openMonth by rememberSaveable { mutableIntStateOf(-1) }      // year*12+month, -1 = none
    var openType by rememberSaveable { mutableIntStateOf(-1) }       // DetectionType ordinal opened from a card

    // Android back button goes up one level
    BackHandler(enabled = openType >= 0) { openType = -1 }
    BackHandler(enabled = openType < 0 && openMonth >= 0 && filter == 0) { openMonth = -1 }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        PageHeader(stringResource(R.string.setting_video_detection_history))

        FilterTabs(
            labels = listOf(R.string.filter_all, R.string.filter_fake, R.string.filter_ai_label, R.string.filter_no_alert),
            selected = filter,
            onSelect = { filter = it; openType = -1; openMonth = -1 }
        )
        Spacer(Modifier.height(12.dp))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                openType >= 0 -> AdvicePage(
                    type = DetectionType.entries[openType],
                    onBack = { openType = -1 }
                )
                filter == 1 -> AdvicePage(DetectionType.FAKE, onBack = null)
                filter == 2 -> AdvicePage(DetectionType.AI_LABEL, onBack = null)
                filter == 3 -> AdvicePage(DetectionType.SAFE, onBack = null)
                openMonth >= 0 -> MonthPage(
                    records = records,
                    monthKey = openMonth,
                    onBack = { openMonth = -1 },
                    onOpenType = { openType = it.ordinal }
                )
                else -> SummaryPage(records, onOpenMonth = { openMonth = it })
            }
        }
    }
}

// ------------------------------------------------------------------ tabs

@Composable
private fun FilterTabs(labels: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    // Pill chips. They scroll sideways if the text size is very large, so nothing gets squeezed.
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { i, res ->
            val on = i == selected
            val shape = RoundedCornerShape(50)
            Text(
                stringResource(res), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, softWrap = false,
                color = if (on) Color.White else EdgeGuardColors.TextPrimary,
                modifier = Modifier
                    .clip(shape)
                    .background(if (on) EdgeGuardColors.Accent else EdgeGuardColors.Card)
                    .border(1.dp, if (on) EdgeGuardColors.Accent else EdgeGuardColors.Divider, shape)
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

// ------------------------------------------------------------------ All tab: summary + months

@Composable
private fun SummaryPage(records: List<DetectionRecord>, onOpenMonth: (Int) -> Unit) {
    val locale = currentLocale()
    val months = remember(records) { records.map { monthKey(it.timeMillis) }.distinct() }   // newest first

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SoftCard(Modifier.fillMaxWidth(), tint = EdgeGuardColors.TintWarm, contentPadding = 22.dp) {
            Text(stringResource(R.string.history_last_3_months), fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = EdgeGuardColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Stat(records.size, R.string.stats_flagged)
        }
        Spacer(Modifier.height(20.dp))

        if (months.isEmpty()) {
            Text(stringResource(R.string.history_empty), fontSize = 17.sp, color = EdgeGuardColors.TextMuted)
        }
        months.forEach { key ->
            SoftCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), onClick = { onOpenMonth(key) }, contentPadding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(monthName(key, locale), fontSize = 19.sp, fontWeight = FontWeight.Bold,
                        color = EdgeGuardColors.TextPrimary, modifier = Modifier.weight(1f))
                    Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null,
                        tint = EdgeGuardColors.TextPrimary, modifier = Modifier.size(24.dp))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Stat(count: Int, formatRes: Int) {
    // The string is "%1$d videos flagged"; the number is shown big, the words next to it.
    val full = stringResource(formatRes, count)
    val words = full.removePrefix(count.toString()).trim()
    Row(verticalAlignment = Alignment.Bottom) {
        Text(count.toString(), fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, color = EdgeGuardColors.TextPrimary)
        Spacer(Modifier.width(10.dp))
        Text(words, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = EdgeGuardColors.TextPrimary,
            modifier = Modifier.weight(1f, fill = false).padding(bottom = 10.dp))
    }
}

// ------------------------------------------------------------------ month page

private sealed interface Row2 {
    data class Day(val label: String) : Row2
    data class Item(val record: DetectionRecord) : Row2
}

@Composable
private fun MonthPage(
    records: List<DetectionRecord>,
    monthKey: Int,
    onBack: () -> Unit,
    onOpenType: (DetectionType) -> Unit
) {
    val locale = currentLocale()
    val rows = remember(records, monthKey, locale) {
        val out = mutableListOf<Row2>()
        var lastDay = ""
        val dayFmt = SimpleDateFormat("d MMMM yyyy", locale)
        records.filter { monthKey(it.timeMillis) == monthKey }.forEach { r ->
            val day = dayFmt.format(Date(r.timeMillis))
            if (day != lastDay) { out.add(Row2.Day(day)); lastDay = day }
            out.add(Row2.Item(r))
        }
        out
    }

    Column(Modifier.fillMaxSize()) {
        BackRow(title = monthName(monthKey, locale), onBack = onBack)
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            items(rows) { row ->
                when (row) {
                    is Row2.Day -> Text(row.label, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        color = EdgeGuardColors.TextPrimary, modifier = Modifier.padding(top = 18.dp, bottom = 6.dp))
                    is Row2.Item -> RecordRow(row.record, locale) { onOpenType(row.record.type) }
                }
            }
        }
    }
}

@Composable
private fun RecordRow(r: DetectionRecord, locale: Locale, onClick: () -> Unit) {
    val (tagRes, titleRes, descRes, color) = when (r.type) {
        DetectionType.FAKE -> Quad(R.string.filter_fake, R.string.status_fake_title, R.string.status_fake_desc, EdgeGuardColors.Fake)
        DetectionType.AI_LABEL -> Quad(R.string.filter_ai_label, R.string.status_ai_label_title, R.string.status_ai_label_desc, Color(0xFFF07A1A))
        DetectionType.SAFE -> Quad(R.string.filter_no_alert, R.string.status_safe_title, R.string.status_safe_desc, Color(0xFF3B6EA5))
    }
    val tint = when (r.type) {
        DetectionType.FAKE -> EdgeGuardColors.TintRose
        DetectionType.AI_LABEL -> EdgeGuardColors.TintWarm
        DetectionType.SAFE -> EdgeGuardColors.TintBlue
    }
    val time = SimpleDateFormat("h.mm a", locale).format(Date(r.timeMillis))
        .replace("AM", "A.M.").replace("PM", "P.M.")

    // One soft card per result. Everything stacks downwards, so big text just makes the card taller.
    SoftCard(Modifier.fillMaxWidth().padding(vertical = 6.dp), tint = tint, onClick = onClick, contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusPill(stringResource(tagRes), color)
            Spacer(Modifier.weight(1f))
            Text(time, fontSize = 16.sp, color = EdgeGuardColors.TextPrimary, maxLines = 1)
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(titleRes), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = EdgeGuardColors.TextPrimary)
        Spacer(Modifier.height(4.dp))
        // AI-label rows say WHY it was flagged and show the start of the caption, so rows can be told apart.
        val (rawReason, snippet) = splitSource(r.source)
        val reason = if (r.type == DetectionType.AI_LABEL) reasonText(rawReason) else null
        if (reason != null) {
            Text(reason, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = EdgeGuardColors.TextPrimary)
            if (snippet.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text("\u201C" + snippet + (if (snippet.length >= 70) "\u2026" else "") + "\u201D",
                    fontSize = 16.sp, color = EdgeGuardColors.TextMuted, maxLines = 3)
            }
        } else {
            Text(stringResource(descRes), fontSize = 16.sp, color = EdgeGuardColors.TextPrimary)
        }
    }
}

/** The saved source is "reason<US>caption snippet" (US = unit separator). Older rows have only the reason. */
private fun splitSource(src: String): Pair<String, String> {
    val i = src.indexOf('\u001F')
    return if (i < 0) src to "" else src.substring(0, i) to src.substring(i + 1).trim()
}

/** Plain-words reason from the matcher's label. Returns null for old rows we cannot explain. */
@Composable
private fun reasonText(src: String): String? {
    val s = src.lowercase()
    val res = when {
        "creator ai hashtag" in s -> R.string.reason_hashtag
        "(made with)" in s -> R.string.reason_made_with
        "logo:" in s -> R.string.reason_logo
        "ai-generated" in s || "contains ai" in s || "ai generated" in s || "labeled as ai" in s ||
            "creator labeled" in s || "dijana" in s || "dilabelkan" in s || "mengandungi" in s -> R.string.reason_official
        s.startsWith("stage 1 ocr") -> R.string.reason_watermark
        else -> return null
    }
    return stringResource(res)
}

private data class Quad(val a: Int, val b: Int, val c: Int, val d: Color)

// ------------------------------------------------------------------ advice page (Fake / AI Label / Safe)

@Composable
private fun AdvicePage(type: DetectionType, onBack: (() -> Unit)?) {
    val ctx = LocalContext.current
    val speech = rememberSpeech()

    val titleRes: Int; val descRes: Int; val advice: List<Int>
    when (type) {
        DetectionType.FAKE -> {
            titleRes = R.string.details_fake_title; descRes = R.string.details_fake_desc
            advice = listOf(R.string.advice_avoid_trusting_content, R.string.advice_avoid_transferring_money,
                R.string.advice_consult_trusted_person)
        }
        DetectionType.AI_LABEL -> {
            titleRes = R.string.details_ai_label_title; descRes = R.string.details_ai_label_desc
            advice = listOf(R.string.advice_check_video_source, R.string.advice_treat_as_ad_or_animation,
                R.string.advice_be_careful_money_or_info)
        }
        DetectionType.SAFE -> {
            titleRes = R.string.details_no_alert_title; descRes = R.string.details_no_alert_desc
            advice = listOf(R.string.advice_check_video_source, R.string.advice_be_careful_money_or_info)
        }
    }
    val (circleColor, accent) = when (type) {
        DetectionType.FAKE -> Pair(Color(0xFFF9C9CE), Color(0xFFF0525C))
        DetectionType.AI_LABEL -> Pair(Color(0xFFFFF3C4), Color(0xFFF07A1A))
        DetectionType.SAFE -> Pair(Color(0xFFDCE8F5), Color(0xFF3B6EA5))
    }
    val title = stringResource(titleRes)
    val desc = stringResource(descRes)
    val adviceHeader = stringResource(R.string.section_you_are_advised_to)
    val adviceTexts = advice.map { stringResource(it) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (onBack != null) {
            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = null, tint = EdgeGuardColors.TextPrimary,
                modifier = Modifier
                    .clickable(role = Role.Button) { onBack() }
                    .padding(8.dp)
                    .size(26.dp))
        }

        Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // big icon in a soft coloured circle
            Box(
                Modifier.size(132.dp).clip(CircleShape).background(circleColor),
                contentAlignment = Alignment.Center
            ) {
                when (type) {
                    DetectionType.FAKE -> Image(painterResource(R.drawable.ic_alert_triangle), null, Modifier.size(72.dp))
                    DetectionType.AI_LABEL -> Image(painterResource(R.drawable.ic_robot), null, Modifier.size(76.dp))
                    DetectionType.SAFE -> Icon(painterResource(R.drawable.ic_help_circle), null,
                        tint = accent, modifier = Modifier.size(76.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                color = EdgeGuardColors.TextPrimary)
            Spacer(Modifier.height(10.dp))
            Text(desc, fontSize = 17.sp, lineHeight = 25.sp, textAlign = TextAlign.Center,
                color = EdgeGuardColors.TextMuted)
            Spacer(Modifier.height(16.dp))

            ReadAloudPill {
                val lang = AppPrefs.language(ctx) ?: "en"
                val locale = if (lang == "ms") Locale.forLanguageTag("ms-MY") else Locale.ENGLISH
                speech.speak((listOf(title, desc, adviceHeader) + adviceTexts).joinToString(". "), locale)
            }
        }

        Spacer(Modifier.height(24.dp))

        // "You are advised to" card with numbered steps
        SoftCard(Modifier.fillMaxWidth(), contentPadding = 18.dp) {
            Text(adviceHeader, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = EdgeGuardColors.TextPrimary)
            adviceTexts.forEachIndexed { i, text ->
                Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(accent.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${i + 1}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = EdgeGuardColors.TextPrimary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(text, fontSize = 17.sp, lineHeight = 24.sp, color = EdgeGuardColors.TextPrimary,
                        modifier = Modifier.weight(1f).padding(top = 2.dp))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ------------------------------------------------------------------ small helpers

@Composable
private fun BackRow(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = null, tint = EdgeGuardColors.TextPrimary,
            modifier = Modifier
                .clickable(role = Role.Button) { onBack() }
                .padding(8.dp)
                .size(26.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = EdgeGuardColors.TextPrimary)
    }
}

@Composable
private fun currentLocale(): Locale {
    val ctx = LocalContext.current
    return ctx.resources.configuration.locales[0]
}

private fun monthKey(timeMillis: Long): Int {
    val c = Calendar.getInstance().apply { timeInMillis = timeMillis }
    return c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH)
}

private fun monthName(key: Int, locale: Locale): String {
    val c = Calendar.getInstance().apply {
        clear(); set(Calendar.YEAR, key / 12); set(Calendar.MONTH, key % 12); set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMMM yyyy", locale).format(c.time)
}

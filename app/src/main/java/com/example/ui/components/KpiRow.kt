package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DashboardStats
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.Priority
import com.example.ui.theme.KpiAmber
import com.example.ui.theme.KpiAmberSoft
import com.example.ui.theme.KpiBlue
import com.example.ui.theme.KpiBlueSoft
import com.example.ui.theme.KpiCoral
import com.example.ui.theme.KpiCoralSoft
import com.example.ui.theme.KpiGreen
import com.example.ui.theme.KpiGreenSoft
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private enum class KpiTone { GOOD, MID, BAD, BLUE }

@Composable
fun KpiRow(
    stats: DashboardStats,
    language: AppLanguage,
    isDark: Boolean,
    isWide: Boolean
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    var tooltipText by remember { mutableStateOf<Pair<String, String>?>(null) }

    val agreementTone = when {
        stats.agreement == null -> KpiTone.BLUE
        stats.agreement >= 80 -> KpiTone.GOOD
        stats.agreement >= 60 -> KpiTone.MID
        else -> KpiTone.BAD
    }
    val fnTone = when {
        stats.falseNegativeRate == null -> KpiTone.BLUE
        stats.falseNegativeRate <= 10.0 -> KpiTone.GOOD
        stats.falseNegativeRate <= 25.0 -> KpiTone.MID
        else -> KpiTone.BAD
    }
    val waitTone = when (stats.nextPriority) {
        null -> KpiTone.BLUE
        Priority.High -> KpiTone.BAD
        Priority.Medium -> KpiTone.MID
        Priority.Low -> KpiTone.GOOD
    }

    val cards: List<@Composable (Modifier) -> Unit> = listOf(
        { mod ->
            CasesTodayKpiCard(
                stats = stats,
                language = language,
                isDark = isDark,
                t = t,
                onInfoClick = {
                    tooltipText = t("Cases today") to t("Number of patients added today. Extra images of the same patient are not counted as new cases.")
                },
                modifier = mod
            )
        },
        { mod ->
            AgreementKpiCard(
                stats = stats,
                tone = agreementTone,
                isDark = isDark,
                t = t,
                onInfoClick = {
                    tooltipText = t("AI vs doctor agreement") to t("Share of reviewed cases where the doctor and the AI made the same call (abnormal or normal). Before any review it is expected from the AI confidence.")
                },
                modifier = mod
            )
        },
        { mod ->
            FalseNegativesKpiCard(
                stats = stats,
                tone = fnTone,
                isDark = isDark,
                t = t,
                onInfoClick = {
                    tooltipText = t("False negatives") to t("False negatives require an AI-normal image that the doctor finds abnormal. A different abnormal diagnosis is not automatically a false negative. Before review, this is a confidence-based estimate, not a measured clinical rate.")
                },
                modifier = mod
            )
        },
        { mod ->
            WaitKpiCard(
                stats = stats,
                tone = waitTone,
                isDark = isDark,
                t = t,
                onInfoClick = {
                    tooltipText = t("High priority wait") to t("Each case gets a review time from 5 minutes (most severe) to 2 hours (least severe). This shows the minutes left for the next case in line, or how late it is.")
                },
                modifier = mod
            )
        }
    )

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            cards.forEach { card -> card(Modifier.weight(1f)) }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            cards.forEach { card -> card(Modifier.fillMaxWidth()) }
        }
    }

    tooltipText?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { tooltipText = null },
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { tooltipText = null }) {
                    Text(t("Close"))
                }
            }
        )
    }
}

@Composable
private fun CasesTodayKpiCard(
    stats: DashboardStats,
    language: AppLanguage,
    isDark: Boolean,
    t: (String) -> String,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = if (language == AppLanguage.AR) Locale("ar", "EG") else Locale.US
    val sparkLabels = remember(language) {
        val today = LocalDate.now()
        (0..6).map { i ->
            val dow: DayOfWeek = today.minusDays((6 - i).toLong()).dayOfWeek
            dow.getDisplayName(TextStyle.NARROW, locale)
        }
    }
    val maxCount = max(1, stats.spark.maxOrNull() ?: 1)

    KpiCardShell(
        accentColor = KpiBlue,
        iconBg = KpiBlueSoft,
        icon = Icons.Rounded.BarChart,
        title = t("Cases today"),
        subtitleEn = "Cases today",
        footer = t("last 7 days"),
        isDark = isDark,
        onInfoClick = onInfoClick,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${stats.casesToday}",
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = t("patients"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            if (stats.trend == null) {
                Text(
                    text = t("No data yesterday"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val up = stats.trend >= 0
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (up) KpiGreenSoft else KpiCoralSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (up) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                            contentDescription = null,
                            tint = if (up) KpiGreen else KpiCoral,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${if (up) "+" else ""}${stats.trend}% ${t("vs yesterday")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (up) KpiGreen else KpiCoral
                        )
                    }
                }
            }
        }

        // 7-day bar sparkline
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            stats.spark.forEachIndexed { index, count ->
                val isToday = index == 6
                val barHeight = (4f + (count.toFloat() / maxCount.toFloat()) * 36f).dp
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = if (count > 0) "$count" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                            .background(
                                if (isToday) Brush.verticalGradient(listOf(Color(0xFF4FA3C9), Color(0xFF2F7EA3)))
                                else Brush.verticalGradient(
                                    listOf(
                                        if (isDark) Color(0xFF2C3F47) else Color(0xFFD7E3E6),
                                        if (isDark) Color(0xFF2C3F47) else Color(0xFFD7E3E6)
                                    )
                                )
                            )
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = sparkLabels[index],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) KpiBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgreementKpiCard(
    stats: DashboardStats,
    tone: KpiTone,
    isDark: Boolean,
    t: (String) -> String,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val foot = when {
        stats.agreement == null -> t("No analyzed cases yet")
        stats.reviewedCount == 0 -> t("Expected before doctor review")
        else -> t("Based on the doctor's decisions")
    }

    KpiCardShell(
        accentColor = KpiGreen,
        iconBg = KpiGreenSoft,
        icon = Icons.Rounded.VerifiedUser,
        title = t("AI vs doctor agreement"),
        subtitleEn = "AI vs doctor agreement",
        footer = foot,
        isDark = isDark,
        onInfoClick = onInfoClick,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiRing(percent = stats.agreement?.toFloat(), tone = tone, isDark = isDark) {
                Text(
                    text = stats.agreement?.let { "$it%" } ?: "—",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stats.agreement?.let { ag ->
                    val label = when {
                        ag >= 80 -> t("Excellent")
                        ag >= 60 -> t("Acceptable")
                        else -> t("Weak")
                    }
                    ToneBadge(label, tone)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    KpiChip("${stats.reviewedCount} ${t("reviewed")}", KpiGreenSoft, KpiGreen, isDark)
                    KpiChip("${stats.pendingCount} ${t("expected")}", KpiBlueSoft, KpiBlue, isDark)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FalseNegativesKpiCard(
    stats: DashboardStats,
    tone: KpiTone,
    isDark: Boolean,
    t: (String) -> String,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val foot = when {
        stats.falseNegativeRate == null -> t("No confirmed abnormal cases yet")
        stats.reviewedCount == 0 -> t("Expected before doctor review")
        stats.fnCount == 0 -> t("No verified false negatives in reviewed cases")
        else -> t("Abnormal cases the AI called normal")
    }

    KpiCardShell(
        accentColor = KpiCoral,
        iconBg = KpiCoralSoft,
        icon = Icons.Rounded.ErrorOutline,
        title = t("False negatives"),
        subtitleEn = "False negatives",
        footer = foot,
        isDark = isDark,
        onInfoClick = onInfoClick,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiRing(percent = stats.falseNegativeRate?.toFloat(), tone = tone, isDark = isDark) {
                val formatted = stats.falseNegativeRate?.let {
                    val rounded = (it * 10.0).roundToInt() / 10.0
                    "$rounded%"
                } ?: "—"
                Text(text = formatted, style = MaterialTheme.typography.titleMedium)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stats.falseNegativeRate?.let { fn ->
                    val label = when {
                        fn <= 10.0 -> t("Low")
                        fn <= 25.0 -> t("Medium")
                        else -> t("High")
                    }
                    ToneBadge(label, tone)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    KpiChip("${stats.aiNegativeCount} ${t("called normal by AI")}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, isDark)
                    KpiChip("${stats.fnCount} ${t("caught by the doctor")}", KpiCoralSoft, KpiCoral, isDark)
                    if (stats.reviewedCount == 0) {
                        KpiChip("${stats.expectedMisses} ${t("expected missed")}", KpiBlueSoft, KpiBlue, isDark)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WaitKpiCard(
    stats: DashboardStats,
    tone: KpiTone,
    isDark: Boolean,
    t: (String) -> String,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val overdue = stats.highWait == 0 && (stats.overdueMinutes ?: 0) > 0
    val foot = when {
        stats.highWait == null -> t("No cases waiting")
        overdue -> t("Past its review time — review it now")
        else -> t("Minutes left before review is due")
    }
    val ringPercent = if (stats.highWait != null && stats.nextTarget != null && stats.nextTarget > 0) {
        (stats.highWait.toFloat() / stats.nextTarget.toFloat()) * 100f
    } else null

    KpiCardShell(
        accentColor = KpiAmber,
        iconBg = KpiAmberSoft,
        icon = Icons.Rounded.Speed,
        title = t("High priority wait"),
        subtitleEn = "High priority wait",
        footer = foot,
        isDark = isDark,
        borderColor = if (overdue) Color(0xFFF0B4AE) else null,
        onInfoClick = onInfoClick,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiRing(percent = ringPercent, tone = tone, isDark = isDark) {
                when {
                    stats.highWait == null -> Text("—", style = MaterialTheme.typography.titleLarge)
                    overdue -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatMinutes(stats.overdueMinutes ?: 0, t),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(t("late"), style = MaterialTheme.typography.labelSmall, color = KpiCoral)
                    }
                    stats.highWait == 0 -> Text(
                        text = t("Ready now"),
                        style = MaterialTheme.typography.labelSmall,
                        color = KpiGreen,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${stats.highWait}", style = MaterialTheme.typography.titleLarge)
                        Text(t("min"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stats.nextPriority?.let { p -> ToneBadge(t(p.name), tone) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    KpiChip("${stats.waitingCount} ${t("cases waiting")}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, isDark)
                    KpiChip("${stats.highWaitingCount} ${t("urgent")}", KpiCoralSoft, KpiCoral, isDark)
                    stats.nextTarget?.let { target ->
                        KpiChip("${t("target")} $target ${t("min")}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, isDark)
                    }
                }
            }
        }
    }
}

private fun formatMinutes(m: Int, t: (String) -> String): String = when {
    m >= 1440 -> "${m / 1440} ${t("days")}"
    m < 60 -> "$m ${t("min")}"
    else -> {
        val h = m / 60
        val rem = m % 60
        if (rem == 0) "$h ${t("h")}" else "$h ${t("h")} $rem ${t("min")}"
    }
}

@Composable
private fun KpiCardShell(
    accentColor: Color,
    iconBg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitleEn: String,
    footer: String,
    isDark: Boolean,
    borderColor: Color? = null,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor ?: MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(175.dp)
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(31.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(17.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp))
                        Text(
                            text = subtitleEn.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onInfoClick, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = title,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                content()

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                Text(
                    text = footer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun KpiRing(
    percent: Float?,
    tone: KpiTone,
    isDark: Boolean,
    center: @Composable () -> Unit
) {
    val target = (percent ?: 0f).coerceIn(0f, 100f)
    val animatedPercent by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 650),
        label = "kpi_ring"
    )
    val strokeColor = when (tone) {
        KpiTone.GOOD -> KpiGreen
        KpiTone.MID -> KpiAmber
        KpiTone.BAD -> KpiCoral
        KpiTone.BLUE -> KpiBlue
    }
    val trackColor = if (isDark) Color(0xFF24333A) else Color(0xFFEDF2F3)

    Box(
        modifier = Modifier.size(72.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(72.dp)) {
            val strokeWidth = 7.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = strokeColor,
                startAngle = -90f,
                sweepAngle = 360f * (animatedPercent / 100f),
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        center()
    }
}

@Composable
private fun ToneBadge(label: String, tone: KpiTone) {
    val (bg, fg) = when (tone) {
        KpiTone.GOOD -> KpiGreenSoft to KpiGreen
        KpiTone.MID -> KpiAmberSoft to KpiAmber
        KpiTone.BAD -> KpiCoralSoft to KpiCoral
        KpiTone.BLUE -> KpiBlueSoft to KpiBlue
    }
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun KpiChip(label: String, bg: Color, fg: Color, isDark: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isDark) Color(0xFF24333A) else bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (isDark && fg == MaterialTheme.colorScheme.onSurfaceVariant) Color(0xFFA9BCC0) else fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

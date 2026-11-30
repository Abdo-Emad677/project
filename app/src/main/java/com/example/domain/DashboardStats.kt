package com.example.domain

import com.example.model.Priority
import com.example.model.StudyEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val MIN_WAIT = 5
private const val MAX_WAIT = 120

private val NORMAL_FINDING_REGEX = Regex(
    "^(?:normal|طبيعي|طبيعية|no obvious acute abnormality|no acute abnormality|no acute abnormalities|no abnormality detected|لا توجد علامات مرضية|لا توجد تغيرات مرضية|لا يوجد مرض واضح)[.!،\\s]*$",
    RegexOption.IGNORE_CASE
)

private val REVIEWED_STATUSES = setOf("confirmed", "rejected", "modified")

data class StatStudy(
    val id: String,
    val createdAtMillis: Long,
    val status: String,
    val priority: Priority,
    val score: Int,
    val finding: String,
    val aiFinding: String?,
    val aiPriority: Priority?
) {
    companion object {
        fun fromEntity(study: StudyEntity): StatStudy = StatStudy(
            id = study.id,
            createdAtMillis = study.createdAtMillis,
            status = study.status,
            priority = Priority.fromRaw(study.priority),
            score = study.score,
            finding = study.finding,
            aiFinding = study.aiFinding,
            aiPriority = study.aiPriority?.let { Priority.fromRaw(it) }
        )
    }
}

data class DashboardStats(
    val casesToday: Int = 0,
    val trend: Int? = null,
    val spark: List<Int> = List(7) { 0 },
    val agreement: Int? = null,
    val reviewedCount: Int = 0,
    val pendingCount: Int = 0,
    val falseNegativeRate: Double? = null,
    val fnCount: Int = 0,
    val aiNegativeCount: Int = 0,
    val expectedMisses: Double = 0.0,
    val highWait: Int? = null,
    val overdueMinutes: Int? = null,
    val nextPriority: Priority? = null,
    val nextTarget: Int? = null,
    val highWaitingCount: Int = 0,
    val waitingCount: Int = 0
)

fun waitMinutes(priority: Priority, score: Int): Int {
    val s = min(100, max(0, score))
    val (lo, hi) = when (priority) {
        Priority.High -> 5.0 to 20.0
        Priority.Medium -> 20.0 to 60.0
        Priority.Low -> 60.0 to 120.0
    }
    val t = if (priority == Priority.Low) s / 100.0 else 1.0 - s / 100.0
    return (lo + (hi - lo) * t).roundToInt().coerceIn(MIN_WAIT, MAX_WAIT)
}

fun isNormalFinding(finding: String?): Boolean {
    if (finding.isNullOrBlank()) return true
    return NORMAL_FINDING_REGEX.matches(finding.trim())
}

private fun aiNegative(study: StatStudy): Boolean = isNormalFinding(study.aiFinding)

private fun sameText(a: String?, b: String?): Boolean =
    (a ?: "").trim().equals((b ?: "").trim(), ignoreCase = true)

private fun doctorAbnormal(study: StatStudy): Boolean {
    if (study.status == "confirmed") return !aiNegative(study)
    if (study.status == "rejected" && sameText(study.finding, study.aiFinding)) return aiNegative(study)
    return !isNormalFinding(study.finding)
}

private fun triageAgrees(study: StatStudy): Boolean = doctorAbnormal(study) == !aiNegative(study)

private fun aiMissed(study: StatStudy): Boolean = aiNegative(study) && doctorAbnormal(study)

fun remainingWaitMinutes(study: StatStudy, nowMillis: Long = System.currentTimeMillis()): Int {
    val target = waitMinutes(study.priority, study.score)
    val elapsedMinutes = max(0.0, (nowMillis - study.createdAtMillis) / 60000.0)
    return max(0.0, target - elapsedMinutes).roundToInt()
}

private fun confidence(study: StatStudy): Double =
    (study.score.coerceIn(0, 100)) / 100.0

fun computeDashboardStats(
    studies: List<StatStudy>,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): DashboardStats {
    val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    val yesterday = today.minusDays(1)

    fun countOn(date: LocalDate): Int = studies.count { s ->
        Instant.ofEpochMilli(s.createdAtMillis).atZone(zoneId).toLocalDate() == date
    }

    val casesToday = countOn(today)
    val casesYesterday = countOn(yesterday)
    val trend = if (casesYesterday == 0) null else (((casesToday - casesYesterday).toDouble() / casesYesterday) * 100.0).roundToInt()
    val spark = (0..6).map { idx -> countOn(today.minusDays((6 - idx).toLong())) }

    val analyzed = studies.filter { !it.aiFinding.isNullOrBlank() }
    val reviewed = analyzed.filter { it.status in REVIEWED_STATUSES }
    val pending = analyzed.filter { it.status !in REVIEWED_STATUSES }

    val useReal = reviewed.isNotEmpty()
    val agreement = when {
        analyzed.isEmpty() -> null
        useReal -> ((reviewed.count(::triageAgrees).toDouble() / reviewed.size) * 100.0).roundToInt()
        else -> ((pending.sumOf(::confidence) / pending.size) * 100.0).roundToInt()
    }

    var positives = 0.0
    var misses = 0.0
    var fnCount = 0
    if (useReal) {
        for (s in reviewed) {
            if (doctorAbnormal(s)) {
                positives += 1.0
                if (aiMissed(s)) {
                    misses += 1.0
                    fnCount += 1
                }
            }
        }
    } else {
        for (s in pending) {
            if (aiNegative(s)) {
                val p = 1.0 - confidence(s)
                positives += p
                misses += p
            } else {
                positives += confidence(s)
            }
        }
    }

    val aiNegativeCount = analyzed.count(::aiNegative)
    val expectedMisses = if (useReal) 0.0 else (misses * 10.0).roundToInt() / 10.0
    val falseNegativeRate = if (positives > 0.0) ((misses / positives) * 1000.0).roundToInt() / 10.0 else null

    val waiting = pending.sortedWith(
        compareBy<StatStudy> { it.priority.rank }
            .thenBy { remainingWaitMinutes(it, nowMillis) }
    )
    val next = waiting.firstOrNull()
    val highWait = next?.let { remainingWaitMinutes(it, nowMillis) }
    val overdueMinutes = next?.let {
        val elapsedMin = ((nowMillis - it.createdAtMillis) / 60000.0).roundToInt()
        max(0, elapsedMin - waitMinutes(it.priority, it.score))
    }

    return DashboardStats(
        casesToday = casesToday,
        trend = trend,
        spark = spark,
        agreement = agreement,
        reviewedCount = reviewed.size,
        pendingCount = pending.size,
        falseNegativeRate = falseNegativeRate,
        fnCount = fnCount,
        aiNegativeCount = aiNegativeCount,
        expectedMisses = expectedMisses,
        highWait = highWait,
        overdueMinutes = overdueMinutes,
        nextPriority = next?.priority,
        nextTarget = next?.let { waitMinutes(it.priority, it.score) },
        highWaitingCount = pending.count { it.priority == Priority.High },
        waitingCount = pending.size
    )
}

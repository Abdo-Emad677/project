package com.example.data.report

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.DoctorEntity
import com.example.model.PatientEntity
import com.example.model.PatientHistory
import com.example.model.Priority
import com.example.model.ReviewDecisionStatus
import com.example.model.SavedAnalysis
import com.example.model.Sex
import com.example.model.SmokingStatus
import com.example.model.StudyEntity
import com.example.model.StudyImageItem
import com.example.model.SuspiciousRegion
import com.example.model.SymptomDuration
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfReportGenerator(private val context: Context) {

    companion object {
        private const val PAGE_WIDTH = 595   // A4 width in points (72 dpi)
        private const val PAGE_HEIGHT = 842  // A4 height in points
        private const val MARGIN = 36f
        private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2f)
    }

    fun generate(
        fileName: String,
        study: StudyEntity,
        patient: PatientEntity?,
        doctor: DoctorEntity?,
        history: PatientHistory,
        viewedImage: StudyImageItem?,
        analysis: SavedAnalysis,
        language: AppLanguage
    ): File {
        val t = { key: String -> TriageStrings.t(language, key) }
        val isRtl = language == AppLanguage.AR
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val outFile = File(reportsDir, fileName)

        val document = PdfDocument()
        try {
            val writer = PdfPageWriter(document, isRtl)

            // 1. Header Banner
            writer.drawHeader(
                brand = "TriageRay",
                subtitle = t("AI-Assisted Chest X-Ray Triage Report"),
                generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            )

            // 2. Patient & Case Summary Card
            val sexLabel = Sex.fromLabel(patient?.sex).label
            val ageText = patient?.age?.takeIf { it >= 0 }?.let { "$it ${t("y")}" } ?: "—"
            val decision = ReviewDecisionStatus.fromDb(study.status)
            val statusLabel = when (decision) {
                ReviewDecisionStatus.Confirmed -> t("Confirmed")
                ReviewDecisionStatus.Rejected -> t("Rejected")
                ReviewDecisionStatus.Modified -> t("Modified")
                null -> t("Pending")
            }
            val doctorText = doctor?.let { "${it.name} (${it.specialty})" } ?: "—"

            writer.drawSectionTitle(t("Case & Patient Summary"))
            val summaryRows = buildList {
                add(t("Patient code") to study.patientCode)
                patient?.patientName?.trim()?.takeIf { it.isNotBlank() }?.let {
                    add(t("Patient name") to it)
                }
                add(t("Age") to ageText)
                add(t("Gender") to t(sexLabel))
                add(t("Assign a doctor") to doctorText)
                add(t("Status") to statusLabel)
                add(t("Image") to (viewedImage?.name?.ifBlank { study.imageName } ?: study.imageName))
            }
            writer.drawKeyValueGrid(summaryRows)

            viewedImage?.details?.let { d ->
                val imgDetailLine = buildList {
                    if (d.patientCode.isNotBlank()) add("${t("Patient code")}: ${d.patientCode}")
                    if (d.age.isNotBlank()) add("${t("Age")}: ${d.age}")
                    if (d.takenOn.isNotBlank()) add("${t("Date")}: ${d.takenOn}")
                    if (d.notes.isNotBlank()) add("${t("Notes")}: ${d.notes}")
                }.joinToString(" · ")
                if (imgDetailLine.isNotBlank()) {
                    writer.drawBodyText(imgDetailLine, muted = true)
                }
            }

            writer.addSpace(10f)

            // 3. Triage Priority & AI Finding + X-ray Image Side-by-Side
            writer.drawSectionTitle(t("AI pre-screening"))
            val priorityEnum = analysis.priorityEnum()
            val regions = analysis.validatedRegions()
            val imagePath = viewedImage?.imagePath?.takeIf { it.isNotBlank() } ?: study.imagePath

            writer.drawAiOverviewWithXray(
                priorityLabel = t(priorityEnum.name),
                priorityEnum = priorityEnum,
                finding = study.decisionDiagnosis?.takeIf { it.isNotBlank() } ?: analysis.finding,
                confidence = analysis.score,
                modelLine = "${analysis.provider} · ${analysis.model}",
                imagePath = imagePath,
                regions = regions,
                t = t
            )

            writer.addSpace(10f)

            // 4. AI Summary & Report
            if (analysis.summary.isNotBlank()) {
                writer.drawSectionTitle(t("AI Summary"))
                writer.drawCalloutBox(analysis.summary)
            }
            val trimmedReport = analysis.report.trim()
            if (trimmedReport.isNotBlank() && trimmedReport != analysis.summary.trim()) {
                writer.addSpace(6f)
                writer.drawSectionTitle(t("Gemini report"))
                writer.drawBodyText(trimmedReport)
            }

            if (analysis.findings.isNotEmpty()) {
                writer.addSpace(6f)
                writer.drawSectionTitle(t("Differential findings"))
                val diffRows = analysis.findings.map { item ->
                    t(item.finding) to "${item.probability}%"
                }
                writer.drawKeyValueGrid(diffRows)
            }

            if (regions.isNotEmpty()) {
                writer.addSpace(6f)
                writer.drawSectionTitle(t("Detected regions"))
                regions.forEachIndexed { idx, region ->
                    writer.drawBodyText("${idx + 1}. ${region.label} — ${region.location}")
                }
            }

            // 5. Doctor Review Decision Notes (if any)
            if (decision != null || !study.decisionNote.isNullOrBlank()) {
                writer.addSpace(8f)
                writer.drawSectionTitle(t("DOCTOR REVIEW"))
                val decisionSummary = buildString {
                    append(statusLabel)
                    study.decisionDiagnosis?.takeIf { it.isNotBlank() }?.let {
                        append(" · ${t(it)}")
                    }
                    study.decisionTime?.takeIf { it.isNotBlank() }?.let {
                        append(" · $it")
                    }
                }
                writer.drawBodyText(decisionSummary, bold = true)
                study.decisionNote?.takeIf { it.isNotBlank() }?.let { note ->
                    writer.drawBodyText("${t("Notes")}: $note")
                }
            }

            // 6. Patient Clinical History
            writer.addSpace(8f)
            writer.drawSectionTitle(t("Patient Clinical History"))
            if (!history.hasAnyClinicalData()) {
                writer.drawBodyText(t("No clinical history recorded."), muted = true)
            } else {
                val historyRows = buildList {
                    if (history.symptoms.isNotEmpty()) {
                        add(t("Chief complaint / Symptoms") to history.symptoms.joinToString(", ") { t(it) })
                    }
                    if (history.symptomDuration.isNotBlank() && history.symptomDuration != SymptomDuration.Unspecified.label) {
                        add(t("Symptom duration") to t(history.symptomDuration))
                    }
                    if (history.smokingStatus.isNotBlank() && history.smokingStatus != SmokingStatus.Unknown.label) {
                        add(t("Smoking status") to t(history.smokingStatus))
                    }
                    if (history.chronicConditions.isNotEmpty()) {
                        add(t("Chronic conditions") to history.chronicConditions.joinToString(", ") { t(it) })
                    }
                    if (history.priorSurgeriesOrTb.isNotEmpty()) {
                        add(t("Prior surgeries / TB history") to history.priorSurgeriesOrTb.joinToString(", ") { t(it) })
                    }
                    if (history.priorHistoryDetails.isNotBlank()) {
                        add(t("Prior surgery or TB details") to history.priorHistoryDetails)
                    }
                    if (history.clinicalNotes.isNotBlank()) {
                        add(t("Clinical notes") to history.clinicalNotes)
                    }
                }
                writer.drawKeyValueGrid(historyRows)
            }

            // 7. Limitations & Disclaimer Footer
            writer.addSpace(12f)
            writer.drawDivider()
            writer.addSpace(6f)
            if (analysis.limitations.isNotBlank()) {
                writer.drawBodyText(analysis.limitations, muted = true, small = true)
            }
            writer.drawBodyText(
                t("AI assists the review. The final diagnosis is the doctor's decision."),
                muted = true,
                small = true
            )

            writer.finishCurrentPage()
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
            return outFile
        } finally {
            document.close()
        }
    }

    private inner class PdfPageWriter(
        private val document: PdfDocument,
        private val isRtl: Boolean
    ) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas = Canvas()
        private var y = MARGIN

        private val brandTealColor = Color.rgb(31, 59, 64)
        private val brandCoralColor = Color.rgb(209, 102, 84)
        private val surfaceBgColor = Color.rgb(244, 248, 249)
        private val borderColor = Color.rgb(212, 224, 227)
        private val textDarkColor = Color.rgb(28, 43, 47)
        private val textMutedColor = Color.rgb(94, 114, 119)

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        private val titleTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDarkColor
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDarkColor
            textSize = 10.5f
        }
        private val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDarkColor
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val mutedTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMutedColor
            textSize = 9.5f
        }
        private val smallMutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMutedColor
            textSize = 8.5f
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            finishCurrentPage()
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            currentPage = document.startPage(info)
            canvas = currentPage!!.canvas
            y = MARGIN
        }

        fun finishCurrentPage() {
            currentPage?.let { page ->
                val pageTag = smallMutedPaint
                val label = "$pageNumber"
                val w = pageTag.measureText(label)
                page.canvas.drawText(label, PAGE_WIDTH - MARGIN - w, PAGE_HEIGHT - 18f, pageTag)
                document.finishPage(page)
            }
            currentPage = null
        }

        private fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN - 16f) {
                startNewPage()
            }
        }

        fun addSpace(dp: Float) {
            y += dp
        }

        fun drawDivider() {
            ensureSpace(4f)
            strokePaint.color = borderColor
            strokePaint.strokeWidth = 1f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, strokePaint)
            y += 4f
        }

        fun drawHeader(brand: String, subtitle: String, generatedAt: String) {
            val headerHeight = 64f
            ensureSpace(headerHeight + 12f)
            fillPaint.color = brandTealColor
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + headerHeight)
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)

            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(203, 232, 228)
                textSize = 10f
            }
            val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(218, 237, 234)
                textSize = 9f
            }

            canvas.drawText(brand, MARGIN + 16f, y + 26f, brandPaint)
            val dateWidth = datePaint.measureText(generatedAt)
            canvas.drawText(generatedAt, PAGE_WIDTH - MARGIN - 16f - dateWidth, y + 25f, datePaint)

            drawStaticText(
                text = subtitle,
                paint = subPaint,
                left = MARGIN + 16f,
                top = y + 34f,
                width = CONTENT_WIDTH - 32f
            )

            y += headerHeight + 14f
        }

        fun drawSectionTitle(title: String) {
            val layout = buildStaticLayout(title, titleTextPaint, CONTENT_WIDTH)
            ensureSpace(layout.height + 10f)
            fillPaint.color = brandCoralColor
            val barX = if (isRtl) PAGE_WIDTH - MARGIN - 3f else MARGIN
            canvas.drawRect(barX, y + 2f, barX + 3f, y + layout.height - 1f, fillPaint)
            val textLeft = if (isRtl) MARGIN else MARGIN + 9f
            drawStaticLayoutAt(layout, textLeft, y)
            y += layout.height + 6f
        }

        fun drawBodyText(text: String, muted: Boolean = false, bold: Boolean = false, small: Boolean = false) {
            val paint = when {
                small -> smallMutedPaint
                muted -> mutedTextPaint
                bold -> boldBodyPaint
                else -> bodyTextPaint
            }
            val layout = buildStaticLayout(text, paint, CONTENT_WIDTH)
            ensureSpace(layout.height + 4f)
            drawStaticLayoutAt(layout, MARGIN, y)
            y += layout.height + 4f
        }

        fun drawCalloutBox(text: String) {
            val pad = 10f
            val layout = buildStaticLayout(text, bodyTextPaint, CONTENT_WIDTH - pad * 2f)
            val boxH = layout.height + pad * 2f
            ensureSpace(boxH + 6f)
            fillPaint.color = surfaceBgColor
            strokePaint.color = borderColor
            strokePaint.strokeWidth = 1f
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + boxH)
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
            drawStaticLayoutAt(layout, MARGIN + pad, y + pad)
            y += boxH + 6f
        }

        fun drawKeyValueGrid(items: List<Pair<String, String>>) {
            if (items.isEmpty()) return
            val pad = 10f
            val labelW = 140f
            val valW = CONTENT_WIDTH - pad * 2f - labelW - 10f

            val rows = items.map { (k, v) ->
                buildStaticLayout(k, mutedTextPaint, labelW) to
                    buildStaticLayout(v.ifBlank { "—" }, boldBodyPaint, valW)
            }
            val totalHeight = rows.sumOf { (l, r) -> maxOf(l.height, r.height) + 6 } + pad * 2f
            ensureSpace(totalHeight + 4f)

            fillPaint.color = surfaceBgColor
            strokePaint.color = borderColor
            strokePaint.strokeWidth = 1f
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + totalHeight)
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

            var rowY = y + pad
            for ((labelLayout, valueLayout) in rows) {
                val labelX = if (isRtl) PAGE_WIDTH - MARGIN - pad - labelW else MARGIN + pad
                val valX = if (isRtl) MARGIN + pad else MARGIN + pad + labelW + 10f
                drawStaticLayoutAt(labelLayout, labelX, rowY)
                drawStaticLayoutAt(valueLayout, valX, rowY)
                rowY += maxOf(labelLayout.height, valueLayout.height) + 6f
            }
            y += totalHeight + 4f
        }

        fun drawAiOverviewWithXray(
            priorityLabel: String,
            priorityEnum: Priority,
            finding: String,
            confidence: Int,
            modelLine: String,
            imagePath: String,
            regions: List<SuspiciousRegion>,
            t: (String) -> String
        ) {
            val boxSize = 165f
            ensureSpace(boxSize + 18f)

            val cardTop = y
            val cardHeight = boxSize + 16f
            fillPaint.color = surfaceBgColor
            strokePaint.color = borderColor
            strokePaint.strokeWidth = 1f
            val cardRect = RectF(MARGIN, cardTop, PAGE_WIDTH - MARGIN, cardTop + cardHeight)
            canvas.drawRoundRect(cardRect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(cardRect, 10f, 10f, strokePaint)

            // Draw X-ray thumbnail stage on the right (or left for RTL)
            val imgLeft = if (isRtl) MARGIN + 10f else PAGE_WIDTH - MARGIN - 10f - boxSize
            val imgTop = cardTop + 8f
            val stageRect = RectF(imgLeft, imgTop, imgLeft + boxSize, imgTop + boxSize)
            fillPaint.color = Color.rgb(18, 25, 28)
            canvas.drawRoundRect(stageRect, 8f, 8f, fillPaint)

            drawXrayWithRegions(imagePath, stageRect, regions)

            // Draw Priority + Finding + Score + Model on the text side
            val textLeft = if (isRtl) imgLeft + boxSize + 12f else MARGIN + 12f
            val textWidth = CONTENT_WIDTH - boxSize - 34f
            var textY = cardTop + 14f

            // Priority pill
            val (pillBg, pillFg) = when (priorityEnum) {
                Priority.High -> Color.rgb(252, 232, 231) to Color.rgb(198, 55, 50)
                Priority.Medium -> Color.rgb(254, 243, 217) to Color.rgb(174, 113, 18)
                Priority.Low -> Color.rgb(225, 245, 235) to Color.rgb(32, 122, 82)
            }
            val pillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pillFg
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val pillText = "${t("Filter by priority")}: $priorityLabel"
            val pillW = minOf(textWidth, pillPaint.measureText(pillText) + 18f)
            val pillX = if (isRtl) textLeft + textWidth - pillW else textLeft
            fillPaint.color = pillBg
            canvas.drawRoundRect(RectF(pillX, textY, pillX + pillW, textY + 20f), 10f, 10f, fillPaint)
            val pTextX = pillX + (pillW - pillPaint.measureText(pillText)).coerceAtLeast(8f) / 2f
            canvas.drawText(pillText, pTextX, textY + 13.5f, pillPaint)
            textY += 28f

            val findingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDarkColor
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val fLayout = buildStaticLayout(t(finding), findingPaint, textWidth)
            drawStaticLayoutAt(fLayout, textLeft, textY)
            textY += fLayout.height + 8f

            val scoreText = "${t("Score")}: $confidence%"
            val sLayout = buildStaticLayout(scoreText, boldBodyPaint, textWidth)
            drawStaticLayoutAt(sLayout, textLeft, textY)
            textY += sLayout.height + 6f

            // Confidence progress bar
            val barW = textWidth
            val barRect = RectF(textLeft, textY, textLeft + barW, textY + 6f)
            fillPaint.color = Color.rgb(220, 230, 232)
            canvas.drawRoundRect(barRect, 3f, 3f, fillPaint)
            val fillRatio = confidence.coerceIn(0, 100) / 100f
            val activeW = barW * fillRatio
            val fillLeft = if (isRtl) textLeft + barW - activeW else textLeft
            fillPaint.color = pillFg
            canvas.drawRoundRect(RectF(fillLeft, textY, fillLeft + activeW, textY + 6f), 3f, 3f, fillPaint)
            textY += 16f

            val mLayout = buildStaticLayout(modelLine, smallMutedPaint, textWidth)
            drawStaticLayoutAt(mLayout, textLeft, textY)

            y = cardTop + cardHeight
        }

        private fun drawXrayWithRegions(
            imagePath: String,
            stageRect: RectF,
            regions: List<SuspiciousRegion>
        ) {
            val file = File(imagePath)
            if (!file.exists()) return
            val bitmap = decodeScaledBitmap(imagePath, 512) ?: return
            try {
                val scale = minOf(
                    stageRect.width() / bitmap.width.toFloat(),
                    stageRect.height() / bitmap.height.toFloat()
                )
                val drawW = bitmap.width * scale
                val drawH = bitmap.height * scale
                val drawLeft = stageRect.left + (stageRect.width() - drawW) / 2f
                val drawTop = stageRect.top + (stageRect.height() - drawH) / 2f
                val dest = RectF(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)
                canvas.drawBitmap(bitmap, Rect(0, 0, bitmap.width, bitmap.height), dest, null)

                if (regions.isNotEmpty()) {
                    val regionFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(46, 224, 96, 76)
                        style = Paint.Style.FILL
                    }
                    val regionStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(232, 95, 74)
                        style = Paint.Style.STROKE
                        strokeWidth = 1.8f
                    }
                    val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 8f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    regions.forEachIndexed { idx, r ->
                        val left = stageRect.left + (r.x / 1000f) * stageRect.width()
                        val top = stageRect.top + (r.y / 1000f) * stageRect.height()
                        val rw = (r.width / 1000f) * stageRect.width()
                        val rh = (r.height / 1000f) * stageRect.height()
                        val box = RectF(left, top, left + rw, top + rh)
                        canvas.drawRect(box, regionFill)
                        canvas.drawRect(box, regionStroke)

                        val badgeR = 6.5f
                        val cx = left + badgeR
                        val cy = (top - badgeR - 2f).coerceAtLeast(stageRect.top + badgeR + 2f)
                        fillPaint.color = Color.rgb(232, 95, 74)
                        canvas.drawCircle(cx, cy, badgeR, fillPaint)
                        val label = "${idx + 1}"
                        val tw = badgeTextPaint.measureText(label)
                        canvas.drawText(label, cx - tw / 2f, cy + 2.8f, badgeTextPaint)
                    }
                }
            } finally {
                bitmap.recycle()
            }
        }

        private fun decodeScaledBitmap(path: String, maxDim: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        }

        private fun buildStaticLayout(text: String, paint: TextPaint, width: Float): StaticLayout {
            val wInt = width.toInt().coerceAtLeast(1)
            val alignment = if (isRtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
            val direction = if (isRtl) TextDirectionHeuristics.FIRSTSTRONG_RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, wInt)
                .setAlignment(alignment)
                .setTextDirection(direction)
                .setLineSpacing(2f, 1.05f)
                .setIncludePad(false)
                .build()
        }

        private fun drawStaticText(text: String, paint: TextPaint, left: Float, top: Float, width: Float) {
            val layout = buildStaticLayout(text, paint, width)
            drawStaticLayoutAt(layout, left, top)
        }

        private fun drawStaticLayoutAt(layout: StaticLayout, x: Float, y: Float) {
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
        }
    }
}

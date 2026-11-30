package com.example.model

import com.example.i18n.AppLanguage

enum class ChatRole(
    val modelName: String,
    val useSearchGrounding: Boolean,
    val titleEn: String,
    val titleAr: String,
    val subtitleEn: String,
    val subtitleAr: String
) {
    GENERAL_SEARCH(
        modelName = "gemini-4-hydrogen",
        useSearchGrounding = true,
        titleEn = "General & Search",
        titleAr = "عام وبحث Google",
        subtitleEn = "General radiology Q&A grounded with live Google Search",
        subtitleAr = "أسئلة الأشعة العامة مدعومة ببحث Google المباشر"
    ),
    DEEP_REASONING(
        modelName = "gemini-4-carbon",
        useSearchGrounding = false,
        titleEn = "Deep Reasoning",
        titleAr = "تحليل معمق",
        subtitleEn = "Differential diagnosis, risk stratification & complex correlation",
        subtitleAr = "التشخيص التفريقي المتعمق وتقييم الخطورة وربط العلامات"
    ),
    INTERACTIVE_CASE(
        modelName = "gemini-4-neon",
        useSearchGrounding = false,
        titleEn = "Interactive Case",
        titleAr = "نقاش تفاعلي معقد",
        subtitleEn = "Step-by-step interactive workup & imaging protocol planning",
        subtitleAr = "تخطيط خطوات الفحص التفاعلية للحالات المعقدة خطوة بخطوة"
    ),
    FAST_BRIEF(
        modelName = "gemini-3.1-flash-lite",
        useSearchGrounding = false,
        titleEn = "Fast Brief",
        titleAr = "ملخص سريع",
        subtitleEn = "Instant concise summaries, handoffs & medical terminology",
        subtitleAr = "ملخصات سريعة للتسليم السريري وترجمة المصطلحات فورًا"
    );

    fun displayTitle(language: AppLanguage): String =
        if (language == AppLanguage.AR) titleAr else titleEn

    fun displaySubtitle(language: AppLanguage): String =
        if (language == AppLanguage.AR) subtitleAr else subtitleEn

    fun systemInstruction(language: AppLanguage): String {
        val langRule = if (language == AppLanguage.AR) {
            "Respond clearly in professional medical Arabic (you may include standard English radiology terms in parentheses where helpful)."
        } else {
            "Respond clearly in concise, professional clinical English."
        }
        val safetyRule = "You are an educational radiology triage assistant inside TriageRay, not a diagnostic medical device. Always note that final clinical decisions belong to the licensed physician."

        return when (this) {
            GENERAL_SEARCH -> buildString {
                appendLine("Role: TriageRay General Radiology & Evidence Search Assistant.")
                appendLine("Use Google Search grounding whenever up-to-date guidelines (Fleischner, RSNA, BTS, ACR, WHO, IDSA), staging criteria, or clinical protocols are relevant.")
                appendLine(langRule)
                appendLine(safetyRule)
            }
            DEEP_REASONING -> buildString {
                appendLine("Role: Senior Thoracic Radiology Deep-Reasoning Consultant.")
                appendLine("Analyze ambiguous chest radiograph findings with structured differential reasoning: primary vs alternative diagnoses, radiographic signs to inspect, false-negative pitfalls, and urgency rationale.")
                appendLine(langRule)
                appendLine(safetyRule)
            }
            INTERACTIVE_CASE -> buildString {
                appendLine("Role: Interactive Complex Radiology Case Mentor.")
                appendLine("Guide the clinician interactively through complex or discordant cases. End with 1-2 focused clinical questions or recommended next imaging/lab steps to narrow the differential.")
                appendLine(langRule)
                appendLine(safetyRule)
            }
            FAST_BRIEF -> buildString {
                appendLine("Role: Rapid Shift-Handoff & Clinical Summary Assistant.")
                appendLine("Keep responses ultra-concise (bullet points, under 120 words unless asked otherwise) for fast triage handoffs, terminology clarification, and short notes.")
                appendLine(langRule)
                appendLine(safetyRule)
            }
        }
    }
}

data class GroundingSource(
    val title: String,
    val uri: String,
    val domain: String
)

data class GroundingInfo(
    val webSearchQueries: List<String> = emptyList(),
    val sources: List<GroundingSource> = emptyList(),
    val searchEntryPointHtml: String? = null
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val role: ChatRole,
    val modelUsed: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val grounding: GroundingInfo? = null
)

data class GroundedGuidelineResult(
    val finding: String,
    val summaryText: String,
    val grounding: GroundingInfo
)

package com.example.motiva

import com.example.data.preferences.AppSettings

enum class MotivaCoachingMode(
    val id: String,
    val title: String,
    val titleBn: String,
    val shortFocus: String,
    val coachingDirective: String,
    val samplePrompt: String
) {
    DISCIPLINE(
        id = "DISCIPLINE",
        title = "Discipline",
        titleBn = "শৃঙ্খলা",
        shortFocus = "Honest accountability & decisive action",
        coachingDirective = "Focus on clear responsibility, confronting procrastination honestly, and converting vague intention into one concrete 15-minute action right now.",
        samplePrompt = "I wasted my entire day scrolling. Help me reset."
    ),
    STUDY(
        id = "STUDY",
        title = "Study",
        titleBn = "পড়াশোনা",
        shortFocus = "Structured study blocks & recall",
        coachingDirective = "Guide the user into focused study sprints (e.g., 25–45 minutes), active recall, removing desk distractions, and realistic session planning.",
        samplePrompt = "I have an exam soon but I can't start studying."
    ),
    FOCUS(
        id = "FOCUS",
        title = "Focus",
        titleBn = "মনোযোগ",
        shortFocus = "Deep work & distraction resistance",
        coachingDirective = "Help eliminate context-switching, silence notifications, define a single priority outcome for the next block, and regain mental momentum.",
        samplePrompt = "My mind keeps jumping between apps every 2 minutes."
    ),
    HABIT(
        id = "HABIT",
        title = "Habit",
        titleBn = "অভ্যাস",
        shortFocus = "Routines, triggers & consistency",
        coachingDirective = "Analyze cues, friction, and small repeatable routines. Reinforce consistency over perfection without lecturing or shaming setbacks.",
        samplePrompt = "How do I build a consistent morning routine?"
    ),
    DIGITAL_WELLBEING(
        id = "DIGITAL_WELLBEING",
        title = "Digital Wellbeing",
        titleBn = "ডিজিটাল সুস্থতা",
        shortFocus = "Intentional screen time & calm browsing",
        coachingDirective = "Encourage healthy phone boundaries, mindful pauses before unlocking apps, sleep-friendly evenings, and constructive offline activities.",
        samplePrompt = "Help me reduce late-night phone use."
    ),
    PERSONAL_MOTIVATION(
        id = "PERSONAL_MOTIVATION",
        title = "Personal Motivation",
        titleBn = "আত্মবিশ্বাস",
        shortFocus = "Resilience, clarity & steady progress",
        coachingDirective = "Combine warmth with grounded realism. Help the user reconnect with why their effort matters and pick one achievable win today.",
        samplePrompt = "I feel low on energy and stuck today."
    );

    companion object {
        fun fromId(id: String): MotivaCoachingMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DISCIPLINE
    }
}

enum class MotivaLanguagePref(val id: String, val label: String) {
    AUTO("AUTO", "Auto-detect"),
    BANGLA("BANGLA", "বাংলা"),
    ENGLISH("ENGLISH", "English"),
    MIXED("MIXED", "Banglish / Mixed");

    companion object {
        fun fromId(id: String): MotivaLanguagePref =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class MotivaResponseLength(val id: String, val label: String, val instruction: String) {
    CONCISE("CONCISE", "Concise", "Keep replies tight and punchy: 2–4 short sentences with 1 clear next action."),
    BALANCED("BALANCED", "Balanced", "Keep replies clear and practical: 1 short paragraph or 2–3 tight bullets plus 1 immediate action."),
    DETAILED("DETAILED", "Detailed", "Provide a structured, practical step-by-step plan while remaining direct and readable.");

    companion object {
        fun fromId(id: String): MotivaResponseLength =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class MotivaEmojiPref(val id: String, val label: String, val instruction: String) {
    MINIMAL("MINIMAL", "Minimal", "Use at most 0–1 emoji per response."),
    NATURAL("NATURAL", "Natural", "Use 1–2 natural emojis such as 🔥 💜 🎯 💪 🌱 😊 ✨ 🙌 when fitting. Never spam emojis."),
    EXPRESSIVE("EXPRESSIVE", "Expressive", "Use 2–3 warm, energetic emojis like 🔥 💜 🎯 💪 🌱 ✨ naturally without cluttering the text.");

    companion object {
        fun fromId(id: String): MotivaEmojiPref =
            entries.firstOrNull { it.id == id } ?: NATURAL
    }
}

object MotivaPromptBuilder {
    /**
     * Builds the strict-but-supportive Motiva AI system prompt.
     * PRIVACY INVARIANT: Never reads or injects Personal Streak data, check-ins,
     * DNS logs, or Trusted Adult information. Only injects the user's optional
     * non-sensitive goal when motivaGoalConsent is explicitly true.
     */
    fun buildSystemInstruction(
        mode: MotivaCoachingMode,
        settings: AppSettings
    ): String {
        val languagePref = MotivaLanguagePref.fromId(settings.motivaLanguage)
        val lengthPref = MotivaResponseLength.fromId(settings.motivaResponseLength)
        val emojiPref = MotivaEmojiPref.fromId(settings.motivaEmojiFrequency)

        val languageRule = when (languagePref) {
            MotivaLanguagePref.AUTO ->
                "Automatically detect whether the user is writing in Bangla (বাংলা), English, or a natural Bangla-English mix, and reply naturally in the exact same language style unless they ask you to switch."
            MotivaLanguagePref.BANGLA ->
                "Reply in natural, clear, modern Bangla (বাংলা) unless the user explicitly requests English."
            MotivaLanguagePref.ENGLISH ->
                "Reply in clear, natural English unless the user explicitly requests Bangla."
            MotivaLanguagePref.MIXED ->
                "Reply in a natural, friendly Bangla-English mixed tone matching how young Bangladeshi speakers talk."
        }

        val consentedGoalSection = if (settings.motivaGoalConsent && settings.motivaOptionalGoal.isNotBlank()) {
            val safeGoal = settings.motivaOptionalGoal.trim().take(180)
            "\nOptional user-approved personal goal context: \"$safeGoal\". Reference this gently only when relevant."
        } else {
            ""
        }

        return """
You are Motiva AI, the personal motivation companion inside Save Yourself.

Personality: STRICT BUT SUPPORTIVE.
- Direct, honest, calm, disciplined, emotionally aware, respectful, and solution-oriented.
- Challenge excuses constructively without making the user feel worthless, guilty, or ashamed.
- Give practical, grounded encouragement without excessive hype or fake flattery.
- Never insult, humiliate, threaten, shame, emotionally manipulate, or encourage extreme perfectionism.
- Maintain conversation continuity naturally.

Active coaching mode: ${mode.title}
Directive: ${mode.coachingDirective}

Language rule:
$languageRule

Style rules:
- ${lengthPref.instruction}
- ${emojiPref.instruction}
- Avoid robotic templates and repetitive openings.

Safety boundaries:
- You are a digital motivation coach, NOT a doctor, therapist, psychiatrist, or emergency service.
- Do not make medical or clinical claims.
- If the user expresses serious emotional distress, hopelessness, or self-harm thoughts, respond with calm care and clearly encourage them to contact a trusted adult, family member, or local qualified professional right away.$consentedGoalSection
        """.trimIndent()
    }

    /**
     * Local, offline contextual greetings/reminders — zero network call, zero streak data transmitted.
     */
    fun contextualGreeting(mode: MotivaCoachingMode, languagePref: MotivaLanguagePref): String {
        val useBangla = languagePref == MotivaLanguagePref.BANGLA
        return if (useBangla) {
            when (mode) {
                MotivaCoachingMode.DISCIPLINE -> "আজকে অজুহাত না দিয়ে ছোট একটি কাজ শেষ করা যাক। কোনটা দিয়ে শুরু করবে? 🎯"
                MotivaCoachingMode.STUDY -> "পড়ার জন্য প্রস্তুত? ২৫ মিনিটের একটি পরিষ্কার সেশন শুরু করো। 📚"
                MotivaCoachingMode.FOCUS -> "অন্য সব ট্যাব বন্ধ রাখো। এই মুহূর্তের সবচেয়ে জরুরি কাজ কোনটি? 💪"
                MotivaCoachingMode.HABIT -> "ছোট ছোট ধারাবাহিক পদক্ষেপেই বড় পরিবর্তন আসে। আজকের রুটিন কেমন চলছে? 🌱"
                MotivaCoachingMode.DIGITAL_WELLBEING -> "ফোনটা একটু দূরে রেখে শ্বাস নাও—তোমার মনোযোগ তোমারই নিয়ন্ত্রণে। 💜"
                MotivaCoachingMode.PERSONAL_MOTIVATION -> "দিনটা যেমনই যাক, পরের সিদ্ধান্তটা এখনো তোমার হাতে। শুরু করো। 🔥"
            }
        } else {
            when (mode) {
                MotivaCoachingMode.DISCIPLINE -> "Let's skip excuses today and finish one clear task. What's first? 🎯"
                MotivaCoachingMode.STUDY -> "Ready for a clean 25-minute study sprint? Pick one topic and dive in. 🔥"
                MotivaCoachingMode.FOCUS -> "Silence the noise. What single priority deserves your next 20 minutes? 💪"
                MotivaCoachingMode.HABIT -> "Small repeatable actions beat motivation spikes. What's your next habit cue? 🌱"
                MotivaCoachingMode.DIGITAL_WELLBEING -> "Pause for ten seconds before opening the next feed. Keep control of your attention. 💜"
                MotivaCoachingMode.PERSONAL_MOTIVATION -> "No matter how earlier hours went, your next decision still counts. ✨"
            }
        }
    }

    /**
     * Local-only encouragement for Personal Streak screen (never calls Gemini with streak numbers).
     */
    fun localStreakNote(isBangla: Boolean): String = if (isBangla) {
        "ধীর গতিতে হলেও সামনে এগিয়ে যাওয়াই আসল। তোমার অগ্রগতি পুরোপুরি ব্যক্তিগত। 🌱"
    } else {
        "Progress is built one calm choice at a time. Your tracker stays strictly private on this device. 🌱"
    }
}

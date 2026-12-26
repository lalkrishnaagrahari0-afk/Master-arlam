package com.example.data.model

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    NEPALI("ne", "नेपाली");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class VoiceGender(val key: String, val labelEn: String, val labelNe: String) {
    DEFAULT("default", "System Default", "सिस्टम आवाज"),
    FEMALE("female", "Female", "महिला"),
    MALE("male", "Male", "पुरुष");

    companion object {
        fun fromKey(key: String): VoiceGender =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class RoutineCategory(
    val key: String,
    val labelEn: String,
    val labelNe: String
) {
    WAKE_UP("wake_up", "Wake Up", "बिहान उठ्ने"),
    STUDY("study", "Study", "अध्ययन"),
    REVISION("revision", "Revision", "दोहोर्‍याउने"),
    HOMEWORK("homework", "Homework", "गृहकार्य"),
    SCHOOL("school", "School", "विद्यालय"),
    MEAL("meal", "Meal & Snacks", "खाना र खाजा"),
    BREAK("break", "Break & Rest", "विश्राम"),
    PREP("prep", "Preparation", "तयारी"),
    SLEEP("sleep", "Sleep", "सुत्ने समय");

    companion object {
        fun fromKey(key: String): RoutineCategory =
            entries.firstOrNull { it.key == key } ?: STUDY
    }
}

enum class SoundPreset(
    val key: String,
    val titleEn: String,
    val titleNe: String,
    val subtitleEn: String,
    val subtitleNe: String
) {
    SOFT_MORNING(
        "soft_morning",
        "Soft Morning Dawn",
        "बिहानीको मधुर धुन",
        "Gentle Himalayan flute chimes for calm wake-ups",
        "शान्त रूपमा उठ्नको लागि मधुर बाँसुरी र घण्टी धुन"
    ),
    MOTIVATIONAL(
        "motivational",
        "Motivational Study Rise",
        "प्रेरणादायी अध्ययन धुन",
        "Bright uplifting melody to kick off study sessions",
        "पढाइ सुरु गर्न ऊर्जा र उत्साह दिने धुन"
    ),
    INSTRUMENTAL(
        "instrumental",
        "Acoustic Bell Instrumental",
        "वाद्ययन्त्र र घण्टी",
        "Clear harmonic bell progression for reminders",
        "स्पष्ट र सन्तुलित घण्टी वाद्ययन्त्र धुन"
    ),
    RELAXING_BEDTIME(
        "relaxing_bedtime",
        "Relaxing Night Lullaby",
        "रात्रिकालीन शान्त संगीत",
        "Slow deep lullaby chords for peaceful sleep",
        "गहिरो र शान्त निद्राको लागि सुमधुर धुन"
    ),
    CUSTOM(
        "custom",
        "Custom Audio File",
        "आफ्नै अडियो फाइल",
        "Play your selected music or song from device",
        "डिभाइसबाट छानिएको आफ्नै गीत वा अडियो"
    );

    companion object {
        fun fromKey(key: String): SoundPreset =
            entries.firstOrNull { it.key == key } ?: SOFT_MORNING
    }
}

enum class StudySubject(
    val key: String,
    val labelEn: String,
    val labelNe: String,
    val defaultMinutes: Int
) {
    MATHEMATICS("mathematics", "Mathematics", "गणित", 45),
    SCIENCE("science", "Science", "विज्ञान", 45),
    ENGLISH("english", "English", "अंग्रेजी", 30),
    NEPALI("nepali", "Nepali", "नेपाली", 30),
    SOCIAL_STUDIES("social_studies", "Social Studies", "सामाजिक अध्ययन", 30),
    HOMEWORK("homework", "Homework", "गृहकार्य", 45),
    REVISION("revision", "Revision", "पुनरावृत्ति (Revision)", 30);

    companion object {
        fun fromKey(key: String): StudySubject =
            entries.firstOrNull { it.key == key } ?: MATHEMATICS
    }
}

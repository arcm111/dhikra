package io.github.arcm111.dhikra.data.guide

import io.github.arcm111.dhikra.data.ArabicText

/** A step's ruling, as shown on its chip. */
enum class Ruling(val key: String) {
    FARD("fard"), RUKN("rukn"), WAJIB("wajib"), SHART("shart"), SUNNAH("sunnah"), MUSTAHAB("mustahab"), MAKRUH("makruh"), MUBTIL("mubtil");

    companion object {
        fun of(key: String?): Ruling? = entries.firstOrNull { it.key == key }
    }
}

/** Where a step is in its review: written as a draft, reviewed, or still without evidence. */
enum class StepStatus(val key: String) {
    DRAFT("draft"), REVIEWED("reviewed"), NEEDS_EVIDENCE("needs_evidence");

    companion object {
        fun of(key: String): StepStatus = entries.firstOrNull { it.key == key } ?: throw IllegalArgumentException("status $key")
    }
}

/**
 * A step's evidence: a hadith or a verse, by its [key] in evidence.json ("bukhari:159", "quran:5:6"),
 * and the phrase of it that is the evidence ([excerpt], matched without tashkeel). When [show], that
 * phrase is the words to say, shown on the step itself (copied from the source, never written).
 */
data class EvidenceRef(val key: String, val excerpt: String = "", val show: Boolean = false) {
    val isQuran: Boolean get() = key.startsWith("quran:")
}

/** A hadith or verse as bundled: its whole text and where it is from. */
data class EvidenceText(
    val key: String,
    val text: String,
    /** A hadith's collection ("bukhari"), or null for a verse. */
    val collection: String? = null,
    /** Its number in the collection (sunnah.com's), e.g. "159", "224a". */
    val number: String = "",
    val grade: String? = null,
    /** Who graded it (the Sunan's hadiths); null for Bukhari and Muslim. */
    val grader: String? = null,
    /** A verse's surah name. */
    val surah: String? = null,
    val verseKey: String? = null,
    /** Its entry on HadeethEnc.com (for the optional online explanation), when one was matched. */
    val hadeethencId: String? = null,
)

/** Another authentic form of a step (e.g. another opening supplication), with its own evidence. */
data class GuideVariant(val id: String, val text: String, val evidence: List<EvidenceRef>) {
    val shown: List<EvidenceRef> get() = evidence.filter { it.show }
}

/** A row of the prayers table: a prayer's fard rak'ahs, its regular sunnah, and how many aloud. */
data class PrayerRow(
    val id: String,
    val name: String,
    val fard: Int,
    val before: Int,
    val after: Int,
    /** The rak'ahs recited aloud (the first ones). */
    val jahr: Int,
    /** Another number of sunnah before it (Dhuhr: 4, or 2), 0 if none. */
    val beforeAlt: Int = 0,
)

data class GuideStep(
    val id: String,
    val order: Int,
    val text: String,
    val ruling: Ruling?,
    val status: StepStatus,
    val evidence: List<EvidenceRef>,
    val repeat: Int = 0,
    val variants: List<GuideVariant> = emptyList(),
    val notes: String = "",
    /** Somewhere else in the app the step points to, e.g. "qibla" (the compass). */
    val link: String? = null,
    /** Its drawing (what is done, e.g. "salah.ruku"); null: none. */
    val figure: String? = null,
) {
    /** The evidence whose words the step shows (a text cut by an aside is shown in its parts). */
    val shown: List<EvidenceRef> get() = evidence.filter { it.show }
}

data class GuideSection(
    val id: String,
    val title: String,
    val intro: String,
    val steps: List<GuideStep>,
    /** Followed step by step, one per screen (e.g. how to make wudu). */
    val walkthrough: Boolean = false,
    /** A table shown above the steps: "prayers" (rak'ahs and recitation) or "rawatib". */
    val table: String? = null,
    /** Read with the bead counter, each step to its count (the adhkar after prayer). */
    val counter: Boolean = false,
)

data class GuideTopic(val id: String, val title: String, val order: Int, val icon: String, val sectionIds: List<String>)

/** A step that answers a search, in its section. */
data class GuideHit(val section: GuideSection, val step: GuideStep)

/** The whole guide: its topics, their sections, and every hadith and verse they cite. */
class Guide(
    val topics: List<GuideTopic>,
    val sections: Map<String, GuideSection>,
    val evidence: Map<String, EvidenceText>,
    val prayers: List<PrayerRow> = emptyList(),
) {
    fun sectionsOf(topic: GuideTopic): List<GuideSection> = topic.sectionIds.mapNotNull { sections[it] }

    fun topicOf(section: GuideSection): GuideTopic? = topics.firstOrNull { section.id in it.sectionIds }

    /** Where step [stepId] is. */
    fun find(stepId: String): GuideHit? = sections.values.firstNotNullOfOrNull { s -> s.steps.firstOrNull { it.id == stepId }?.let { GuideHit(s, it) } }

    /**
     * The steps whose words have every word of [query] (compared without tashkeel or letter
     * variants): in the step, its notes, its variants, its section's title, or the words it shows.
     */
    fun search(query: String): List<GuideHit> {
        val words = ArabicText.searchKey(query).split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        return topics.flatMap { sectionsOf(it) }.flatMap { section ->
            section.steps.filter { step ->
                val haystack = ArabicText.searchKey(
                    listOfNotNull(section.title, step.text, step.notes, words(step.shown))
                        .plus(step.variants.flatMap { listOfNotNull(it.text, words(it.shown)) }).joinToString(" "),
                )
                words.all { it in haystack }
            }.map { GuideHit(section, it) }
        }
    }

    /** The words of [refs] (the shown parts of a text, in order), joined; null when there are none. */
    fun words(refs: List<EvidenceRef>): String? = refs.mapNotNull { words(it) }.takeIf { it.isNotEmpty() }?.joinToString(" ")

    /** The words [ref] points to, with their tashkeel: its excerpt cut from the text (or the whole text). */
    fun words(ref: EvidenceRef): String? {
        val text = evidence[ref.key]?.text ?: return null
        if (ref.excerpt.isBlank()) return text
        return ArabicText.locate(text, ref.excerpt)?.let { text.substring(it.first, it.last + 1) }
    }
}

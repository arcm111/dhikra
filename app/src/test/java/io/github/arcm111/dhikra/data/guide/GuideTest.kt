package io.github.arcm111.dhikra.data.guide

import io.github.arcm111.dhikra.data.ArabicText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GuideTest {

    private val dir = File("src/main/assets/guide")

    private val guide: Guide by lazy {
        val topics = GuideParser.topics(File(dir, "topics.json").readText())
        val sections = topics.flatMap { it.sectionIds }.associateWith { GuideParser.section(File(dir, "sections/$it.json").readText()) }
        Guide(topics, sections, GuideParser.evidence(File(dir, "evidence.json").readText()), GuideParser.prayers(File(dir, "rawatib.json").readText()))
    }

    @Test
    fun matchKeyDropsTashkeelPunctuationAndLetterVariants() {
        assertEquals("انما الاعمال بالنيات", ArabicText.matchKey("إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ،"))
        assertEquals("صلاه", ArabicText.matchKey("صَلاَةُ"))
        assertEquals("في الصلاه", ArabicText.matchKey("فِي ‏\"‏ الصَّلَاةِ ."))
    }

    @Test
    fun locateFindsTheExcerptWithItsTashkeel() {
        val text = "قَالَ رَسُولُ اللَّهِ ‏\"‏ إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى"
        val range = ArabicText.locate(text, "إنما الأعمال بالنيات")
        assertNotNull(range)
        assertEquals("إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ", text.substring(range!!.first, range.last + 1))
        assertNull(ArabicText.locate(text, "إنما الأعمال بالخواتيم"))
    }

    @Test
    fun everyStepFigureIsADrawingThatParses() {
        val used = guide.sections.values.flatMap { it.steps }.mapNotNull { it.figure }
        assertTrue("the prayer and wudu steps have drawings", used.size >= 30)
        used.forEach { assertNotNull("drawing $it", io.github.arcm111.dhikra.ui.guide.GuideFigures[it]) }
        io.github.arcm111.dhikra.ui.guide.GuideFigures.forEach { (name, figure) ->
            figure.groups.flatMap { it.parts }.filterIsInstance<io.github.arcm111.dhikra.ui.guide.Bone>().forEach {
                assertTrue("$name: ${it.path}", androidx.compose.ui.graphics.vector.PathParser().parsePathString(it.path).toNodes().isNotEmpty())
            }
        }
    }

    @Test
    fun parsesTheBundledGuide() {
        assertTrue(guide.topics.isNotEmpty())
        val wudu = guide.topics.first { it.id == "wudu" }
        assertEquals(6, guide.sectionsOf(wudu).size)
        val steps = guide.sections.getValue("wudu_steps")
        assertTrue(steps.walkthrough)
        val face = steps.steps.first { it.id == "wudu_steps.05" }
        assertEquals(Ruling.FARD, face.ruling)
        assertEquals(3, face.repeat)
        assertEquals(3, steps.steps.first { it.id == "wudu_steps.12" }.variants.size)
        assertEquals("صحيح", guide.evidence.getValue("bukhari:159").grade)
        assertEquals("الألباني", guide.evidence.getValue("abudawud:101").grader)
        assertEquals("5:6", guide.evidence.getValue("quran:5:6").verseKey)
    }

    /** The same checks as tools/guide/validate_content.py, on what the app bundles. */
    @Test
    fun contentIsConsistentWithItsEvidence() {
        val ids = mutableListOf<String>()
        guide.topics.forEach { ids += it.id }
        guide.topics.flatMap { guide.sectionsOf(it) }.forEach { section ->
            ids += section.id
            assertEquals(section.id, (1..section.steps.size).toList(), section.steps.map { it.order })
            section.steps.forEach { step ->
                ids += step.id
                ids += step.variants.map { it.id }
                if (step.evidence.isEmpty()) assertEquals(step.id, StepStatus.NEEDS_EVIDENCE, step.status)
                (step.evidence + step.variants.flatMap { it.evidence }).forEach { ref ->
                    val text = guide.evidence[ref.key]
                    assertNotNull("${step.id}: ${ref.key} not bundled", text)
                    if (ref.excerpt.isNotBlank()) assertNotNull("${step.id}: excerpt not in ${ref.key}", ArabicText.locate(text!!.text, ref.excerpt))
                }
            }
        }
        assertEquals(ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.toString(), ids.size, ids.toSet().size)
    }

    @Test
    fun aQuoteCutByAnAsideIsShownInItsPartsJoined() {
        // Ibn Mas'ud's tashahhud (Bukhari 831) has a sentence in its middle; the two parts are joined.
        val step = guide.find("salah_steps.21")!!.step
        assertEquals(2, step.shown.size)
        val words = ArabicText.matchKey(guide.words(step.shown)!!)
        assertTrue(words, words.startsWith("التحيات لله"))
        assertTrue(words, words.endsWith("عبده ورسوله"))
        assertTrue(words, "فانكم اذا قلتموها" !in words)
    }

    @Test
    fun theIstikharaDuaIsShownWholeWithoutTheNarratorsDoubt() {
        // Bukhari 1166: «ـ أو قال عاجل أمري وآجله ـ» twice in the dua; the three parts around it are joined.
        val step = guide.find("istikhara_how.03")!!.step
        assertEquals(3, step.shown.size)
        val words = ArabicText.matchKey(guide.words(step.shown)!!)
        assertTrue(words, words.startsWith("اللهم اني استخيرك بعلمك"))
        assertTrue(words, words.endsWith("ثم ارضني به"))
        assertTrue(words, "او قال" !in words && "ويسمي حاجته" !in words)
    }

    @Test
    fun nightPrayerAndIstikharaHaveTheirTopics() {
        val order = guide.topics.sortedBy { it.order }.map { it.id }
        assertEquals(order.indexOf("witr") + 1, order.indexOf("qiyam"))
        assertEquals(listOf("qiyam_virtue", "qiyam_how"), guide.sectionsOf(guide.topics.first { it.id == "qiyam" }).map { it.id })
        assertEquals(listOf("istikhara_how"), guide.sectionsOf(guide.topics.first { it.id == "istikhara" }).map { it.id })
        // The night-prayer opening dua ends before «أو لا إله غيرك».
        val opening = ArabicText.matchKey(guide.words(guide.find("qiyam_how.06")!!.step.shown)!!)
        assertTrue(opening, opening.startsWith("اللهم لك الحمد") && opening.endsWith("لا اله الا انت"))
        assertEquals(2, guide.find("qiyam_how.09")!!.step.variants.size)
    }

    @Test
    fun thePrayersTableHasTheTwelveRawatib() {
        assertEquals(listOf("fajr", "dhuhr", "asr", "maghrib", "isha"), guide.prayers.map { it.id })
        assertEquals(12, guide.prayers.sumOf { it.before + it.after })
        assertEquals(17, guide.prayers.sumOf { it.fard })
        val dhuhr = guide.prayers.first { it.id == "dhuhr" }
        assertEquals(4, dhuhr.before)
        assertEquals(2, dhuhr.beforeAlt)
        assertEquals("prayers", guide.sections.getValue("five_prayers_rakahs").table)
        assertEquals("rawatib", guide.sections.getValue("rawatib_list").table)
    }

    @Test
    fun pillarsAndTheQiblaLink() {
        assertEquals(Ruling.RUKN, guide.find("salah_arkan.02")!!.step.ruling)
        assertEquals("qibla", guide.find("salah_conditions.05")!!.step.link)
    }

    @Test
    fun theAdhkarAfterPrayerCountTheirWordsFromTheSource() {
        val section = guide.sections.getValue("after_salah_adhkar")
        assertTrue(section.counter)
        val tasbih = section.steps.first { it.id == "after_salah_adhkar.05" }
        assertEquals(33, tasbih.repeat)
        assertEquals("سبحان الله", ArabicText.matchKey(guide.words(tasbih.shown)!!))
        assertEquals(4, tasbih.variants.size)
        val istighfar = section.steps.first { it.id == "after_salah_adhkar.01" }
        assertEquals(3, istighfar.repeat)
        assertEquals("استغفر الله", ArabicText.matchKey(guide.words(istighfar.shown)!!))
        // Completing the hundred: the dhikr only, not «تمام المائة».
        val tahlil = ArabicText.matchKey(guide.words(section.steps.first { it.id == "after_salah_adhkar.08" }.shown)!!)
        assertTrue(tahlil, tahlil.startsWith("لا اله الا الله وحده") && "تمام" !in tahlil)
    }

    @Test
    fun hadithsCarryTheirHadeethEncLinks() {
        assertEquals("10947", guide.evidence.getValue("muslim:591").hadeethencId)
        assertNull(guide.evidence.getValue("quran:5:6").hadeethencId)
    }

    @Test
    fun parsesAHadeethEncEntryAsPublished() {
        val json = """{"id":"10947","title":"اللهم أنت السلام","hadeeth":"عن ثوبان…","attribution":"رواه مسلم","grade":"صحيح",
            "explanation":"كان النبي…","hints":["استحباب الاستغفار"],"words_meanings":[{"word":"تباركت","meaning":"تعاظمت"}],
            "reference":"صحيح مسلم (591)."}"""
        val e = HadeethEnc.parse(json)
        assertEquals("10947", e.id)
        assertEquals("رواه مسلم", e.attribution)
        assertEquals(listOf("استحباب الاستغفار"), e.hints)
        assertEquals(listOf("تباركت" to "تعاظمت"), e.wordsMeanings)
        assertEquals("صحيح مسلم (591).", e.reference)
    }

    @Test
    fun searchIgnoresTashkeelAndLetterVariants() {
        val hits = guide.search("الكعبين").map { it.step.id }
        assertTrue(hits.toString(), "wudu_steps.09" in hits)
        // أ/ا and ة/ه, with tashkeel typed in.
        assertTrue(guide.search("الْمَسح علي الخفين").isNotEmpty() || guide.search("المسح على الخفين").isNotEmpty())
        assertTrue(guide.search("لحم الابل").any { it.step.id == "wudu_nawaqid.04" })
        assertTrue(guide.search("   ").isEmpty())
    }

    @Test
    fun shownWordsAreCutFromTheSourceWithTashkeel() {
        val step = guide.find("wudu_adhkar.02")!!.step
        val words = guide.words(step.shown)!!
        assertTrue(words, words.startsWith("أَشْهَدُ"))
        assertEquals(ArabicText.matchKey("أشهد أن لا إله إلا الله وأن محمدا عبد الله ورسوله"), ArabicText.matchKey(words))
    }
}

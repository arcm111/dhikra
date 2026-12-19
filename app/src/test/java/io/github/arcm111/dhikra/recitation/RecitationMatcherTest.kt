package io.github.arcm111.dhikra.recitation

import io.github.arcm111.dhikra.data.Quran
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecitationMatcherTest {

    private val matcher = RecitationMatcher(index)

    /** What is recognised of the words of [ayat], said at [pace] words a second with a share of [wrong] letters, window by window. */
    private fun windows(ayat: List<IndexedAyah>, wrong: Float, seed: Int, pace: Float = 1.2f): List<Pair<IndexedAyah, String>> {
        val random = Random(seed)
        val words = ayat.flatMap { a -> QuranIndex.spokenWords(a.text).map { a to it } }
        return generateSequence(3f) { it + 1.5f }.takeWhile { it * pace <= words.size + 1 }.map { t ->
            val end = (t * pace).toInt().coerceIn(1, words.size)
            val heard = words.subList((end - 10 * pace).toInt().coerceAtLeast(0), end)
            heard.last().first to heard.joinToString(" ") { it.second }.map { if (it.isLetter() && random.nextFloat() < wrong) LETTERS.random(random) else it }.joinToString("")
        }.toList()
    }

    private fun serial(s: Int, a: Int) = (1 until s).sumOf { Quran.ayahCount(it) } + maxOf(a, 1)

    @Test
    fun index_holdsTheWholeQuran() {
        assertEquals(Quran.AYAH_COUNT + 112, ayat.size)
        assertEquals(RecitedPlace(1, 1, 1), index.place(0))
        assertEquals(RecitedPlace(114, 6, 3), index.place(index.size - 1))
        // The signs written as words of their own are not words.
        assertEquals(listOf("إِنَّ", "ٱلصَّفَا"), QuranIndex.spokenWords("۞ إِنَّ ٱلصَّفَا ۖ"))
    }

    /** Real recitations (19 reciters), as the model wrote them: "scene, second, surah:ayah, last 10 s, last 16 s". */
    @Test
    fun realRecitations_areFoundAndFollowed() {
        var inTime = 0
        var windows = 0
        var right = 0
        val scenes = lines("recitations").groupBy { it[0] }
        scenes.forEach { (name, rows) ->
            matcher.reset()
            var first = Float.MAX_VALUE
            rows.forEach { (_, at, said, last10, last16) ->
                val place = matcher.hear(if (matcher.place == null) last16 else last10) ?: return@forEach
                if (first == Float.MAX_VALUE) first = at.toFloat()
                val (sura, ayah) = said.split(':').map(String::toInt)
                val off = serial(sura, ayah) - serial(place.sura, place.ayah)
                assertTrue("$name at $at s: $place, not $said", off in -1..2)
                windows++
                if (off in 0..1) right++
            }
            if (first <= 15f) inTime++
        }
        assertTrue("$inTime of ${scenes.size} found within 15 s", inTime >= 35)
        assertTrue("$right of $windows right", right >= windows * 0.99)
    }

    /** Whole surahs from their start (36 reciters): seeking refuge, the basmala, then the surah. "reciter, second, surah, last 10 s, last 16 s". */
    @Test
    fun surahsFromTheirStart_areNotTakenForAnother() {
        val wrong = ArrayList<String>()
        val late = ArrayList<String>()
        lines("openings").groupBy { it[0] + " " + it[2] }.forEach { (name, rows) ->
            matcher.reset()
            var first = Float.MAX_VALUE
            rows.forEach { (_, at, sura, last10, last16) ->
                val place = matcher.hear(if (matcher.place == null) last16 else last10) ?: return@forEach
                if (first == Float.MAX_VALUE) first = at.toFloat()
                // A short one is over by then: on to what the file goes on with.
                if (place.sura != sura.toInt()) wrong += "$name at $at: $place"
            }
            if (first > 30f) late += "$name $first: ${rows.filterIndexed { i, _ -> i % 4 == 0 }.map { it[4] }}"
        }
        println(late.joinToString("\n"))
        assertTrue("$wrong", wrong.isEmpty())
        assertTrue("$late", late.size <= 3)
    }

    @Test
    fun seekingRefuge_isNotAnAyah_evenAfterAnotherSurah() {
        fun start() {
            repeat(4) { matcher.hear("اعوذ بالله من الشيطن الرجيم") }
            repeat(4) { matcher.hear("اعوذ بالله من الشيطن الرجيم بسم الله الرحمن الرحيم") }
            matcher.hear("الرحمن الرحيمعم يتساء")
            repeat(2) { matcher.hear("عم يتساءلون") }
        }
        start()
        assertNull(matcher.place)
        repeat(2) { matcher.hear("تبرك الذي بيده الملك وهو علي كل شيء قدير") }
        assertEquals(67, matcher.place?.sura)
        start()
        assertEquals(67, matcher.place?.sura)
        repeat(2) { matcher.hear("عم يتساءلون عن النبا العظيم") }
        assertEquals(78, matcher.place?.sura)
        // The ayah about it is still found, once it says more.
        matcher.reset()
        repeat(2) { matcher.hear("فاذا قرات القرءان فاستعذ بالله من الشيطن الرجيم") }
        assertEquals(16, matcher.place?.sura)
    }

    @Test
    fun otherSounds_areNotTakenForTheQuran() {
        lines("other").groupBy { it[0] }.forEach { (name, rows) ->
            matcher.reset()
            rows.forEach { assertNull("$name at ${it[1]}", matcher.hear(it[2])) }
        }
        matcher.reset()
        listOf(
            "ذهب الولد الى المدرسة في الصباح مع صديقه ثم عاد الى البيت بعد الظهر",
            "اعلنت وزارة الصحة اليوم عن افتتاح مستشفى جديد في العاصمة يضم مئتي سرير",
            "اللهم انت ربي لا اله الا انت خلقتني وانا عبدك وانا على عهدك ووعدك ما استطعت",
        ).forEach { text -> repeat(3) { assertNull(text, matcher.hear(text)) } }
        assertTrue(matcher.misses > 0)
    }

    @Test
    fun passagesWithWrongLetters_areFound() {
        val random = Random(3)
        var found = 0
        repeat(60) { n ->
            matcher.reset()
            val start = random.nextInt(ayat.size - 30)
            val said = ayat.subList(start, start + 12)
            val last = windows(said, wrong = if (n % 2 == 0) 0.1f else 0.18f, seed = n).take(25).onEach { (ayah, text) ->
                val place = matcher.hear(text) ?: return@onEach
                val off = ayat.indexOf(ayah) - ayat.indexOfFirst { it.sura == place.sura && it.ayah == place.ayah }
                assertTrue("from ${said[0].sura}:${said[0].ayah}, at ${ayah.sura}:${ayah.ayah}: $place", off in -2..3)
            }
            if (last.isNotEmpty() && matcher.place != null) found++
        }
        assertTrue("$found of 60", found >= 57)
    }

    @Test
    fun phrasesOfSeveralPlaces_waitForMore() {
        repeat(4) { assertNull(matcher.hear("فباي ءالاء ربكما تكذبان")) }
        repeat(4) { assertNull(matcher.hear("بسم الله الرحمن الرحيم")) }
        repeat(4) { assertNull(matcher.hear("ان ربكم الله الذي خلق السموت والارض في سته ايام")) }
        // «وهو العزيز الحكيم» and its like, heard so often.
        repeat(4) { assertNull(matcher.hear("ان الله علي كل شيء قدير")) }
    }

    @Test
    fun goingBack_pauses_andTheNextSurah() {
        val ikhlas = "قل هو الله احد الله الصمد لم يلد ولم يولد"
        matcher.hear(ikhlas)
        assertEquals(RecitedPlace(112, 3, 4), matcher.hear(ikhlas))
        // A pause, or a moment not understood: where it was.
        assertEquals(RecitedPlace(112, 3, 4), matcher.hear(""))
        assertEquals(RecitedPlace(112, 3, 4), matcher.hear("ن لل"))
        // Said again from the start.
        assertEquals(1, matcher.hear("قل هو الله احد")?.ayah)
        assertEquals(2, matcher.hear("قل هو الله احد الله الصمد")?.ayah)
        // On to the next surah, through its basmala.
        assertEquals(4, matcher.hear("لم يلد ولم يولد ولم يكن له كفوا احد")?.ayah)
        assertEquals(RecitedPlace(113, 0, 4), matcher.hear("له كفوا احد بسم الله الرحمن الرحيم"))
        assertEquals(RecitedPlace(113, 1, 4), matcher.hear("بسم الله الرحمن الرحيم قل اعوذ برب الفلق"))
    }

    @Test
    fun anotherSurahChosen_isFoundAnew() {
        repeat(2) { matcher.hear("سبح اسم ربك الاعلي الذي خلق فسوي والذي قدر فهدي") }
        assertEquals(87, matcher.place?.sura)
        repeat(3) { matcher.hear("واذكر في الكتب مريم اذ انتبذت من اهلها مكانا شرقيا") }
        assertEquals(RecitedPlace(19, 16, 10), matcher.place)
    }

    @Test
    fun aFewLetters_doNotLeadToTheNextSurah() {
        val matcher = RecitationMatcher(index)
        matcher.hear("قل هو الله احد الله الصمد لم يلد ولم يولد ولم يكن له كفوا احد")
        assertEquals(112, matcher.place?.sura)
        // Heard on the phone, as an-Naba' was begun after it: near enough to the basmala's letters.
        matcher.hear("الله الفح")
        assertEquals(112, matcher.place?.sura)
        matcher.hear("كفوا احد بسم الله الرحمن الرحيم قل اعوذ")
        assertEquals(113, matcher.place?.sura)
    }

    @Test
    fun stereoThatCancelsOut_isTakenFromOneSide() {
        val window = StereoWindow(100)
        window.add(ShortArray(300) { if (it % 2 == 0) 8000 else -7900 }, 300)
        assertEquals(100, window.last(500).samples.size)
        assertTrue(window.last(50).samples.all { it > 0.2f })
        // The same on both sides: mixed. The oldest samples are gone.
        window.add(ShortArray(200) { 3277 }, 200)
        assertTrue(window.last(100).samples.all { it in 0.099f..0.101f })
        assertEquals(0.1f, window.peak(100), 0.001f)
        window.add(ShortArray(40), 40)
        assertEquals(0f, window.peak(20), 0f)
        assertNotNull(window.last(0))
    }

    private fun lines(name: String) =
        javaClass.getResourceAsStream("/recitation/$name.tsv")!!.bufferedReader().readLines().map { it.split('\t') }

    internal companion object {
        const val LETTERS = "ابتثجحخدذرزسشصضطظعغفقكلمنهوي"

        val index by lazy { QuranIndex(ayat) }

        /** As the service gives them from the database, here from the text it is built from. */
        val ayat: List<IndexedAyah> by lazy {
            val file = listOf(File("data/quran-uthmani.sql"), File("../data/quran-uthmani.sql")).first { it.exists() }
            val row = Regex("""^\(\d+, (\d+), (\d+), '(.*)'\)[,;]""")
            file.readLines().mapNotNull { row.find(it) }.flatMap { found ->
                val (sura, ayah, text) = found.destructured
                val s = sura.toInt()
                val a = ayah.toInt()
                if (a == 1 && s != 1 && s != 9) listOf(IndexedAyah(s, 0, Quran.BASMALA), IndexedAyah(s, 1, Quran.withoutBasmala(text)))
                else listOf(IndexedAyah(s, a, text))
            }
        }
    }
}

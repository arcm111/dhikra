package io.github.arcm111.dhikra.recitation

import android.content.Context
import io.github.arcm111.dhikra.data.Quran
import io.github.arcm111.dhikra.data.QuranWird
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.launch

/** The ayat a recitation has gone through, told from the places it is heard at one after the other. */
internal class RecitedAyat {
    private var last: RecitedPlace? = null

    /**
     * The recitation now at [place]: the surah and ayat finished since the place before — the one it
     * was at, once it has gone on to the next (or to the next surah). None when it is elsewhere: another
     * place was turned to.
     */
    fun at(place: RecitedPlace): Pair<Int, IntRange>? {
        val before = last
        last = place
        if (before == null) return null
        val from = before.ayah.coerceAtLeast(1)
        return when {
            place.sura == before.sura && place.ayah - before.ayah in 1..STEP -> (from..place.ayah - 1).takeIf { !it.isEmpty() }?.let { place.sura to it }
            place.sura == before.sura + 1 && place.ayah <= 1 && Quran.ayahCount(before.sura) - before.ayah < STEP ->
                before.sura to from..Quran.ayahCount(before.sura)
            else -> null
        }
    }

    /** The recitation over: a surah's last ayah, with none after it to tell it was finished. */
    fun end(): Pair<Int, IntRange>? =
        last?.takeIf { it.ayah == Quran.ayahCount(it.sura) }?.let { it.sura to it.ayah..it.ayah }.also { last = null }

    private companion object {
        /** Short ayat may go by between two places heard. */
        const val STEP = 3
    }
}

/** Counts the ayat of the recitation just begun in the day's reading ([QuranWird]), until it ends. */
internal object RecitationReading {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun follow(context: Context) {
        val app = context.applicationContext
        scope.launch {
            val ayat = RecitedAyat()
            fun count(read: Pair<Int, IntRange>?) = read?.let { (sura, range) -> QuranWird.read(app, sura, range) }
            Recitation.state.transformWhile { emit(it); it.on }.collect { now ->
                if (now.status == RecitationStatus.FOLLOWING && now.place != null) count(ayat.at(now.place))
            }
            count(ayat.end())
        }
    }
}

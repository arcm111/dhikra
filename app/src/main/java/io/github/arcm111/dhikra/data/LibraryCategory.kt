package io.github.arcm111.dhikra.data

/**
 * What a text of a collection is about: a part of its tab in the library. A text has one at most, of
 * its own collection ([type]): the app's own texts theirs here ([BUILT_IN]), the user's the one they
 * chose ([LibraryEntry.category]). When a text is read (morning, before sleep...) is for the
 * program's sections to say. In the order they are listed.
 */
enum class LibraryCategory(val key: String, val type: ItemType) {
    TASBIH("tasbih", ItemType.DHIKR),
    HAMD("hamd", ItemType.DHIKR),
    TAHLIL("tahlil", ItemType.DHIKR),
    ISTIGHFAR("istighfar", ItemType.DHIKR),
    SALAWAT("salawat", ItemType.DHIKR),
    CONTENTMENT("contentment", ItemType.DHIKR),

    REPENTANCE("repentance", ItemType.DUA),
    PRAISE("praise", ItemType.DUA),
    DAY_AND_NIGHT("day_and_night", ItemType.DUA),
    REFUGE("refuge", ItemType.DUA),
    ASKING("asking", ItemType.DUA),
    SLEEP("sleep", ItemType.DUA),

    QURAN_PROTECTION("quran_protection", ItemType.QURAN),
    QURAN_SLEEP("quran_sleep", ItemType.QURAN),
    QURAN_DUA("quran_dua", ItemType.QURAN);

    companion object {
        fun of(type: ItemType): List<LibraryCategory> = entries.filter { it.type == type }

        fun fromKey(key: String, type: ItemType): LibraryCategory? = entries.firstOrNull { it.key == key && it.type == type }

        /** The app's own texts, by id. */
        private val BUILT_IN: Map<String, LibraryCategory> = mapOf(
            TASBIH to "tasbih subhanallah_wabihamdihi adhkar_adada_khalqih subhan_malik_quddus takbir",
            HAMD to "tahmid me_1 hisn_15 hisn_146",
            TAHLIL to "tahlil_wahdahu tahlil_taarra tahlil_yuhyi hisn_85 adhkar_baad_salam",
            ISTIGHFAR to "istighfar me_33",
            SALAWAT to "me_29",
            CONTENTMENT to "adhkar_bismillah_la_yadurr adhkar_raditu",
            REPENTANCE to "adhkar_sayyid_istighfar hisn_237",
            PRAISE to "dua_shukr masaa_ma_asbaha_bi hisn_49 hisn_318 hisn_341",
            DAY_AND_NIGHT to "sabah_asbahna_mulk masaa_asbahna_mulk sabah_ushhiduk masaa_ushhiduk sabah_bika_asbahna " +
                "masaa_bika_asbahna sabah_fitrat_al_islam masaa_fitrat_al_islam",
            REFUGE to "dua_hasbi dua_alim_ghayb adhkar_kalimat_tammat me_16 hisn_158 dua_qini",
            ASKING to "dua_ilm_nafi adhkar_afw_afiya adhkar_ya_hayy hisn_157 hisn_76 sabah_khayr_hadha_alyawm masaa_khayr_hadha_alyawm",
            SLEEP to "dua_bismika_amutu dua_bismika_rabbi hisn_141 hisn_145 hisn_149",
            QURAN_PROTECTION to "ayat_al_kursi al_ikhlas al_falaq an_nas 2da8f77b3cc3",
            QURAN_SLEEP to "q_32_1_30 q_67_1_30",
            QURAN_DUA to "q_3_190_200 q_46_15_w22",
        ).flatMap { (category, ids) -> ids.split(' ').map { it to category } }.toMap()

        internal fun builtIn(entryId: String): LibraryCategory? = BUILT_IN[entryId]
    }
}

/** What the text is about: as chosen, or as the app's own texts have it; null when not said. */
val LibraryEntry.shownCategory: LibraryCategory?
    get() = LibraryCategory.fromKey(category, type) ?: LibraryCategory.builtIn(id)?.takeIf { it.type == type }

/**
 * What the item [ref] ([Favourites]) is about: a text's own category; a group's, the one most of its
 * texts have (the first of them, when several do).
 */
fun Library.categoryOf(ref: String): LibraryCategory? {
    val id = ref.substringAfter(':')
    if (!ref.startsWith("group:")) return entry(id)?.shownCategory
    val categories = group(id)?.items.orEmpty().mapNotNull { entry(it.entryId)?.shownCategory }
    return categories.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
}

/** Items about the same thing, one after the other: a part of a list; those that do not say come last (null). */
data class CategoryPart<T>(val category: LibraryCategory?, val items: List<T>)

fun <T> List<T>.byCategory(categoryOf: (T) -> LibraryCategory?): List<CategoryPart<T>> =
    groupBy(categoryOf).map { (category, items) -> CategoryPart(category, items) }
        .sortedBy { it.category?.ordinal ?: Int.MAX_VALUE }

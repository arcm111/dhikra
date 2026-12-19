package io.github.arcm111.dhikra.data.guide

import org.json.JSONArray
import org.json.JSONObject

/** Reads the guide's JSON (assets/guide): topics.json, sections/<id>.json and evidence.json. */
object GuideParser {

    fun topics(json: String): List<GuideTopic> {
        val array = JSONObject(json).getJSONArray("topics")
        return List(array.length()) { i ->
            val o = array.getJSONObject(i)
            GuideTopic(
                id = o.getString("id"),
                title = o.getString("title_ar"),
                order = o.getInt("order"),
                icon = o.optString("icon"),
                sectionIds = o.getJSONArray("sections").strings(),
            )
        }.sortedBy { it.order }
    }

    fun section(json: String): GuideSection {
        val o = JSONObject(json)
        val steps = o.getJSONArray("steps")
        return GuideSection(
            id = o.getString("id"),
            title = o.getString("title_ar"),
            intro = o.optString("intro_ar"),
            walkthrough = o.optBoolean("walkthrough"),
            table = o.optString("table").ifEmpty { null },
            counter = o.optBoolean("counter"),
            steps = List(steps.length()) { step(steps.getJSONObject(it)) }.sortedBy { it.order },
        )
    }

    private fun step(o: JSONObject): GuideStep {
        val variants = o.optJSONArray("variants") ?: JSONArray()
        return GuideStep(
            id = o.getString("id"),
            order = o.getInt("order"),
            text = o.getString("text_ar"),
            ruling = if (o.isNull("ruling")) null else Ruling.of(o.optString("ruling")),
            status = StepStatus.of(o.getString("status")),
            repeat = o.optInt("repeat", 0),
            notes = o.optString("notes_ar"),
            link = o.optString("link").ifEmpty { null },
            figure = o.optString("figure").ifEmpty { null },
            evidence = refs(o.optJSONArray("evidence")),
            variants = List(variants.length()) { i ->
                val v = variants.getJSONObject(i)
                GuideVariant(v.getString("id"), v.getString("text_ar"), refs(v.optJSONArray("evidence")))
            },
        )
    }

    private fun refs(array: JSONArray?): List<EvidenceRef> = if (array == null) emptyList() else List(array.length()) { i ->
        val e = array.getJSONObject(i)
        val key = when (e.getString("type")) {
            "quran" -> "quran:" + e.getString("verse_key")
            else -> e.getString("sunnah_ref")
        }
        EvidenceRef(key, e.optString("excerpt_ar"), e.optBoolean("show"))
    }

    fun evidence(json: String): Map<String, EvidenceText> {
        val items = JSONObject(json).getJSONObject("evidence")
        return items.keys().asSequence().associateWith { key ->
            val o = items.getJSONObject(key)
            EvidenceText(
                key = key,
                text = o.getString("text_ar"),
                collection = o.optString("collection").ifEmpty { null },
                number = o.optString("number"),
                grade = o.optString("grade_ar").ifEmpty { null },
                grader = o.optString("grader_ar").ifEmpty { null },
                surah = o.optString("surah_ar").ifEmpty { null },
                verseKey = o.optString("verse_key").ifEmpty { null },
                hadeethencId = o.optString("hadeethenc_id").ifEmpty { null },
            )
        }
    }

    /** rawatib.json: the five prayers' rak'ahs, their regular sunnah and recitation aloud. */
    fun prayers(json: String): List<PrayerRow> {
        val array = JSONObject(json).getJSONArray("prayers")
        return List(array.length()) { i ->
            val o = array.getJSONObject(i)
            PrayerRow(
                id = o.getString("id"),
                name = o.getString("name_ar"),
                fard = o.getInt("fard"),
                before = o.getInt("before"),
                after = o.getInt("after"),
                jahr = o.getInt("jahr"),
                beforeAlt = o.optInt("before_alt", 0),
            )
        }
    }

    private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }
}

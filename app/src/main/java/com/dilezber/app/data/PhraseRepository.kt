package com.dilezber.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class PhraseRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("dil_ezber_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LEARNED_IDS = "learned_ids"
        private const val KEY_FAVORITE_IDS = "favorite_ids"
        private const val KEY_CUSTOM_PHRASES = "custom_phrases_json"
        private const val KEY_CURRENT_PHRASE_ID = "current_phrase_id"
        private const val KEY_NOTIFICATION_ENABLED = "notification_enabled"
        private const val KEY_INTERVAL_MINUTES = "interval_minutes"
        private const val KEY_START_HOUR = "start_hour"
        private const val KEY_END_HOUR = "end_hour"
        private const val KEY_HIDE_LEARNED_IN_NOTIF = "hide_learned_in_notif"
        private const val KEY_ENABLED_CATEGORIES = "enabled_categories"
    }

    fun getAllPhrases(): List<Phrase> {
        val builtIn = loadBuiltInPhrases()
        val custom = loadCustomPhrases()
        return custom + builtIn
    }

    private fun loadBuiltInPhrases(): List<Phrase> {
        return try {
            val jsonStr = context.assets.open("phrases.json").bufferedReader().use { it.readText() }
            parsePhrasesJson(jsonStr, isCustom = false)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun loadCustomPhrases(): List<Phrase> {
        val jsonStr = prefs.getString(KEY_CUSTOM_PHRASES, null) ?: return emptyList()
        return try {
            parsePhrasesJson(jsonStr, isCustom = true)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parsePhrasesJson(jsonStr: String, isCustom: Boolean): List<Phrase> {
        val array = JSONArray(jsonStr)
        val result = ArrayList<Phrase>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            result.add(
                Phrase(
                    id = obj.getString("id"),
                    english = obj.getString("english"),
                    turkish = obj.getString("turkish"),
                    pronunciation = obj.optString("pronunciation", ""),
                    exampleEn = obj.optString("exampleEn", ""),
                    exampleTr = obj.optString("exampleTr", ""),
                    category = Category.fromString(obj.optString("category", "PHRASE")),
                    level = obj.optString("level", "B1"),
                    isCustom = isCustom
                )
            )
        }
        return result
    }

    fun addCustomPhrase(
        english: String,
        turkish: String,
        pronunciation: String,
        exampleEn: String,
        exampleTr: String,
        category: Category
    ): Phrase {
        val phrase = Phrase(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            english = english.trim(),
            turkish = turkish.trim(),
            pronunciation = pronunciation.trim(),
            exampleEn = exampleEn.trim(),
            exampleTr = exampleTr.trim(),
            category = category,
            level = "Özel",
            isCustom = true
        )
        val existing = loadCustomPhrases().toMutableList()
        existing.add(0, phrase)
        saveCustomPhrases(existing)
        return phrase
    }

    fun deleteCustomPhrase(id: String) {
        val updated = loadCustomPhrases().filterNot { it.id == id }
        saveCustomPhrases(updated)
    }

    private fun saveCustomPhrases(phrases: List<Phrase>) {
        val array = JSONArray()
        phrases.forEach { p ->
            val obj = JSONObject().apply {
                put("id", p.id)
                put("english", p.english)
                put("turkish", p.turkish)
                put("pronunciation", p.pronunciation)
                put("exampleEn", p.exampleEn)
                put("exampleTr", p.exampleTr)
                put("category", p.category.name)
                put("level", p.level)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_PHRASES, array.toString()).apply()
    }

    fun getLearnedIds(): Set<String> =
        prefs.getStringSet(KEY_LEARNED_IDS, emptySet())?.toSet() ?: emptySet()

    fun isLearned(id: String): Boolean = getLearnedIds().contains(id)

    fun toggleLearned(id: String): Boolean {
        val current = getLearnedIds().toMutableSet()
        val nowLearned = if (current.contains(id)) {
            current.remove(id)
            false
        } else {
            current.add(id)
            true
        }
        prefs.edit().putStringSet(KEY_LEARNED_IDS, current).apply()
        return nowLearned
    }

    fun markLearned(id: String) {
        val current = getLearnedIds().toMutableSet()
        current.add(id)
        prefs.edit().putStringSet(KEY_LEARNED_IDS, current).apply()
    }

    fun getFavoriteIds(): Set<String> =
        prefs.getStringSet(KEY_FAVORITE_IDS, emptySet())?.toSet() ?: emptySet()

    fun isFavorite(id: String): Boolean = getFavoriteIds().contains(id)

    fun toggleFavorite(id: String): Boolean {
        val current = getFavoriteIds().toMutableSet()
        val nowFav = if (current.contains(id)) {
            current.remove(id)
            false
        } else {
            current.add(id)
            true
        }
        prefs.edit().putStringSet(KEY_FAVORITE_IDS, current).apply()
        return nowFav
    }

    fun getCurrentPhrase(): Phrase {
        val all = getAllPhrases()
        val savedId = prefs.getString(KEY_CURRENT_PHRASE_ID, null)
        return all.firstOrNull { it.id == savedId } ?: pickRandomPhrase()
    }

    fun setCurrentPhraseId(id: String) {
        prefs.edit().putString(KEY_CURRENT_PHRASE_ID, id).apply()
    }

    fun pickRandomPhrase(excludeId: String? = null): Phrase {
        val all = getAllPhrases()
        if (all.isEmpty()) {
            return Phrase(
                id = "fallback",
                english = "Practice makes perfect.",
                turkish = "Pratik mükemmelleştirir.",
                pronunciation = "/ˈpræktɪs meɪks ˈpɜːfɪkt/",
                exampleEn = "Keep using DilEzber every day—practice makes perfect!",
                exampleTr = "Her gün DilEzber kullanmaya devam et—pratik mükemmelleştirir!",
                category = Category.PHRASE
            )
        }

        val enabledCats = getEnabledCategories()
        val learnedIds = getLearnedIds()
        val hideLearned = isHideLearnedInNotif()

        var pool = all.filter { it.category in enabledCats }
        if (hideLearned) {
            val unlearned = pool.filterNot { it.id in learnedIds }
            if (unlearned.isNotEmpty()) {
                pool = unlearned
            }
        }
        if (pool.isEmpty()) pool = all

        val withoutCurrent = if (excludeId != null && pool.size > 1) {
            pool.filterNot { it.id == excludeId }
        } else {
            pool
        }

        val chosen = withoutCurrent.random()
        setCurrentPhraseId(chosen.id)
        return chosen
    }

    fun isNotificationEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATION_ENABLED, false)

    fun setNotificationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATION_ENABLED, enabled).apply()
    }

    fun getIntervalMinutes(): Long = prefs.getLong(KEY_INTERVAL_MINUTES, 60L)

    fun setIntervalMinutes(minutes: Long) {
        prefs.edit().putLong(KEY_INTERVAL_MINUTES, minutes).apply()
    }

    fun getStartHour(): Int = prefs.getInt(KEY_START_HOUR, 8)

    fun setStartHour(hour: Int) {
        prefs.edit().putInt(KEY_START_HOUR, hour.coerceIn(0, 23)).apply()
    }

    fun getEndHour(): Int = prefs.getInt(KEY_END_HOUR, 23)

    fun setEndHour(hour: Int) {
        prefs.edit().putInt(KEY_END_HOUR, hour.coerceIn(0, 23)).apply()
    }

    fun isHideLearnedInNotif(): Boolean = prefs.getBoolean(KEY_HIDE_LEARNED_IN_NOTIF, true)

    fun setHideLearnedInNotif(hide: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_LEARNED_IN_NOTIF, hide).apply()
    }

    fun getEnabledCategories(): Set<Category> {
        val raw = prefs.getStringSet(KEY_ENABLED_CATEGORIES, null)
            ?: return Category.entries.toSet()
        val parsed = raw.mapNotNull { name ->
            Category.entries.firstOrNull { it.name == name }
        }.toSet()
        return parsed.ifEmpty { Category.entries.toSet() }
    }

    fun setEnabledCategories(categories: Set<Category>) {
        val safe = categories.ifEmpty { Category.entries.toSet() }
        prefs.edit().putStringSet(KEY_ENABLED_CATEGORIES, safe.map { it.name }.toSet()).apply()
    }
}

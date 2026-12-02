package com.dilezber.app.data

enum class Category(val trLabel: String, val emoji: String) {
    PHRASE("Kalıp", "💬"),
    IDIOM("Deyim", "🎭"),
    VERB("Fiil", "⚡"),
    NOUN("İsim", "📦"),
    SENTENCE("Günlük Cümle", "🗣️");

    companion object {
        fun fromString(value: String): Category {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PHRASE
        }
    }
}

data class Phrase(
    val id: String,
    val english: String,
    val turkish: String,
    val pronunciation: String,
    val exampleEn: String,
    val exampleTr: String,
    val category: Category,
    val level: String = "B1",
    val isCustom: Boolean = false
)

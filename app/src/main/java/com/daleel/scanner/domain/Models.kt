package com.daleel.scanner.domain

import kotlinx.serialization.Serializable

@Serializable
enum class ProductKind { FOOD, COSMETIC }

enum class Level { EXCELLENT, GOOD, POOR, BAD;

    companion object {
        fun fromScore(score: Int): Level = when {
            score >= 75 -> EXCELLENT
            score >= 50 -> GOOD
            score >= 25 -> POOR
            else -> BAD
        }
    }
}

/** Ordered from most to least concerning, so sorting by ordinal puts the riskiest first. */
enum class Risk { HIGH, MODERATE, LOW, SAFE }

/** Short text in both app languages. */
data class Bilingual(val en: String, val ar: String) {
    fun pick(arabic: Boolean) = if (arabic) ar else en
}

/** Values per 100 g (or 100 ml for drinks). Null means the database doesn't have it. */
data class Nutrients(
    val sugars: Double? = null,
    val salt: Double? = null,
    val saturatedFat: Double? = null,
    val energyKcal: Double? = null,
    val fibre: Double? = null,
    val proteins: Double? = null,
) {
    val isEmpty: Boolean
        get() = listOf(sugars, salt, saturatedFat, energyKcal, fibre, proteins).all { it == null }
}

/** Where a product's data came from, so the result screen can say how much to trust it. */
@Serializable
enum class Origin {
    DATABASE,      // Open Food Facts / Open Beauty Facts
    LABEL_PHOTO,   // text read on the phone from the user's label photo
    AI_LABEL,      // Gemini read the label in the user's photo
    AI_KNOWN,      // Gemini recognised the product and used its usual ingredients
    AI_TYPICAL,    // Gemini used typical ingredients for this kind of product
}

data class Product(
    val barcode: String,
    val kind: ProductKind,
    val name: String?,
    val brand: String?,
    val quantity: String?,
    val imageUrl: String?,
    val nutriscoreGrade: String? = null,
    val nutrients: Nutrients = Nutrients(),
    val additiveTags: List<String> = emptyList(),
    val labelTags: List<String> = emptyList(),
    val categoryTags: List<String> = emptyList(),
    val ingredientsText: String? = null,
    val ingredientTags: List<String> = emptyList(),
    val origin: Origin = Origin.DATABASE,
)

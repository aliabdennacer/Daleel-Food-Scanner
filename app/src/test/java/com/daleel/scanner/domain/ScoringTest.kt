package com.daleel.scanner.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoringTest {

    private fun food(
        grade: String? = null,
        nutrients: Nutrients = Nutrients(),
        additives: List<String> = emptyList(),
        labels: List<String> = emptyList(),
        ingredients: String? = null,
    ) = Product(
        barcode = "123", kind = ProductKind.FOOD, name = "Test", brand = null, quantity = null, imageUrl = null,
        nutriscoreGrade = grade, nutrients = nutrients, additiveTags = additives, labelTags = labels,
        ingredientsText = ingredients,
    )

    private fun cosmetic(ingredients: String) = Product(
        barcode = "456", kind = ProductKind.COSMETIC, name = "Cream", brand = null, quantity = null, imageUrl = null,
        ingredientsText = ingredients,
    )

    @Test
    fun gradeA_noAdditives_organic_isPerfect() {
        val result = FoodScoring.analyse(food(grade = "a", labels = listOf("en:organic")))
        assertEquals(100, result.score)
        assertEquals(Level.EXCELLENT, Level.fromScore(result.score!!))
    }

    @Test
    fun highRiskAdditive_capsScoreAt49() {
        val result = FoodScoring.analyse(food(grade = "a", additives = listOf("en:e250")))
        assertTrue(result.score!! <= 49)
        assertEquals(Risk.HIGH, result.additives.first().risk)
    }

    @Test
    fun sugaryGranola_isRatedPoor() {
        val result = FoodScoring.analyse(
            food(
                nutrients = Nutrients(sugars = 24.0, salt = 0.2, saturatedFat = 4.1, energyKcal = 452.0, fibre = 8.2, proteins = 10.0),
                additives = listOf("en:e322", "en:e471", "en:e330"),
            )
        )
        assertEquals(listOf(NutrientType.SUGAR), result.negatives.filter { it.rating == Rating.TOO_MUCH }.map { it.type })
        assertTrue(result.positives.any { it.type == NutrientType.FIBRE && it.rating == Rating.EXCELLENT })
        assertTrue(result.score!! in 25..74)
    }

    @Test
    fun noData_meansNoScore() {
        assertNull(FoodScoring.analyse(food()).score)
    }

    @Test
    fun halal_flagsGelatinButNotSerumOrPigment() {
        val flags = HalalCheck.flags(food(ingredients = "Sugar, gelatine, colour pigment, whey serum", additives = listOf("en:e120")))
        assertTrue("gelatine" in flags)
        assertTrue(flags.none { it == "rum" || it == "pig" })
        assertTrue(flags.any { it.startsWith("E120") })
    }

    @Test
    fun cosmetic_withParaben_isBad() {
        val result = CosmeticScoring.analyse(cosmetic("Aqua, Glycerin, Butylparaben, Parfum, Phenoxyethanol"))
        assertEquals(1, result.count(Risk.HIGH))
        assertEquals(1, result.count(Risk.MODERATE))
        assertEquals(Risk.HIGH, result.ingredients.first().risk)
        assertEquals(Level.BAD, Level.fromScore(result.score!!))
    }

    @Test
    fun cosmetic_cleanList_isExcellent() {
        val result = CosmeticScoring.analyse(cosmetic("Aqua, Glycerin, Aloe Barbadensis Leaf Juice, Tocopherol."))
        assertEquals(100, result.score)
    }

    @Test
    fun shortKeys_matchWholeWordsOnly() {
        // "bha" must not match inside other words
        assertEquals(Risk.SAFE, CosmeticIngredients.classify("Sodium Bhatia Extract").risk)
        assertEquals(Risk.HIGH, CosmeticIngredients.classify("BHA").risk)
    }
}

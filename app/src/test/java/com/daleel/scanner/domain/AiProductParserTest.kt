package com.daleel.scanner.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiProductParserTest {

    @Test
    fun parsesAFoodAnswerAndScoresIt() {
        val answer = """
            ```json
            {
              "is_product": true,
              "kind": "food",
              "name": "Sparkling Orange Drink",
              "brand": "Citrina",
              "source": "label",
              "confidence": "high",
              "ingredients": "Carbonated water, sugar, orange juice (5%), citric acid, sodium benzoate, colour: sunset yellow",
              "additives": ["E330", "E 211", "e110"],
              "nutrition_per_100g": {
                "energy_kcal": 44, "sugars_g": 10.5, "saturated_fat_g": 0,
                "salt_g": 0.02, "fibre_g": null, "protein_g": 0
              }
            }
            ```
        """.trimIndent()
        val result = AiProductParser.parse(answer, "ai-1", ProductKind.FOOD)!!
        val p = result.product!!
        assertTrue(result.isProduct)
        assertEquals("high", result.confidence)
        assertEquals(Origin.AI_LABEL, p.origin)
        assertEquals("Citrina", p.brand)
        assertEquals(10.5, p.nutrients.sugars!!, 0.01)
        assertNull(p.nutrients.fibre)
        assertTrue("en:e211" in p.additiveTags)
        assertTrue("en:e110" in p.additiveTags)
        assertTrue(FoodScoring.analyse(p).score != null)
    }

    @Test
    fun parsesACosmeticEstimate() {
        val answer = """{"is_product":true,"kind":"cosmetic","name":"Body lotion","brand":null,"source":"typical",
            "confidence":"low","ingredients":"Aqua, Glycerin, Paraffinum Liquidum, Parfum, Phenoxyethanol","additives":[],
            "nutrition_per_100g":null}"""
        val p = AiProductParser.parse(answer, "ai-2", ProductKind.FOOD)!!.product!!
        assertEquals(ProductKind.COSMETIC, p.kind)
        assertEquals(Origin.AI_TYPICAL, p.origin)
        assertNull(p.brand)
        val analysis = CosmeticScoring.analyse(p)
        assertEquals(1, analysis.count(Risk.MODERATE))
    }

    @Test
    fun recognisesNotAProduct() {
        val result = AiProductParser.parse("""{"is_product": false}""", "ai-3", ProductKind.FOOD)!!
        assertFalse(result.isProduct)
        assertNull(result.product)
    }

    @Test
    fun rejectsGarbage() {
        assertNull(AiProductParser.parse("Sorry, I can't help with that.", "ai-4", ProductKind.FOOD))
    }

    @Test
    fun dropsImpossibleNutritionAndInventedCodes() {
        val answer = """{"kind":"food","name":"X","source":"known_product","ingredients":"water",
            "additives":["E12345","citric"],"nutrition_per_100g":{"sugars_g":250,"energy_kcal":5000}}"""
        val p = AiProductParser.parse(answer, "ai-5", ProductKind.FOOD)!!.product!!
        assertNull(p.nutrients.sugars)
        assertNull(p.nutrients.energyKcal)
        assertTrue(p.additiveTags.isEmpty())
        assertEquals(Origin.AI_KNOWN, p.origin)
    }
}

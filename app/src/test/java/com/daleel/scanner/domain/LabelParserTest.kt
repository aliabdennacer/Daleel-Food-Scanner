package com.daleel.scanner.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelParserTest {

    @Test
    fun readsATypicalEuropeanNutritionTable() {
        val text = """
            Nutrition information   Per 100g   Per 30g
            Energy 1890 kJ / 452 kcal   567 kJ / 136 kcal
            Fat 15 g   4.5 g
            of which saturates 4,1 g   1.2 g
            Carbohydrate 60 g
            of which sugars 24 g   7.2 g
            Fibre 8.2 g
            Protein 10 g
            Salt 0.2 g
        """.trimIndent()
        val n = LabelParser.nutrients(text)
        assertEquals(452.0, n.energyKcal!!, 0.01)
        assertEquals(4.1, n.saturatedFat!!, 0.01)
        assertEquals(24.0, n.sugars!!, 0.01)
        assertEquals(8.2, n.fibre!!, 0.01)
        assertEquals(10.0, n.proteins!!, 0.01)
        assertEquals(0.2, n.salt!!, 0.01)
    }

    @Test
    fun convertsSodiumInMilligramsToSalt() {
        val n = LabelParser.nutrients("Energy (kcal) 120\nTotal Sugars 9g\nSodium 400 mg\nDietary Fiber 3g")
        assertEquals(1.0, n.salt!!, 0.01)
        assertEquals(120.0, n.energyKcal!!, 0.01)
        assertEquals(9.0, n.sugars!!, 0.01)
        assertEquals(3.0, n.fibre!!, 0.01)
    }

    @Test
    fun ignoresImpossibleValues() {
        assertNull(LabelParser.nutrients("Sugars 2400 g").sugars)
    }

    @Test
    fun takesTheIngredientsSectionOnly() {
        val text = "Honey Oat Granola\nIngredients: oat flakes (55%), sugar,\nhoney, palm oil, emulsifier (E471).\nNutrition information per 100 g"
        val section = LabelParser.ingredientsSection(text)
        assertTrue(section.startsWith("oat flakes"))
        assertTrue(section.endsWith("(E471)."))
    }

    @Test
    fun findsAdditivesByNumberAndByName() {
        val tags = LabelParser.additiveTags("Sugar, colour: E 129, preservative (e-211), Titanium dioxide, acid E330")
        assertTrue("en:e129" in tags)
        assertTrue("en:e211" in tags)
        assertTrue("en:e330" in tags)
        assertTrue("en:e171" in tags) // from the name
    }

    @Test
    fun labelProductIsScoredLikeAnyOther() {
        val text = "Ingredients: sugar, glucose syrup, gelatine, colour E129"
        val product = Product(
            barcode = "6281234567890", kind = ProductKind.FOOD, name = "Jelly sweets", brand = null, quantity = null,
            imageUrl = null,
            nutrients = LabelParser.nutrients("Energy 340 kcal Sugars 60 g Salt 0.1 g"),
            additiveTags = LabelParser.additiveTags(text),
            ingredientsText = LabelParser.ingredientsSection(text),
        )
        val analysis = FoodScoring.analyse(product)
        assertTrue(analysis.score != null)
        assertTrue("gelatine" in analysis.halalFlags)
        assertTrue(analysis.additives.any { it.code == "E129" })
    }
}

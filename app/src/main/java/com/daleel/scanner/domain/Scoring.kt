package com.daleel.scanner.domain

import kotlin.math.roundToInt

enum class NutrientType { SUGAR, SALT, SAT_FAT, CALORIES, FIBRE, PROTEIN }

enum class Rating { EXCELLENT, GOOD, LOW_IMPACT, LITTLE_HIGH, TOO_MUCH;

    val isPositive get() = this == EXCELLENT || this == GOOD || this == LOW_IMPACT
}

data class NutrientFinding(val type: NutrientType, val value: Double, val rating: Rating)

data class AdditiveFinding(val code: String, val name: String, val risk: Risk, val note: Bilingual?, val source: String? = null)

data class IngredientFinding(val name: String, val risk: Risk, val note: Bilingual, val source: String = "")

data class FoodAnalysis(
    /** Null when the database has too little data to score the product. */
    val score: Int?,
    val negatives: List<NutrientFinding>,
    val positives: List<NutrientFinding>,
    val additives: List<AdditiveFinding>,
    val organic: Boolean,
    val halalFlags: List<String>,
)

data class CosmeticAnalysis(
    val score: Int?,
    val ingredients: List<IngredientFinding>,
) {
    fun count(risk: Risk) = ingredients.count { it.risk == risk }
}

object FoodScoring {

    /** Thresholds per 100 g: value <= low is "low impact", <= high is "a little high", above is "too much". */
    private data class Band(val low: Double, val high: Double)

    private val solid = mapOf(
        NutrientType.SUGAR to Band(9.0, 18.0),
        NutrientType.SALT to Band(0.75, 1.5),
        NutrientType.SAT_FAT to Band(2.0, 5.0),
        NutrientType.CALORIES to Band(360.0, 560.0),
    )
    private val drink = mapOf(
        NutrientType.SUGAR to Band(1.5, 7.0),
        NutrientType.SALT to Band(0.3, 0.75),
        NutrientType.SAT_FAT to Band(0.75, 2.5),
        NutrientType.CALORIES to Band(14.0, 45.0),
    )

    fun isDrink(product: Product) = product.categoryTags.any { it.endsWith(":beverages") || it.endsWith(":drinks") }

    fun analyse(product: Product): FoodAnalysis {
        val n = product.nutrients
        val bands = if (isDrink(product)) drink else solid

        val negatives = mutableListOf<NutrientFinding>()
        val positives = mutableListOf<NutrientFinding>()

        fun rateNegative(type: NutrientType, value: Double?) {
            if (value == null) return
            val band = bands.getValue(type)
            val rating = when {
                value <= band.low -> Rating.LOW_IMPACT
                value <= band.high -> Rating.LITTLE_HIGH
                else -> Rating.TOO_MUCH
            }
            val finding = NutrientFinding(type, value, rating)
            if (rating.isPositive) positives += finding else negatives += finding
        }
        rateNegative(NutrientType.SUGAR, n.sugars)
        rateNegative(NutrientType.SALT, n.salt)
        rateNegative(NutrientType.SAT_FAT, n.saturatedFat)
        rateNegative(NutrientType.CALORIES, n.energyKcal)

        n.fibre?.let { v ->
            when {
                v >= 6.0 -> positives += NutrientFinding(NutrientType.FIBRE, v, Rating.EXCELLENT)
                v >= 3.0 -> positives += NutrientFinding(NutrientType.FIBRE, v, Rating.GOOD)
            }
        }
        n.proteins?.let { v ->
            when {
                v >= 16.0 -> positives += NutrientFinding(NutrientType.PROTEIN, v, Rating.EXCELLENT)
                v >= 8.0 -> positives += NutrientFinding(NutrientType.PROTEIN, v, Rating.GOOD)
            }
        }

        val additives = product.additiveTags.map { tag ->
            val (code, rule) = FoodAdditives.find(tag)
            AdditiveFinding(
                code = code.uppercase(),
                name = rule?.name ?: code.uppercase(),
                risk = rule?.risk ?: Risk.SAFE,
                note = rule?.note,
                source = rule?.source,
            )
        }.distinctBy { it.code }.sortedBy { it.risk.ordinal }

        val organic = product.labelTags.any { it.contains("organic") || it.endsWith(":bio") }

        return FoodAnalysis(
            score = score(product, negatives, positives, additives, organic),
            negatives = negatives.sortedByDescending { it.rating.ordinal },
            positives = positives.sortedBy { it.rating.ordinal },
            additives = additives,
            organic = organic,
            halalFlags = HalalCheck.flags(product),
        )
    }

    /** 0–100 nutrition points. Uses the official Nutri-Score grade when the database has one. */
    fun nutritionPoints(grade: String?, negatives: List<NutrientFinding>, positives: List<NutrientFinding>): Int? {
        when (grade?.lowercase()) {
            "a" -> return 100
            "b" -> return 80
            "c" -> return 55
            "d" -> return 30
            "e" -> return 10
        }
        if (negatives.isEmpty() && positives.isEmpty()) return null
        var points = 100
        negatives.forEach { points -= if (it.rating == Rating.TOO_MUCH) 30 else 15 }
        positives.forEach {
            points += when (it.rating) {
                Rating.EXCELLENT -> 10
                Rating.GOOD -> 5
                else -> 0
            }
        }
        return points.coerceIn(0, 100)
    }

    fun additivePoints(additives: List<AdditiveFinding>): Int {
        if (additives.any { it.risk == Risk.HIGH }) return 0
        val points = 100 - 30 * additives.count { it.risk == Risk.MODERATE } - 10 * additives.count { it.risk == Risk.LOW }
        return points.coerceIn(0, 100)
    }

    private fun score(
        product: Product,
        negatives: List<NutrientFinding>,
        positives: List<NutrientFinding>,
        additives: List<AdditiveFinding>,
        organic: Boolean,
    ): Int? {
        val nutrition = nutritionPoints(product.nutriscoreGrade, negatives, positives) ?: return null
        val total = 0.6 * nutrition + 0.3 * additivePoints(additives) + 0.1 * (if (organic) 100 else 0)
        var result = total.roundToInt().coerceIn(0, 100)
        // Like Yuka: a high-risk additive keeps the product out of the green.
        if (additives.any { it.risk == Risk.HIGH }) result = minOf(result, 49)
        return result
    }
}

object CosmeticScoring {

    /** Splits an INCI list such as "Aqua, Glycerin, Parfum (Fragrance)". */
    fun splitIngredients(product: Product): List<String> {
        val text = product.ingredientsText
        val names = if (!text.isNullOrBlank()) {
            text.split(',', ';', '•', '·')
        } else {
            product.ingredientTags.map { it.substringAfter(':').replace('-', ' ') }
        }
        return names.map { it.replace(Regex("\\s+"), " ").trim().trimEnd('.') }
            .filter { it.length in 2..80 }
            .distinctBy { it.lowercase() }
    }

    fun analyse(product: Product): CosmeticAnalysis {
        val findings = splitIngredients(product).map { name ->
            val rule = CosmeticIngredients.classify(name)
            IngredientFinding(rule.name, rule.risk, rule.note, rule.source)
        }.distinctBy { it.name.lowercase() }

        return CosmeticAnalysis(
            score = score(findings),
            ingredients = findings.sortedBy { it.risk.ordinal },
        )
    }

    fun score(findings: List<IngredientFinding>): Int? {
        if (findings.isEmpty()) return null
        val high = findings.count { it.risk == Risk.HIGH }
        val moderate = findings.count { it.risk == Risk.MODERATE }
        val low = findings.count { it.risk == Risk.LOW }
        return when {
            high > 0 -> (25 - 7 * (high - 1) - 2 * moderate).coerceIn(0, 24)
            moderate > 0 -> (49 - 6 * (moderate - 1) - 2 * low).coerceIn(25, 49)
            low > 0 -> (74 - 4 * (low - 1)).coerceIn(50, 74)
            else -> 100
        }
    }
}

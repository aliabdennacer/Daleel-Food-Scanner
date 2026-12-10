package com.daleel.scanner.domain

/**
 * Turns text read from a photo of a label into data the scoring can use.
 * Plain Kotlin so it can be unit-tested. Nutrition values are assumed to be per 100 g,
 * which is the first column on most labels; the user can correct them on the review screen.
 */
object LabelParser {

    private const val NUM = "(\\d+(?:[.,]\\d+)?)"

    private fun toNumber(s: String): Double? = s.replace(',', '.').toDoubleOrNull()

    private fun find(text: String, pattern: String): Double? =
        Regex(pattern, RegexOption.IGNORE_CASE).find(text)?.groupValues?.getOrNull(1)?.let(::toNumber)

    /** Keeps only plausible per-100 g values. */
    private fun grams(v: Double?) = v?.takeIf { it in 0.0..100.0 }

    fun nutrients(text: String): Nutrients {
        val t = text.replace('\n', ' ')
        val kcal = (find(t, "$NUM\\s*kcal") ?: find(t, "kcal\\)?[^0-9]{0,12}$NUM"))?.takeIf { it in 0.0..900.0 }
        val sugars = grams(find(t, "sugars?\\b[^0-9]{0,30}?$NUM"))
        val satFat = grams(find(t, "saturate[sd]?\\b[^0-9]{0,40}?$NUM"))
        val fibre = grams(find(t, "fib(?:re|er)s?\\b[^0-9]{0,30}?$NUM"))
        val protein = grams(find(t, "proteins?\\b[^0-9]{0,30}?$NUM"))
        var salt = grams(find(t, "salt\\b[^0-9]{0,30}?$NUM"))
        if (salt == null) {
            // Many Gulf and US labels list sodium instead of salt: salt = sodium × 2.5
            Regex("sodium\\b[^0-9]{0,30}?$NUM\\s*(mg|g)\\b", RegexOption.IGNORE_CASE).find(t)?.let { m ->
                val value = toNumber(m.groupValues[1])
                if (value != null) {
                    val sodiumGrams = if (m.groupValues[2].lowercase() == "mg") value / 1000.0 else value
                    salt = grams(sodiumGrams * 2.5)
                }
            }
        }
        return Nutrients(
            sugars = sugars,
            salt = salt,
            saturatedFat = satFat,
            energyKcal = kcal,
            fibre = fibre,
            proteins = protein,
        )
    }

    /** The part after "Ingredients:" when the photo also caught other text; otherwise everything. */
    fun ingredientsSection(text: String): String {
        val flat = text.replace(Regex("\\s*\\n\\s*"), " ").trim()
        val m = Regex("ingr[eé]dients?\\s*[:：.-]?\\s*", RegexOption.IGNORE_CASE).find(flat)
        val section = if (m != null) flat.substring(m.range.last + 1) else flat
        // Stop before a nutrition table if the same photo contains one.
        val stop = Regex("\\b(nutrition|nutritional|typical values|energy)\\b", RegexOption.IGNORE_CASE).find(section)
        return (if (stop != null && stop.range.first > 20) section.substring(0, stop.range.first) else section).trim()
    }

    /** E-numbers written on the label ("E330", "E 471", "e-250") plus additives named in full. */
    fun additiveTags(text: String): List<String> {
        val found = linkedSetOf<String>()
        Regex("\\be\\s?-?(\\d{3,4}[a-z]?)\\b", RegexOption.IGNORE_CASE).findAll(text).forEach {
            found += "en:e" + it.groupValues[1].lowercase()
        }
        val lower = text.lowercase()
        FoodAdditives.rules.forEach { (code, rule) ->
            val name = rule.name.lowercase()
            if (name.length >= 6 && lower.contains(name)) found += "en:$code"
        }
        return found.toList()
    }
}

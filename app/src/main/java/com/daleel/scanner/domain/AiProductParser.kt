package com.daleel.scanner.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject

/** What the AI returned about a product photo, before scoring. */
data class AiResult(
    val isProduct: Boolean,
    val product: Product?,
    val confidence: String?,
)

/**
 * The prompt sent with the photo, and the parser for the AI's JSON answer.
 * Plain Kotlin so the parsing can be unit-tested without the network.
 */
object AiProductParser {

    fun prompt(kind: ProductKind): String = """
        You are an expert in food labels and cosmetic ingredients (INCI).
        The user photographed a product and believes it is ${if (kind == ProductKind.FOOD) "a food or drink" else "a cosmetic or personal-care product"}.

        1. Identify the product: brand, name and type. Labels may be in English or Arabic.
        2. If an ingredient list is readable in the photo, transcribe it exactly, in English (translate Arabic if only Arabic is shown). Set "source" to "label".
        3. Otherwise, if you confidently recognise this exact product, give its usual ingredients and set "source" to "known_product".
        4. Otherwise give typical ingredients for this kind of product and set "source" to "typical".
        5. For food, give nutrition per 100 g (or 100 ml for drinks): read the table if visible, else estimate. Use null when you cannot estimate.
        6. List only E-numbers that appear on the label, or that this exact product is known to contain. Never invent additives.
        7. If the photo is not a food, drink or cosmetic product, set "is_product" to false.

        Answer with JSON only, exactly these keys:
        {
          "is_product": true,
          "kind": "food" or "cosmetic",
          "name": string,
          "brand": string or null,
          "source": "label" | "known_product" | "typical",
          "confidence": "high" | "medium" | "low",
          "ingredients": "comma-separated list, in label order",
          "additives": ["E330", ...],
          "nutrition_per_100g": {
            "energy_kcal": number or null,
            "sugars_g": number or null,
            "saturated_fat_g": number or null,
            "salt_g": number or null,
            "fibre_g": number or null,
            "protein_g": number or null
          }
        }
    """.trimIndent()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Removes ```json fences some models add around JSON. */
    private fun clean(text: String): String {
        val t = text.trim()
        val start = t.indexOf('{')
        val end = t.lastIndexOf('}')
        return if (start >= 0 && end > start) t.substring(start, end + 1) else t
    }

    fun parse(text: String, barcode: String, fallbackKind: ProductKind): AiResult? {
        val obj = try {
            json.parseToJsonElement(clean(text)).jsonObject
        } catch (e: Exception) {
            return null
        }
        val isProduct = (obj["is_product"] as? JsonPrimitive)?.booleanOrNull ?: true
        if (!isProduct) return AiResult(false, null, null)

        val kind = when (obj.str("kind")?.lowercase()) {
            "cosmetic", "cosmetics" -> ProductKind.COSMETIC
            "food", "drink" -> ProductKind.FOOD
            else -> fallbackKind
        }
        val origin = when (obj.str("source")?.lowercase()) {
            "label" -> Origin.AI_LABEL
            "known_product" -> Origin.AI_KNOWN
            else -> Origin.AI_TYPICAL
        }
        val ingredients = obj.str("ingredients")
        val n = obj["nutrition_per_100g"] as? JsonObject
        fun num(key: String, max: Double = 100.0) = n?.get(key).asDouble()?.takeIf { it >= 0 && it <= max }

        val additiveTags = linkedSetOf<String>()
        (obj["additives"] as? JsonArray)?.forEach { el ->
            (el as? JsonPrimitive)?.content?.let { code ->
                val c = code.lowercase().replace(" ", "").replace("-", "")
                if (Regex("e\\d{3,4}[a-z]?").matches(c)) additiveTags += "en:$c"
            }
        }
        if (kind == ProductKind.FOOD && ingredients != null) additiveTags += LabelParser.additiveTags(ingredients)

        val product = Product(
            barcode = barcode,
            kind = kind,
            name = obj.str("name"),
            brand = obj.str("brand"),
            quantity = null,
            imageUrl = null,
            nutrients = if (kind == ProductKind.FOOD) {
                Nutrients(
                    sugars = num("sugars_g"),
                    salt = num("salt_g"),
                    saturatedFat = num("saturated_fat_g"),
                    energyKcal = num("energy_kcal", 900.0),
                    fibre = num("fibre_g"),
                    proteins = num("protein_g"),
                )
            } else {
                Nutrients()
            },
            additiveTags = if (kind == ProductKind.FOOD) additiveTags.toList() else emptyList(),
            ingredientsText = ingredients,
            origin = origin,
        )
        return AiResult(true, product, obj.str("confidence")?.lowercase())
    }

    private fun JsonObject.str(key: String): String? {
        val v = this[key]
        if (v == null || v is JsonNull) return null
        return (v as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
    }

    private fun JsonElement?.asDouble(): Double? {
        val p = this as? JsonPrimitive ?: return null
        if (this is JsonNull) return null
        return p.doubleOrNull ?: p.content.replace(',', '.').toDoubleOrNull()
    }
}

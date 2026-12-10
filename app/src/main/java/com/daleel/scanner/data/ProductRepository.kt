package com.daleel.scanner.data

import com.daleel.scanner.domain.Nutrients
import com.daleel.scanner.domain.Product
import com.daleel.scanner.domain.ProductKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface Lookup {
    data class Found(val product: Product) : Lookup
    data object NotFound : Lookup
    data class Failed(val error: Throwable) : Lookup
}

/**
 * Looks products up in the free, open databases run by the Open Food Facts project:
 * Open Food Facts (food) and Open Beauty Facts (cosmetics). Data is ODbL-licensed.
 */
class ProductRepository(
    private val client: OkHttpClient = defaultClient(),
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Tries the database for [preferred] first, then the other one. */
    suspend fun lookup(barcode: String, preferred: ProductKind, arabic: Boolean): Lookup = withContext(Dispatchers.IO) {
        val order = if (preferred == ProductKind.FOOD) {
            listOf(ProductKind.FOOD, ProductKind.COSMETIC)
        } else {
            listOf(ProductKind.COSMETIC, ProductKind.FOOD)
        }
        var lastError: Throwable? = null
        for (kind in order) {
            try {
                fetch(barcode, kind, arabic)?.let { return@withContext Lookup.Found(it) }
            } catch (e: IOException) {
                lastError = e
            }
        }
        if (lastError != null) Lookup.Failed(lastError) else Lookup.NotFound
    }

    private fun fetch(barcode: String, kind: ProductKind, arabic: Boolean): Product? {
        val host = if (kind == ProductKind.FOOD) "world.openfoodfacts.org" else "world.openbeautyfacts.org"
        val url = "https://$host/api/v2/product/$barcode.json?fields=$FIELDS"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == 404) return null
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body?.string() ?: return null
            val root = json.parseToJsonElement(body).jsonObject
            val status = (root["status"] as? JsonPrimitive)?.intOrNull ?: 0
            val product = root["product"] as? JsonObject
            if (status != 1 || product == null) return null
            return parse(barcode, kind, product, arabic)
        }
    }

    internal fun parse(barcode: String, kind: ProductKind, p: JsonObject, arabic: Boolean): Product {
        val nutriments = p["nutriments"] as? JsonObject
        fun nutrient(key: String) = nutriments?.get(key).asDouble()

        val name = if (arabic) {
            p.str("product_name_ar") ?: p.str("product_name") ?: p.str("product_name_en")
        } else {
            p.str("product_name_en") ?: p.str("product_name") ?: p.str("product_name_ar")
        }
        val ingredients = if (arabic) {
            p.str("ingredients_text_ar") ?: p.str("ingredients_text") ?: p.str("ingredients_text_en")
        } else {
            p.str("ingredients_text_en") ?: p.str("ingredients_text") ?: p.str("ingredients_text_ar")
        }

        return Product(
            barcode = barcode,
            kind = kind,
            name = name,
            brand = p.str("brands")?.split(',')?.firstOrNull()?.trim(),
            quantity = p.str("quantity"),
            imageUrl = p.str("image_front_url") ?: p.str("image_url"),
            nutriscoreGrade = p.str("nutriscore_grade")?.takeIf { it.length == 1 },
            nutrients = Nutrients(
                sugars = nutrient("sugars_100g"),
                salt = nutrient("salt_100g"),
                saturatedFat = nutrient("saturated-fat_100g"),
                energyKcal = nutrient("energy-kcal_100g"),
                fibre = nutrient("fiber_100g"),
                proteins = nutrient("proteins_100g"),
            ),
            additiveTags = p.strList("additives_tags"),
            labelTags = p.strList("labels_tags"),
            categoryTags = p.strList("categories_tags"),
            ingredientsText = ingredients,
            ingredientTags = p.strList("ingredients_tags"),
        )
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotEmpty() }

    private fun JsonObject.strList(key: String): List<String> =
        (this[key] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content } ?: emptyList()

    /** Open Food Facts sometimes sends numbers as strings, so accept both. */
    private fun JsonElement?.asDouble(): Double? {
        val prim = this as? JsonPrimitive ?: return null
        return prim.doubleOrNull ?: prim.content.replace(',', '.').toDoubleOrNull()
    }

    companion object {
        private const val USER_AGENT = "Daleel-Android/0.1 (https://github.com/aliabdennacer/Daleel-Food-Scanner)"
        private const val FIELDS = "code,product_name,product_name_en,product_name_ar,brands,quantity," +
            "image_front_url,image_url,nutriscore_grade,nutriments,additives_tags,labels_tags," +
            "categories_tags,ingredients_text,ingredients_text_en,ingredients_text_ar,ingredients_tags"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}

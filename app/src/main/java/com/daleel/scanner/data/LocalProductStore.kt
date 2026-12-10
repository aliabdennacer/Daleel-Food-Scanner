package com.daleel.scanner.data

import android.content.Context
import com.daleel.scanner.domain.Nutrients
import com.daleel.scanner.domain.Product
import com.daleel.scanner.domain.ProductKind
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** A product the user added by photographing its label, kept on the phone. */
@Serializable
private data class LocalProduct(
    val barcode: String,
    val kind: ProductKind,
    val name: String? = null,
    val ingredientsText: String? = null,
    val additiveTags: List<String> = emptyList(),
    val sugars: Double? = null,
    val salt: Double? = null,
    val saturatedFat: Double? = null,
    val energyKcal: Double? = null,
    val fibre: Double? = null,
    val proteins: Double? = null,
)

class LocalProductStore(context: Context) {
    private val prefs = context.getSharedPreferences("daleel_local_products", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun save(product: Product) {
        val n = product.nutrients
        val local = LocalProduct(
            barcode = product.barcode,
            kind = product.kind,
            name = product.name,
            ingredientsText = product.ingredientsText,
            additiveTags = product.additiveTags,
            sugars = n.sugars,
            salt = n.salt,
            saturatedFat = n.saturatedFat,
            energyKcal = n.energyKcal,
            fibre = n.fibre,
            proteins = n.proteins,
        )
        prefs.edit().putString(product.barcode, json.encodeToString(local)).apply()
    }

    fun get(barcode: String): Product? {
        val raw = prefs.getString(barcode, null) ?: return null
        val p = try {
            json.decodeFromString<LocalProduct>(raw)
        } catch (e: Exception) {
            return null
        }
        return Product(
            barcode = p.barcode,
            kind = p.kind,
            name = p.name,
            brand = null,
            quantity = null,
            imageUrl = null,
            nutrients = Nutrients(p.sugars, p.salt, p.saturatedFat, p.energyKcal, p.fibre, p.proteins),
            additiveTags = p.additiveTags,
            ingredientsText = p.ingredientsText,
        )
    }
}

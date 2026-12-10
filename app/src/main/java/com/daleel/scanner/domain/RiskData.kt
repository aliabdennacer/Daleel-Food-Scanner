package com.daleel.scanner.domain

/**
 * Curated starter lists of food additives and cosmetic ingredients with health concerns.
 *
 * These are simplified ratings for an MVP, based on commonly cited concerns
 * (EFSA re-evaluations, IARC classifications, EU restrictions, known allergens).
 * They are NOT medical advice and should be reviewed by a nutrition / toxicology
 * expert before a public release. Anything not listed is treated as "no known risk".
 */
data class RiskRule(val risk: Risk, val name: String, val note: Bilingual)

object FoodAdditives {

    private fun r(risk: Risk, name: String, en: String, ar: String) = RiskRule(risk, name, Bilingual(en, ar))

    /** Keyed by lowercase E-number as Open Food Facts writes it, without the "en:" prefix, e.g. "e250". */
    val rules: Map<String, RiskRule> = mapOf(
        // High
        "e171" to r(Risk.HIGH, "Titanium dioxide", "Banned in EU food since 2022", "محظور في أغذية الاتحاد الأوروبي منذ 2022"),
        "e249" to r(Risk.HIGH, "Potassium nitrite", "Linked to cancer risk in processed meat", "مرتبط بخطر السرطان في اللحوم المصنّعة"),
        "e250" to r(Risk.HIGH, "Sodium nitrite", "Linked to cancer risk in processed meat", "مرتبط بخطر السرطان في اللحوم المصنّعة"),
        "e251" to r(Risk.HIGH, "Sodium nitrate", "Can form nitrites in the body", "قد يتحول إلى نتريت في الجسم"),
        "e252" to r(Risk.HIGH, "Potassium nitrate", "Can form nitrites in the body", "قد يتحول إلى نتريت في الجسم"),
        "e320" to r(Risk.HIGH, "BHA", "Possible carcinogen (IARC 2B)", "مادة يُحتمل أن تكون مسرطنة"),
        "e102" to r(Risk.HIGH, "Tartrazine", "Colour linked to hyperactivity in children", "ملوّن مرتبط بفرط النشاط لدى الأطفال"),
        "e110" to r(Risk.HIGH, "Sunset yellow", "Colour linked to hyperactivity in children", "ملوّن مرتبط بفرط النشاط لدى الأطفال"),
        "e122" to r(Risk.HIGH, "Carmoisine", "Colour linked to hyperactivity in children", "ملوّن مرتبط بفرط النشاط لدى الأطفال"),
        "e124" to r(Risk.HIGH, "Ponceau 4R", "Colour linked to hyperactivity in children", "ملوّن مرتبط بفرط النشاط لدى الأطفال"),
        "e129" to r(Risk.HIGH, "Allura red", "Colour linked to hyperactivity in children", "ملوّن مرتبط بفرط النشاط لدى الأطفال"),
        "e104" to r(Risk.HIGH, "Quinoline yellow", "Colour linked to hyperactivity in children", "ملوّن مرتبط بفرط النشاط لدى الأطفال"),
        // Moderate
        "e321" to r(Risk.MODERATE, "BHT", "Antioxidant under review", "مضاد أكسدة قيد المراجعة"),
        "e127" to r(Risk.MODERATE, "Erythrosine", "May affect the thyroid", "قد يؤثر على الغدة الدرقية"),
        "e150d" to r(Risk.MODERATE, "Sulphite ammonia caramel", "May contain 4-MEI", "قد يحتوي على مادة 4-MEI"),
        "e951" to r(Risk.MODERATE, "Aspartame", "Possible carcinogen (IARC 2B)", "مادة يُحتمل أن تكون مسرطنة"),
        "e950" to r(Risk.MODERATE, "Acesulfame K", "Sweetener under study", "مُحلٍّ قيد الدراسة"),
        "e954" to r(Risk.MODERATE, "Saccharin", "Sweetener under study", "مُحلٍّ قيد الدراسة"),
        "e955" to r(Risk.MODERATE, "Sucralose", "May affect gut bacteria", "قد يؤثر على بكتيريا الأمعاء"),
        "e407" to r(Risk.MODERATE, "Carrageenan", "May irritate the gut", "قد يهيّج الأمعاء"),
        "e433" to r(Risk.MODERATE, "Polysorbate 80", "Emulsifier that may affect gut health", "مستحلب قد يؤثر على صحة الأمعاء"),
        "e466" to r(Risk.MODERATE, "Carboxymethyl cellulose", "Emulsifier that may affect gut health", "مستحلب قد يؤثر على صحة الأمعاء"),
        "e211" to r(Risk.MODERATE, "Sodium benzoate", "Can form benzene with vitamin C", "قد يكوّن البنزين مع فيتامين C"),
        "e220" to r(Risk.MODERATE, "Sulphur dioxide", "Can trigger asthma", "قد يسبب نوبات الربو"),
        "e223" to r(Risk.MODERATE, "Sodium metabisulphite", "Can trigger asthma", "قد يسبب نوبات الربو"),
        "e224" to r(Risk.MODERATE, "Potassium metabisulphite", "Can trigger asthma", "قد يسبب نوبات الربو"),
        "e338" to r(Risk.MODERATE, "Phosphoric acid", "High phosphate intake", "استهلاك عالٍ للفوسفات"),
        "e339" to r(Risk.MODERATE, "Sodium phosphates", "High phosphate intake", "استهلاك عالٍ للفوسفات"),
        "e450" to r(Risk.MODERATE, "Diphosphates", "High phosphate intake", "استهلاك عالٍ للفوسفات"),
        "e451" to r(Risk.MODERATE, "Triphosphates", "High phosphate intake", "استهلاك عالٍ للفوسفات"),
        "e452" to r(Risk.MODERATE, "Polyphosphates", "High phosphate intake", "استهلاك عالٍ للفوسفات"),
        // Low
        "e621" to r(Risk.LOW, "MSG", "Some people are sensitive to it", "بعض الأشخاص يتحسسون منه"),
        "e120" to r(Risk.LOW, "Carmine", "Possible allergen, made from insects", "قد يسبب الحساسية، مصدره حشرات"),
        "e471" to r(Risk.LOW, "Mono- and diglycerides", "Source may be animal or plant", "قد يكون مصدره حيوانيًا أو نباتيًا"),
        "e202" to r(Risk.LOW, "Potassium sorbate", "Rare skin sensitivity", "حساسية جلدية نادرة"),
        "e322" to r(Risk.SAFE, "Lecithins", "No known risk", "لا خطر معروف"),
        "e330" to r(Risk.SAFE, "Citric acid", "No known risk", "لا خطر معروف"),
        "e300" to r(Risk.SAFE, "Vitamin C", "No known risk", "لا خطر معروف"),
    )

    fun find(tag: String): Pair<String, RiskRule?> {
        val code = tag.substringAfter(':').lowercase()
        return code to rules[code]
    }
}

object CosmeticIngredients {

    private fun r(risk: Risk, name: String, en: String, ar: String) = RiskRule(risk, name, Bilingual(en, ar))

    private val endocrine = Bilingual("Suspected hormone disruptor", "يُشتبه في أنه يخلّ بالهرمونات")
    private val formaldehyde = Bilingual("Releases formaldehyde", "يطلق مادة الفورمالديهايد")

    /** Ordered list: the first rule whose key matches wins. Keys are lowercase INCI names. */
    val rules: List<Pair<String, RiskRule>> = listOf(
        // High
        "butylparaben" to RiskRule(Risk.HIGH, "Butylparaben", endocrine),
        "propylparaben" to RiskRule(Risk.HIGH, "Propylparaben", endocrine),
        "isopropylparaben" to RiskRule(Risk.HIGH, "Isopropylparaben", endocrine),
        "triclosan" to RiskRule(Risk.HIGH, "Triclosan", endocrine),
        "oxybenzone" to RiskRule(Risk.HIGH, "Oxybenzone", endocrine),
        "benzophenone-3" to RiskRule(Risk.HIGH, "Benzophenone-3", endocrine),
        "cyclotetrasiloxane" to r(Risk.HIGH, "Cyclotetrasiloxane (D4)", "Toxic to reproduction", "سام للجهاز التناسلي"),
        "formaldehyde" to RiskRule(Risk.HIGH, "Formaldehyde", Bilingual("Known carcinogen", "مادة مسرطنة معروفة")),
        "dmdm hydantoin" to RiskRule(Risk.HIGH, "DMDM hydantoin", formaldehyde),
        "quaternium-15" to RiskRule(Risk.HIGH, "Quaternium-15", formaldehyde),
        "imidazolidinyl urea" to RiskRule(Risk.HIGH, "Imidazolidinyl urea", formaldehyde),
        "diazolidinyl urea" to RiskRule(Risk.HIGH, "Diazolidinyl urea", formaldehyde),
        "bronopol" to RiskRule(Risk.HIGH, "Bronopol", formaldehyde),
        "2-bromo-2-nitropropane" to RiskRule(Risk.HIGH, "Bronopol", formaldehyde),
        "hydroquinone" to r(Risk.HIGH, "Hydroquinone", "Restricted skin-lightening agent", "مادة تفتيح مقيّدة الاستخدام"),
        "coal tar" to r(Risk.HIGH, "Coal tar", "Known carcinogen", "مادة مسرطنة معروفة"),
        "butylated hydroxyanisole" to r(Risk.HIGH, "BHA", "Possible carcinogen", "مادة يُحتمل أن تكون مسرطنة"),
        "bha" to r(Risk.HIGH, "BHA", "Possible carcinogen", "مادة يُحتمل أن تكون مسرطنة"),
        // Moderate
        "methylchloroisothiazolinone" to r(Risk.MODERATE, "Methylchloroisothiazolinone", "Strong allergen", "مسبّب قوي للحساسية"),
        "methylisothiazolinone" to r(Risk.MODERATE, "Methylisothiazolinone", "Strong allergen", "مسبّب قوي للحساسية"),
        "parfum" to r(Risk.MODERATE, "Parfum (fragrance)", "Common allergen", "مسبّب شائع للحساسية"),
        "fragrance" to r(Risk.MODERATE, "Fragrance", "Common allergen", "مسبّب شائع للحساسية"),
        "cyclopentasiloxane" to r(Risk.MODERATE, "Cyclopentasiloxane (D5)", "Builds up in the environment", "يتراكم في البيئة"),
        "cyclomethicone" to r(Risk.MODERATE, "Cyclomethicone", "Builds up in the environment", "يتراكم في البيئة"),
        "ethylhexyl methoxycinnamate" to RiskRule(Risk.MODERATE, "Octinoxate", endocrine),
        "octinoxate" to RiskRule(Risk.MODERATE, "Octinoxate", endocrine),
        "homosalate" to RiskRule(Risk.MODERATE, "Homosalate", endocrine),
        "butylated hydroxytoluene" to r(Risk.MODERATE, "BHT", "Under review", "قيد المراجعة"),
        "bht" to r(Risk.MODERATE, "BHT", "Under review", "قيد المراجعة"),
        "talc" to r(Risk.MODERATE, "Talc", "Possible contamination concerns", "مخاوف من التلوث"),
        // Low
        "methylparaben" to r(Risk.LOW, "Methylparaben", "Considered safe at low doses", "يعتبر آمنًا بجرعات منخفضة"),
        "ethylparaben" to r(Risk.LOW, "Ethylparaben", "Considered safe at low doses", "يعتبر آمنًا بجرعات منخفضة"),
        "phenoxyethanol" to r(Risk.LOW, "Phenoxyethanol", "Irritant at high doses", "مهيّج بجرعات عالية"),
        "sodium lauryl sulfate" to r(Risk.LOW, "Sodium lauryl sulfate", "Can dry or irritate skin", "قد يجفّف البشرة أو يهيّجها"),
        "sodium laureth sulfate" to r(Risk.LOW, "Sodium laureth sulfate", "Can dry or irritate skin", "قد يجفّف البشرة أو يهيّجها"),
        "aluminum chlorohydrate" to r(Risk.LOW, "Aluminium chlorohydrate", "Debated, avoid on damaged skin", "مثير للجدل، تجنّبه على الجلد المتضرر"),
        "aluminium chlorohydrate" to r(Risk.LOW, "Aluminium chlorohydrate", "Debated, avoid on damaged skin", "مثير للجدل، تجنّبه على الجلد المتضرر"),
        "paraffinum liquidum" to r(Risk.LOW, "Mineral oil", "May clog pores", "قد يسدّ المسام"),
        "mineral oil" to r(Risk.LOW, "Mineral oil", "May clog pores", "قد يسدّ المسام"),
        "peg-" to r(Risk.LOW, "PEG compound", "May contain impurities", "قد يحتوي على شوائب"),
    )

    private val safeNote = Bilingual("No known risk", "لا خطر معروف")

    fun classify(ingredient: String): RiskRule {
        val n = ingredient.lowercase().trim()
        val tokens = n.split(Regex("[^a-z0-9-]+")).filter { it.isNotBlank() }
        for ((key, rule) in rules) {
            val hit = if (key.length <= 4 && !key.endsWith("-")) tokens.contains(key) else n.contains(key)
            if (hit) return rule
        }
        return RiskRule(Risk.SAFE, ingredient.trim().replaceFirstChar { it.uppercase() }, safeNote)
    }
}

object HalalCheck {
    /** Whole-word matches only, so "serum" doesn't hit "rum" and "pigment" doesn't hit "pig". */
    private val latinWords = listOf(
        "gelatin", "gelatine", "pork", "porc", "lard", "bacon", "ham",
        "wine", "beer", "rum", "brandy", "liqueur", "alcohol", "ethanol",
        "carmine", "cochineal",
    ).map { it to Regex("\\b$it\\b") }
    private val arabicWords = listOf("جيلاتين", "خنزير", "كحول", "نبيذ")
    private val additives = mapOf(
        "e120" to "E120 (carmine)",
        "e441" to "E441 (gelatin)",
        "e542" to "E542 (bone phosphate)",
        "e904" to "E904 (shellac)",
        "e1510" to "E1510 (ethanol)",
        "e471" to "E471 (source unclear)",
    )

    /** Returns the ingredients or additives a halal-conscious shopper should double-check. */
    fun flags(product: Product): List<String> {
        val found = linkedSetOf<String>()
        val text = (product.ingredientsText ?: "").lowercase()
        latinWords.forEach { (word, regex) -> if (regex.containsMatchIn(text)) found += word }
        arabicWords.forEach { if (text.contains(it)) found += it }
        product.additiveTags.forEach { tag ->
            additives[tag.substringAfter(':').lowercase()]?.let { found += it }
        }
        return found.toList()
    }
}

package com.daleel.scanner.domain

/**
 * Risk ratings for food additives and cosmetic ingredients.
 *
 * Reviewed by AI on 2026-12-10 against official sources: EFSA opinions, IARC
 * Monographs, EU food-additive and cosmetics regulations (incl. SCCS opinions),
 * EU REACH restrictions and FDA decisions. Every rule names its source.
 *
 * How a rating is chosen (applied the same way to every entry):
 *  - HIGH:     banned or withdrawn by the EU or FDA for health reasons; IARC Group 1 or 2A;
 *              EU CMR category 1A/1B; or releases a Group 1 carcinogen.
 *  - MODERATE: allowed but with a mandatory health warning, a health-based restriction or
 *              partial ban, an IARC Group 2B classification, or consistent signals from
 *              large human studies.
 *  - LOW:      allowed and judged safe within limits by EFSA / SCCS; minor issues such as
 *              allergy, sensitivity or a laxative effect.
 *  - SAFE:     no concern identified. Anything not listed is treated as "no known risk".
 *
 * General information, not medical advice. Re-check when regulators publish new opinions.
 */
data class RiskRule(val risk: Risk, val name: String, val note: Bilingual, val source: String)

object FoodAdditives {

    private fun r(risk: Risk, name: String, en: String, ar: String, source: String) =
        RiskRule(risk, name, Bilingual(en, ar), source)

    private val southampton = Bilingual(
        "EU label warning: may affect activity and attention in children",
        "تحذير إلزامي في أوروبا: قد يؤثر على نشاط الأطفال وتركيزهم",
    )
    private val nitrosamines = Bilingual(
        "Can form cancer-causing nitrosamines",
        "قد يكوّن مركّبات النيتروزامين المسرطنة",
    )
    private val sulphite = Bilingual("Can trigger asthma; must be labelled as an allergen", "قد يسبب الربو، ويجب ذكره كمسبّب للحساسية")
    private val phosphate = Bilingual("High phosphate intake; EFSA set a group limit", "استهلاك عالٍ للفوسفات، حدّدت EFSA سقفًا له")
    private val emulsifier = Bilingual("Linked to heart and gut risks in large studies", "مرتبط بمخاطر على القلب والأمعاء في دراسات كبيرة")
    private val benzoate = Bilingual("Can form benzene with vitamin C", "قد يكوّن البنزين مع فيتامين C")
    private val caramel4mei = Bilingual("May contain 4-MEI, a possible carcinogen", "قد يحتوي على 4-MEI، مادة يُحتمل أنها مسرطنة")
    private val polyol = Bilingual("Can have a laxative effect in large amounts", "قد يسبب تأثيرًا مليّنًا بكميات كبيرة")
    private val safeEfsa = Bilingual("Safe within EFSA limits", "آمن ضمن حدود EFSA")
    private val noRisk = Bilingual("No known risk", "لا خطر معروف")

    /** Keyed by lowercase E-number as Open Food Facts writes it, without the "en:" prefix, e.g. "e250". */
    val rules: Map<String, RiskRule> = mapOf(
        // ---- High ----
        "e171" to r(Risk.HIGH, "Titanium dioxide", "Banned in EU food: DNA damage can't be ruled out", "محظور في أغذية أوروبا: لا يمكن استبعاد ضرره على الحمض النووي", "EFSA 2021 · EU Reg. 2022/63"),
        "e127" to r(Risk.HIGH, "Erythrosine", "Banned in US food: caused cancer in rats", "محظور في أغذية أمريكا: سبّب السرطان لدى الفئران", "FDA 2025"),
        "e924" to r(Risk.HIGH, "Potassium bromate", "Not allowed in EU food; possible carcinogen", "غير مسموح في أغذية أوروبا، يُحتمل أنه مسرطن", "IARC 2B · EU not authorised"),
        "e249" to RiskRule(Risk.HIGH, "Potassium nitrite", nitrosamines, "IARC 2A (2010)"),
        "e250" to RiskRule(Risk.HIGH, "Sodium nitrite", nitrosamines, "IARC 2A (2010)"),
        "e251" to RiskRule(Risk.HIGH, "Sodium nitrate", nitrosamines, "IARC 2A (2010)"),
        "e252" to RiskRule(Risk.HIGH, "Potassium nitrate", nitrosamines, "IARC 2A (2010)"),
        // ---- Moderate ----
        "e102" to RiskRule(Risk.MODERATE, "Tartrazine", southampton, "EU Reg. 1333/2008 Annex V"),
        "e104" to RiskRule(Risk.MODERATE, "Quinoline yellow", southampton, "EU Reg. 1333/2008 Annex V"),
        "e110" to RiskRule(Risk.MODERATE, "Sunset yellow", southampton, "EU Reg. 1333/2008 Annex V"),
        "e122" to RiskRule(Risk.MODERATE, "Carmoisine", southampton, "EU Reg. 1333/2008 Annex V"),
        "e124" to RiskRule(Risk.MODERATE, "Ponceau 4R", southampton, "EU Reg. 1333/2008 Annex V"),
        "e129" to RiskRule(Risk.MODERATE, "Allura red", southampton, "EU Reg. 1333/2008 Annex V"),
        "e320" to r(Risk.MODERATE, "BHA", "Possible carcinogen", "مادة يُحتمل أنها مسرطنة", "IARC 2B"),
        "e951" to r(Risk.MODERATE, "Aspartame", "Possible carcinogen; safe below 40 mg/kg a day", "يُحتمل أنه مسرطن، آمن دون 40 ملغ/كغ يوميًا", "IARC 2B · JECFA 2023"),
        "e952" to r(Risk.MODERATE, "Cyclamate", "Banned in the US since 1969, allowed in the EU", "محظور في أمريكا منذ 1969، مسموح في أوروبا", "FDA 1969 · EFSA"),
        "e150c" to RiskRule(Risk.MODERATE, "Ammonia caramel", caramel4mei, "IARC 2B (4-MEI)"),
        "e150d" to RiskRule(Risk.MODERATE, "Sulphite ammonia caramel", caramel4mei, "IARC 2B (4-MEI)"),
        "e407" to r(Risk.MODERATE, "Carrageenan", "Linked to breast cancer risk in a large study", "مرتبط بخطر سرطان الثدي في دراسة كبيرة", "NutriNet-Santé, PLoS Med 2024"),
        "e407a" to r(Risk.MODERATE, "Processed seaweed", "Linked to breast cancer risk in a large study", "مرتبط بخطر سرطان الثدي في دراسة كبيرة", "NutriNet-Santé, PLoS Med 2024"),
        "e471" to r(Risk.MODERATE, "Mono- and diglycerides", "Linked to heart disease and cancer risk; source may be animal", "مرتبط بأمراض القلب والسرطان، وقد يكون مصدره حيوانيًا", "BMJ 2023 · PLoS Med 2024"),
        "e433" to RiskRule(Risk.MODERATE, "Polysorbate 80", emulsifier, "BMJ 2023"),
        "e466" to RiskRule(Risk.MODERATE, "Carboxymethyl cellulose", emulsifier, "BMJ 2023"),
        "e210" to RiskRule(Risk.MODERATE, "Benzoic acid", benzoate, "EFSA 2016"),
        "e211" to RiskRule(Risk.MODERATE, "Sodium benzoate", benzoate, "EFSA 2016"),
        "e212" to RiskRule(Risk.MODERATE, "Potassium benzoate", benzoate, "EFSA 2016"),
        "e220" to RiskRule(Risk.MODERATE, "Sulphur dioxide", sulphite, "EU Reg. 1169/2011"),
        "e221" to RiskRule(Risk.MODERATE, "Sodium sulphite", sulphite, "EU Reg. 1169/2011"),
        "e222" to RiskRule(Risk.MODERATE, "Sodium bisulphite", sulphite, "EU Reg. 1169/2011"),
        "e223" to RiskRule(Risk.MODERATE, "Sodium metabisulphite", sulphite, "EU Reg. 1169/2011"),
        "e224" to RiskRule(Risk.MODERATE, "Potassium metabisulphite", sulphite, "EU Reg. 1169/2011"),
        "e228" to RiskRule(Risk.MODERATE, "Potassium bisulphite", sulphite, "EU Reg. 1169/2011"),
        "e338" to RiskRule(Risk.MODERATE, "Phosphoric acid", phosphate, "EFSA 2019"),
        "e339" to RiskRule(Risk.MODERATE, "Sodium phosphates", phosphate, "EFSA 2019"),
        "e340" to RiskRule(Risk.MODERATE, "Potassium phosphates", phosphate, "EFSA 2019"),
        "e341" to RiskRule(Risk.MODERATE, "Calcium phosphates", phosphate, "EFSA 2019"),
        "e450" to RiskRule(Risk.MODERATE, "Diphosphates", phosphate, "EFSA 2019"),
        "e451" to RiskRule(Risk.MODERATE, "Triphosphates", phosphate, "EFSA 2019"),
        "e452" to RiskRule(Risk.MODERATE, "Polyphosphates", phosphate, "EFSA 2019"),
        // ---- Low ----
        "e321" to RiskRule(Risk.LOW, "BHT", safeEfsa, "EFSA 2012"),
        "e319" to RiskRule(Risk.LOW, "TBHQ", safeEfsa, "EFSA 2016"),
        "e950" to RiskRule(Risk.LOW, "Acesulfame K", safeEfsa, "EFSA 2025"),
        "e954" to RiskRule(Risk.LOW, "Saccharin", safeEfsa, "EFSA 2024"),
        "e955" to r(Risk.LOW, "Sucralose", "Safe at current uses; still being studied", "آمن بالاستخدامات الحالية، ولا يزال قيد الدراسة", "EFSA 2026"),
        "e621" to r(Risk.LOW, "MSG", "Some people are sensitive to it", "بعض الأشخاص يتحسسون منه", "EFSA 2017"),
        "e120" to r(Risk.LOW, "Carmine", "Possible allergen, made from insects", "قد يسبب الحساسية، مصدره حشرات", "EFSA 2015"),
        "e133" to RiskRule(Risk.LOW, "Brilliant blue", safeEfsa, "EFSA 2010"),
        "e202" to RiskRule(Risk.LOW, "Potassium sorbate", safeEfsa, "EFSA 2015"),
        "e385" to RiskRule(Risk.LOW, "EDTA", safeEfsa, "EFSA"),
        "e420" to RiskRule(Risk.LOW, "Sorbitol", polyol, "EU Reg. 1169/2011"),
        "e421" to RiskRule(Risk.LOW, "Mannitol", polyol, "EU Reg. 1169/2011"),
        "e965" to RiskRule(Risk.LOW, "Maltitol", polyol, "EU Reg. 1169/2011"),
        "e967" to RiskRule(Risk.LOW, "Xylitol", polyol, "EU Reg. 1169/2011"),
        // ---- Safe ----
        "e300" to RiskRule(Risk.SAFE, "Vitamin C", noRisk, "EFSA 2015"),
        "e322" to RiskRule(Risk.SAFE, "Lecithins", noRisk, "EFSA 2017"),
        "e330" to RiskRule(Risk.SAFE, "Citric acid", noRisk, "EFSA"),
        "e440" to RiskRule(Risk.SAFE, "Pectins", noRisk, "EFSA 2017"),
        "e412" to RiskRule(Risk.SAFE, "Guar gum", noRisk, "EFSA 2017"),
        "e415" to RiskRule(Risk.SAFE, "Xanthan gum", noRisk, "EFSA 2017"),
        "e160a" to RiskRule(Risk.SAFE, "Carotenes", noRisk, "EFSA 2012"),
    )

    fun find(tag: String): Pair<String, RiskRule?> {
        val code = tag.substringAfter(':').lowercase()
        return code to rules[code]
    }
}

object CosmeticIngredients {

    private fun r(risk: Risk, name: String, en: String, ar: String, source: String) =
        RiskRule(risk, name, Bilingual(en, ar), source)

    private val bannedEndocrine = Bilingual("Banned in the EU: possible hormone disruptor", "محظور في أوروبا: يُحتمل أنه يخلّ بالهرمونات")
    private val restrictedEndocrine = Bilingual("Restricted in the EU: possible hormone disruptor", "مقيّد في أوروبا: يُحتمل أنه يخلّ بالهرمونات")
    private val formaldehyde = Bilingual("Releases formaldehyde, a known carcinogen", "يطلق الفورمالديهايد، وهو مادة مسرطنة معروفة")
    private val bannedReprotoxic = Bilingual("Banned in the EU: may harm fertility", "محظور في أوروبا: قد يضرّ بالخصوبة")
    private val siloxane = Bilingual("EU ban from 2027: builds up in the environment", "محظور في أوروبا من 2027: يتراكم في البيئة")
    private val safeSccs = Bilingual("Safe within EU limits", "آمن ضمن الحدود الأوروبية")
    private val irritant = Bilingual("Can dry or irritate skin", "قد يجفّف البشرة أو يهيّجها")
    private val allergen = Bilingual("Common allergen", "مسبّب شائع للحساسية")

    /**
     * Ordered list: the first rule whose key matches wins, so specific names come before
     * names they contain (e.g. "isobutylparaben" before "butylparaben"). Keys are lowercase INCI.
     */
    val rules: List<Pair<String, RiskRule>> = listOf(
        // ---- High ----
        "isopropylparaben" to RiskRule(Risk.HIGH, "Isopropylparaben", bannedEndocrine, "EU Reg. 358/2014"),
        "isobutylparaben" to RiskRule(Risk.HIGH, "Isobutylparaben", bannedEndocrine, "EU Reg. 358/2014"),
        "phenylparaben" to RiskRule(Risk.HIGH, "Phenylparaben", bannedEndocrine, "EU Reg. 358/2014"),
        "benzylparaben" to RiskRule(Risk.HIGH, "Benzylparaben", bannedEndocrine, "EU Reg. 358/2014"),
        "pentylparaben" to RiskRule(Risk.HIGH, "Pentylparaben", bannedEndocrine, "EU Reg. 358/2014"),
        "4-methylbenzylidene camphor" to RiskRule(Risk.HIGH, "4-MBC", bannedEndocrine, "EU Reg. 2024/996"),
        "triclosan" to r(Risk.HIGH, "Triclosan", "Banned from US antiseptic soaps; restricted in the EU", "محظور في الصابون المطهّر بأمريكا، ومقيّد في أوروبا", "FDA 2016 · EU Reg. 2024/996"),
        "cyclotetrasiloxane" to r(Risk.HIGH, "Cyclotetrasiloxane (D4)", "Banned in EU cosmetics: may harm fertility", "محظور في مستحضرات التجميل الأوروبية: قد يضرّ بالخصوبة", "EU CosIng Annex II"),
        "formaldehyde" to r(Risk.HIGH, "Formaldehyde", "Banned in EU cosmetics: known carcinogen", "محظور في مستحضرات التجميل الأوروبية: مادة مسرطنة", "IARC 1 · EU CMR 1B"),
        "dmdm hydantoin" to RiskRule(Risk.HIGH, "DMDM hydantoin", formaldehyde, "IARC 1 (formaldehyde)"),
        "quaternium-15" to RiskRule(Risk.HIGH, "Quaternium-15", formaldehyde, "IARC 1 (formaldehyde)"),
        "imidazolidinyl urea" to RiskRule(Risk.HIGH, "Imidazolidinyl urea", formaldehyde, "IARC 1 (formaldehyde)"),
        "diazolidinyl urea" to RiskRule(Risk.HIGH, "Diazolidinyl urea", formaldehyde, "IARC 1 (formaldehyde)"),
        "bronopol" to RiskRule(Risk.HIGH, "Bronopol", formaldehyde, "IARC 1 (formaldehyde)"),
        "2-bromo-2-nitropropane" to RiskRule(Risk.HIGH, "Bronopol", formaldehyde, "IARC 1 (formaldehyde)"),
        "butylphenyl methylpropional" to RiskRule(Risk.HIGH, "Lilial", bannedReprotoxic, "EU Reg. 2021/1902"),
        "trimethylbenzoyl diphenylphosphine oxide" to RiskRule(Risk.HIGH, "TPO", bannedReprotoxic, "EU Reg. 2025/877"),
        "dimethyltolylamine" to RiskRule(Risk.HIGH, "DMTA", bannedReprotoxic, "EU Reg. 2025/877"),
        "dibutyl phthalate" to RiskRule(Risk.HIGH, "Dibutyl phthalate", bannedReprotoxic, "EU CosIng Annex II"),
        "hydroquinone" to r(Risk.HIGH, "Hydroquinone", "Banned in EU skin products", "محظور في منتجات البشرة الأوروبية", "EU CosIng Annex II"),
        "coal tar" to r(Risk.HIGH, "Coal tar", "Known carcinogen", "مادة مسرطنة معروفة", "IARC 1"),
        "talc" to r(Risk.HIGH, "Talc", "Probably carcinogenic, mainly as a powder", "يُرجّح أنه مسرطن، خاصة على شكل بودرة", "IARC 2A (2024)"),
        // ---- Moderate ----
        "butylparaben" to RiskRule(Risk.MODERATE, "Butylparaben", restrictedEndocrine, "EU Reg. 1004/2014"),
        "propylparaben" to RiskRule(Risk.MODERATE, "Propylparaben", restrictedEndocrine, "EU Reg. 1004/2014"),
        "oxybenzone" to RiskRule(Risk.MODERATE, "Oxybenzone", restrictedEndocrine, "EU Reg. 2022/1176"),
        "benzophenone-3" to RiskRule(Risk.MODERATE, "Benzophenone-3", restrictedEndocrine, "EU Reg. 2022/1176"),
        "homosalate" to RiskRule(Risk.MODERATE, "Homosalate", restrictedEndocrine, "EU Reg. 2022/2195"),
        "ethylhexyl methoxycinnamate" to r(Risk.MODERATE, "Octinoxate", "Possible hormone disruptor", "يُحتمل أنه يخلّ بالهرمونات", "EU ED priority list 2019"),
        "octinoxate" to r(Risk.MODERATE, "Octinoxate", "Possible hormone disruptor", "يُحتمل أنه يخلّ بالهرمونات", "EU ED priority list 2019"),
        "octocrylene" to r(Risk.MODERATE, "Octocrylene", "Can break down into benzophenone", "قد يتحلل إلى البنزوفينون", "EU Reg. 2022/1176 · IARC 2B"),
        "methylchloroisothiazolinone" to r(Risk.MODERATE, "Methylchloroisothiazolinone", "Strong allergen; banned in EU leave-on products", "مسبّب قوي للحساسية، محظور في المنتجات التي لا تُشطف", "EU Reg. 2016/1198"),
        "methylisothiazolinone" to r(Risk.MODERATE, "Methylisothiazolinone", "Strong allergen; banned in EU leave-on products", "مسبّب قوي للحساسية، محظور في المنتجات التي لا تُشطف", "EU Reg. 2016/1198"),
        "parfum" to RiskRule(Risk.MODERATE, "Parfum (fragrance)", allergen, "EU Reg. 2023/1545"),
        "fragrance" to RiskRule(Risk.MODERATE, "Fragrance", allergen, "EU Reg. 2023/1545"),
        "cyclopentasiloxane" to RiskRule(Risk.MODERATE, "Cyclopentasiloxane (D5)", siloxane, "EU Reg. 2024/1328"),
        "cyclohexasiloxane" to RiskRule(Risk.MODERATE, "Cyclohexasiloxane (D6)", siloxane, "EU Reg. 2024/1328"),
        "cyclomethicone" to RiskRule(Risk.MODERATE, "Cyclomethicone", siloxane, "EU Reg. 2024/1328"),
        "butylated hydroxyanisole" to r(Risk.MODERATE, "BHA", "Possible carcinogen; safe up to 0.07%", "يُحتمل أنه مسرطن، آمن حتى 0.07%", "IARC 2B · SCCS 2026"),
        "bha" to r(Risk.MODERATE, "BHA", "Possible carcinogen; safe up to 0.07%", "يُحتمل أنه مسرطن، آمن حتى 0.07%", "IARC 2B · SCCS 2026"),
        "resorcinol" to RiskRule(Risk.MODERATE, "Resorcinol", restrictedEndocrine, "EU CosIng Annex III · ED list 2019"),
        "toluene" to r(Risk.MODERATE, "Toluene", "May harm fertility; limited in nail products", "قد يضرّ بالخصوبة، مقيّد في منتجات الأظافر", "EU CLP Repr. 2"),
        "diethyl phthalate" to r(Risk.MODERATE, "Diethyl phthalate", "Possible hormone disruptor; under study", "يُحتمل أنه يخلّ بالهرمونات، قيد الدراسة", "Under study"),
        // ---- Low ----
        "butylated hydroxytoluene" to RiskRule(Risk.LOW, "BHT", safeSccs, "SCCS 2021"),
        "bht" to RiskRule(Risk.LOW, "BHT", safeSccs, "SCCS 2021"),
        "methylparaben" to RiskRule(Risk.LOW, "Methylparaben", safeSccs, "EU Reg. 1004/2014"),
        "ethylparaben" to RiskRule(Risk.LOW, "Ethylparaben", safeSccs, "EU Reg. 1004/2014"),
        "phenoxyethanol" to r(Risk.LOW, "Phenoxyethanol", "Safe up to 1%; irritant at high doses", "آمن حتى 1%، مهيّج بجرعات عالية", "SCCS 2016"),
        "kojic acid" to RiskRule(Risk.LOW, "Kojic acid", safeSccs, "EU Reg. 2024/996"),
        "sodium lauryl sulfate" to RiskRule(Risk.LOW, "Sodium lauryl sulfate", irritant, "CIR review"),
        "sodium laureth sulfate" to RiskRule(Risk.LOW, "Sodium laureth sulfate", irritant, "CIR review"),
        "aluminum chlorohydrate" to RiskRule(Risk.LOW, "Aluminium chlorohydrate", safeSccs, "SCCS 2020"),
        "aluminium chlorohydrate" to RiskRule(Risk.LOW, "Aluminium chlorohydrate", safeSccs, "SCCS 2020"),
        "paraffinum liquidum" to r(Risk.LOW, "Mineral oil", "Cosmetic grade is safe; may clog pores", "الدرجة التجميلية آمنة، وقد تسدّ المسام", "EU CosIng"),
        "mineral oil" to r(Risk.LOW, "Mineral oil", "Cosmetic grade is safe; may clog pores", "الدرجة التجميلية آمنة، وقد تسدّ المسام", "EU CosIng"),
        "titanium dioxide" to r(Risk.LOW, "Titanium dioxide", "Avoid breathing in sprays and loose powders", "تجنّب استنشاقه في البخاخات والبودرة", "EU Reg. 2021/1902"),
        "peg-" to r(Risk.LOW, "PEG compound", "May contain impurities", "قد يحتوي على شوائب", "CIR review"),
    )

    private val safeNote = Bilingual("No known risk", "لا خطر معروف")

    fun classify(ingredient: String): RiskRule {
        val n = ingredient.lowercase().trim()
        val tokens = n.split(Regex("[^a-z0-9-]+")).filter { it.isNotBlank() }
        for ((key, rule) in rules) {
            val hit = if (key.length <= 4 && !key.endsWith("-")) tokens.contains(key) else n.contains(key)
            if (hit) return rule
        }
        return RiskRule(Risk.SAFE, ingredient.trim().replaceFirstChar { it.uppercase() }, safeNote, "")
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

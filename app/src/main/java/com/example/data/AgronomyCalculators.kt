package com.example.data

import com.example.model.AreaUnit

data class IrrigationResult(
    val estimatedMoisturePercent: Int,
    val suggestedTiming: String,
    val frequencyDays: Int,
    val estimatedWaterLitersPerAcre: Int,
    val totalWaterLiters: Int,
    val rainNote: String,
    val savingTips: List<String>,
)

data class FertilizerResult(
    val nitrogenKg: Int,
    val phosphorusKg: Int,
    val potassiumKg: Int,
    val categories: List<String>,
    val schedule: List<String>,
    val organicAlternatives: List<String>,
    val advisoryNote: String,
)

data class CropStage(
    val titleEn: String,
    val titleTe: String,
    val dayRange: String,
    val activityEn: String,
    val activityTe: String,
    val category: String,
)

data class CropGuide(
    val nameEn: String,
    val nameTe: String,
    val durationDays: Int,
    val stages: List<CropStage>,
    val harvestTipEn: String,
    val harvestTipTe: String,
)

object AgronomyCalculators {

    val supportedCrops = listOf("Paddy (Rice)", "Cotton", "Chilli", "Tomato", "Maize", "Groundnut", "Turmeric")
    val soilTypes = listOf("Black Soil", "Red Soil", "Loamy Soil", "Sandy Soil", "Clay Soil")
    val growthStages = listOf("Seedling", "Vegetative", "Flowering", "Fruiting / Grain Fill", "Maturity")

    fun estimateIrrigation(
        crop: String,
        soilType: String,
        growthStage: String,
        fieldSize: Double,
        unit: AreaUnit,
        daysSinceLastIrrigation: Int,
        rainProbability: Int,
        tempC: Double,
    ): IrrigationResult {
        val acres = (fieldSize * unit.toAcres).coerceAtLeast(0.05)

        val baseRetention = when (soilType) {
            "Clay Soil" -> 76
            "Black Soil" -> 72
            "Loamy Soil" -> 64
            "Red Soil" -> 54
            else -> 42
        }
        val dailyLoss = when {
            tempC >= 36 -> 11
            tempC >= 30 -> 8
            tempC >= 24 -> 6
            else -> 4
        }
        val stageDemand = when (growthStage) {
            "Flowering", "Fruiting / Grain Fill" -> 1.25
            "Vegetative" -> 1.05
            "Maturity" -> 0.7
            else -> 0.85
        }
        val rainBonus = if (rainProbability >= 60) 18 else if (rainProbability >= 30) 8 else 0
        val simulatedMoisture = (baseRetention - (daysSinceLastIrrigation * dailyLoss * stageDemand).toInt() + rainBonus)
            .coerceIn(15, 95)

        val baseLitersPerAcre = when (crop) {
            "Paddy (Rice)" -> 48000
            "Turmeric" -> 28000
            "Tomato", "Chilli" -> 18000
            "Cotton", "Maize" -> 22000
            else -> 16000
        }
        val adjustedPerAcre = (baseLitersPerAcre * stageDemand * (if (simulatedMoisture < 45) 1.15 else 0.9)).toInt()
        val totalWater = (adjustedPerAcre * acres).toInt()

        val freqDays = when {
            crop == "Paddy (Rice)" -> 3
            soilType == "Sandy Soil" -> 3
            soilType == "Red Soil" -> 5
            soilType == "Black Soil" || soilType == "Clay Soil" -> 8
            else -> 6
        }

        val rainNote = when {
            rainProbability >= 60 -> "Rain is likely ($rainProbability%). Delay irrigation until rainfall passes and recheck soil moisture."
            rainProbability >= 30 -> "Moderate chance of rain ($rainProbability%). Reduce irrigation volume slightly today."
            else -> "Low rain chance ($rainProbability%). Proceed on your planned schedule if top soil feels dry."
        }

        val timing = if (simulatedMoisture >= 68 || rainProbability >= 60) {
            "Hold irrigation for now; recheck in 24–48 hours."
        } else {
            "Early morning (6:00 AM – 8:30 AM) or late evening (after 5:00 PM)."
        }

        val tips = listOf(
            "Use drip or furrow irrigation where practical to cut evaporation loss.",
            "Apply organic mulch between rows to keep soil cooler and retain moisture.",
            "Check soil 4–6 inches below the surface before turning on the pump.",
        )

        return IrrigationResult(
            estimatedMoisturePercent = simulatedMoisture,
            suggestedTiming = timing,
            frequencyDays = freqDays,
            estimatedWaterLitersPerAcre = adjustedPerAcre,
            totalWaterLiters = totalWater,
            rainNote = rainNote,
            savingTips = tips,
        )
    }

    fun estimateFertilizer(
        crop: String,
        fieldSize: Double,
        unit: AreaUnit,
        soilType: String,
        growthStage: String,
        hasSoilTest: Boolean,
    ): FertilizerResult {
        val acres = (fieldSize * unit.toAcres).coerceAtLeast(0.05)
        // Reference baseline kg/acre ranges (general agronomic reference; soil test required for exact dosing)
        val (nBase, pBase, kBase) = when (crop) {
            "Paddy (Rice)" -> Triple(48.0, 24.0, 24.0)
            "Cotton" -> Triple(40.0, 20.0, 20.0)
            "Chilli" -> Triple(50.0, 25.0, 30.0)
            "Tomato" -> Triple(45.0, 25.0, 25.0)
            "Maize" -> Triple(50.0, 25.0, 20.0)
            "Groundnut" -> Triple(12.0, 25.0, 20.0)
            else -> Triple(50.0, 25.0, 40.0)
        }
        val soilFactor = when (soilType) {
            "Sandy Soil" -> 1.1
            "Clay Soil" -> 0.95
            else -> 1.0
        }
        val stageFactor = when (growthStage) {
            "Seedling" -> 0.30
            "Vegetative" -> 0.45
            "Flowering" -> 0.35
            "Fruiting / Grain Fill" -> 0.20
            else -> 0.0
        }

        val n = (nBase * acres * soilFactor * (if (hasSoilTest) 0.95 else 1.0) * (if (stageFactor > 0) 1.0 else 0.0)).toInt()
        val p = (pBase * acres * (if (stageFactor > 0) 1.0 else 0.0)).toInt()
        val k = (kBase * acres * (if (stageFactor > 0) 1.0 else 0.0)).toInt()

        val advisory = if (hasSoilTest) {
            "Approximate seasonal nutrient reference adjusted for your soil type. Fine-tune exact bags using your soil-health card and local agronomist."
        } else {
            "General reference range only — a lab soil test is recommended before applying synthetic fertilizers to avoid over-application and extra cost."
        }

        return FertilizerResult(
            nitrogenKg = n,
            phosphorusKg = p,
            potassiumKg = k,
            categories = listOf(
                "Nitrogen source (e.g., Urea / Neem-coated Urea category)",
                "Phosphorus source (e.g., SSP or DAP category)",
                "Potassium source (e.g., MOP or Sulphate of Potash category)",
            ),
            schedule = listOf(
                "Basal stage: Apply full phosphorus + part of potassium & nitrogen before sowing/transplanting.",
                "Vegetative stage: Split remaining nitrogen top-dressing when soil has adequate moisture.",
                "Flowering stage: Supplement potassium only if deficiency signs appear or soil test suggests it.",
            ),
            organicAlternatives = listOf(
                "Well-decomposed farmyard manure (FYM) or compost during land preparation.",
                "Vermicompost or neem cake to improve soil microbial health and organic carbon.",
                "Biofertilizers such as Azospirillum, PSB, or Rhizobium (for Groundnut).",
            ),
            advisoryNote = advisory,
        )
    }

    val cropGuides: List<CropGuide> = listOf(
        CropGuide(
            nameEn = "Paddy (Rice)",
            nameTe = "వరి (ధాన్యం)",
            durationDays = 125,
            stages = listOf(
                CropStage("Land Preparation", "భూమి తయారీ", "Day 1–10", "Plough, puddle, level field and incorporate organic manure.", "దుక్కి దున్ని, భూమిని చదును చేసి సేంద్రియ ఎరువు కలపండి.", "general"),
                CropStage("Seed Selection & Nursery", "విత్తన ఎంపిక & నారుమడి", "Day 11–30", "Use certified healthy seeds; raise nursery with drainage.", "ధృవీకరించిన విత్తనాలు ఎంచుకొని నారుమడిని సిద్ధం చేయండి.", "general"),
                CropStage("Transplanting", "నాట్లు వేయడం", "Day 31–40", "Transplant 2–3 seedlings per hill at recommended spacing.", "సరైన దూరంలో 2–3 మొక్కలను నాటండి.", "irrigation"),
                CropStage("Active Vegetative", "పెరుగుదల దశ", "Day 41–70", "Maintain shallow water, control weeds, watch for leaf folder.", "తేలికపాటి నీరు ఉంచి కలుపు నియంత్రించండి.", "fertilizer"),
                CropStage("Flowering & Panicle", "పూత దశ", "Day 71–95", "Avoid moisture stress; monitor for blast and stem borer.", "నీటి లోటు లేకుండా చూసి అగ్గి తెగులును గమనించండి.", "disease"),
                CropStage("Grain Filling", "గింజ కట్టు దశ", "Day 96–115", "Keep soil moist until milky stage completes.", "గింజ గట్టిపడే వరకు తేమ ఉండేలా చూడండి.", "irrigation"),
                CropStage("Harvesting", "కోత దశ", "Day 116–125", "Drain field 10 days before harvest; cut when 80% panicles turn golden.", "80% కంకులు బంగారు రంగులోకి వచ్చాక కోయండి.", "harvest"),
            ),
            harvestTipEn = "Harvest when grains are firm and dry to ~20% moisture, then sun-dry cleanly before storage.",
            harvestTipTe = "గింజలు గట్టిపడ్డాక కోసి, నిల్వ చేసే ముందు బాగా ఆరబెట్టండి."
        ),
        CropGuide(
            nameEn = "Cotton",
            nameTe = "పత్తి",
            durationDays = 160,
            stages = listOf(
                CropStage("Land Preparation", "భూమి తయారీ", "Day 1–10", "Deep summer ploughing and apply compost/FYM.", "లోతు దుక్కి దున్ని పశువుల ఎరువు వేయండి.", "general"),
                CropStage("Sowing", "విత్తడం", "Day 11–20", "Sow certified seed at proper spacing after adequate moisture.", "సరైన తేమ ఉన్నప్పుడు ధృవీకరించిన విత్తనాలు విత్తండి.", "general"),
                CropStage("Germination & Thinning", "మొలక దశ", "Day 21–35", "Ensure uniform stand; gap-fill weak spots.", "మొలకలు సమానంగా వచ్చేలా చూడండి.", "general"),
                CropStage("Vegetative Growth", "పెరుగుదల దశ", "Day 36–75", "Inter-cultivation for weed control and top dressing.", "కలుపు తీసి పైపాటు ఎరువు వేయండి.", "fertilizer"),
                CropStage("Square & Flowering", "పూత దశ", "Day 76–115", "Use pheromone traps; watch for bollworm and whitefly.", "పురుగుల ఉధృతిని గమనించండి.", "disease"),
                CropStage("Boll Development", "కాయ పెరుగుదల", "Day 116–145", "Maintain balanced moisture to prevent boll drop.", "కాయలు రాలకుండా సరైన తేమ ఉంచండి.", "irrigation"),
                CropStage("Picking / Harvest", "పత్తి తీయడం", "Day 146–160", "Pick clean, dry open bolls in morning hours.", "ఆరిన కాయలను ఉదయం వేళల్లో తీయండి.", "harvest"),
            ),
            harvestTipEn = "Separate stained cotton from clean white cotton to preserve market grade.",
            harvestTipTe = "మంచి ధర కోసం శుభ్రమైన పత్తిని వేరుగా నిల్వ చేయండి."
        ),
        CropGuide(
            nameEn = "Chilli",
            nameTe = "మిరప",
            durationDays = 150,
            stages = listOf(
                CropStage("Land Preparation", "భూమి తయారీ", "Day 1–10", "Prepare raised beds with good drainage and organic matter.", "నీరు నిలవకుండా బోదెలు వేసి సేంద్రియ ఎరువు కలపండి.", "general"),
                CropStage("Nursery & Transplanting", "నారు & నాట్లు", "Day 11–40", "Transplant 30–35 day vigorous seedlings in the evening.", "బలమైన నారును సాయంత్రం నాటండి.", "irrigation"),
                CropStage("Vegetative Stage", "పెరుగుదల దశ", "Day 41–70", "Keep beds weed-free; check undersides of leaves for thrips/mites.", "ఆకుల కింద తామరపురుగులను పరిశీలించండి.", "disease"),
                CropStage("Flowering", "పూత దశ", "Day 71–100", "Consistent light irrigation avoids flower drop.", "పూత రాలకుండా తగిన నీరు పెట్టండి.", "irrigation"),
                CropStage("Fruiting", "కాయ దశ", "Day 101–135", "Monitor for fruit rot and leaf spot after humid spells.", "తేమ ఎక్కువైతే మచ్చ తెగులు గమనించండి.", "disease"),
                CropStage("Harvesting", "కోత దశ", "Day 136–150", "Pick green or fully ripe red pods as targeted for market.", "మార్కెట్ అవసరాన్ని బట్టి పచ్చి లేదా ఎర్ర కాయలు కోయండి.", "harvest"),
            ),
            harvestTipEn = "Dry red chillies on clean tarpaulins to avoid aflatoxin contamination.",
            harvestTipTe = "ఎర్ర మిర్చిని శుభ్రమైన పట్టాలపై ఆరబెట్టండి."
        ),
        CropGuide(
            nameEn = "Tomato",
            nameTe = "టమాటా",
            durationDays = 110,
            stages = listOf(
                CropStage("Land Preparation", "భూమి తయారీ", "Day 1–8", "Raised beds with compost and good aeration.", "సేంద్రియ ఎరువుతో బోదెలు సిద్ధం చేయండి.", "general"),
                CropStage("Transplanting", "నాట్లు వేయడం", "Day 9–25", "Space plants for airflow to reduce blight risk.", "గాలి ఆడేలా సరైన దూరంలో నాటండి.", "irrigation"),
                CropStage("Vegetative & Staking", "పెరుగుదల & కట్టేపని", "Day 26–45", "Stake tall varieties and prune lower leaves touching soil.", "మొక్కలకు ఊతం కట్టి కింది ఆకులు తొలగించండి.", "general"),
                CropStage("Flowering", "పూత దశ", "Day 46–65", "Avoid wetting foliage late in the evening.", "సాయంత్రం ఆకులు తడవకుండా నీరు పెట్టండి.", "irrigation"),
                CropStage("Fruit Setting", "కాయ కట్టు దశ", "Day 66–95", "Inspect for early blight, leaf curl, and fruit borer.", "ఆకు మచ్చ, ముడత లక్షణాలను గమనించండి.", "disease"),
                CropStage("Harvesting", "కోత దశ", "Day 96–110", "Pick at breaker stage for longer transport shelf life.", "రవాణాకు సరిపడా దశలో కోయండి.", "harvest"),
            ),
            harvestTipEn = "Store crates in shade immediately after picking to reduce bruising and water loss.",
            harvestTipTe = "కోసిన వెంటనే నీడలో ఉంచి ప్యాక్ చేయండి."
        ),
        CropGuide(
            nameEn = "Maize",
            nameTe = "మొక్కజొన్న",
            durationDays = 105,
            stages = listOf(
                CropStage("Land Preparation", "భూమి తయారీ", "Day 1–7", "Fine tilth with organic manure incorporated.", "సేంద్రియ ఎరువుతో భూమిని దున్నండి.", "general"),
                CropStage("Sowing", "విత్తడం", "Day 8–15", "Line sowing ensures uniform sunlight and weeding ease.", "వరుసల్లో విత్తితే పెరుగుదల సమానంగా ఉంటుంది.", "general"),
                CropStage("Knee-High Stage", "పెరుగుదల దశ", "Day 16–40", "Weed early and monitor whorl for fall armyworm.", "మొదటి నుండే పురుగులను గమనించండి.", "disease"),
                CropStage("Tasseling & Silking", "పూత దశ", "Day 41–70", "Critical irrigation stage; prevent drought stress.", "ఈ దశలో నీటి కొరత రాకుండా చూడండి.", "irrigation"),
                CropStage("Grain Filling", "గింజ దశ", "Day 71–95", "Avoid waterlogging; support lodging-prone stalks.", "నీరు నిలవకుండా చూడండి.", "irrigation"),
                CropStage("Harvesting", "కోత దశ", "Day 96–105", "Harvest when husks turn dry and kernels are hard.", "పొట్ట ఆరి గింజ గట్టిపడ్డాక కోయండి.", "harvest"),
            ),
            harvestTipEn = "Shell and sun-dry kernels properly before bagging to prevent storage pests.",
            harvestTipTe = "నిల్వ చేసే ముందు గింజలను బాగా ఆరబెట్టండి."
        ),
    )
}

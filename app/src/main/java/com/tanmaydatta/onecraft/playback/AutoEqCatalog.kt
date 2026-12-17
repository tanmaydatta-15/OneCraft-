package com.tanmaydatta.onecraft.playback

import kotlin.math.roundToInt

/**
 * Offline compact 15-band ISO AutoEq catalog tuned for OneCraft's 15-band graphic equalizer
 * (25, 40, 63, 100, 160, 250, 400, 630, 1k, 1.6k, 2.5k, 4k, 6.3k, 10k, 16k Hz).
 */
data class AutoEqProfile(
    val id: String,
    val brand: String,
    val model: String,
    val category: String,
    val target: String,
    val bandLevelsDb: List<Float>
)

object AutoEqCatalog {
    val profiles: List<AutoEqProfile> = listOf(
        AutoEqProfile(
            id = "harman_over_ear_2018",
            brand = "Harman",
            model = "OE 2018 Reference Target",
            category = "Target Curve",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(3.5f, 3.2f, 2.5f, 1.4f, 0.2f, -0.5f, 0.0f, 0.4f, 0.8f, 1.4f, 2.2f, 2.6f, 1.5f, 0.4f, -0.5f)
        ),
        AutoEqProfile(
            id = "harman_iem_2019",
            brand = "Harman",
            model = "IE 2019v2 Target",
            category = "Target Curve",
            target = "Harman IE 2019",
            bandLevelsDb = listOf(4.2f, 3.6f, 2.4f, 1.0f, -0.2f, -0.6f, 0.0f, 0.6f, 1.5f, 2.4f, 3.2f, 2.5f, 1.0f, 0.2f, -0.8f)
        ),
        AutoEqProfile(
            id = "sony_wh1000xm5",
            brand = "Sony",
            model = "WH-1000XM5 (ANC On)",
            category = "Over-Ear ANC",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(-2.4f, -3.5f, -4.8f, -5.2f, -3.6f, -1.8f, 0.4f, 1.8f, 2.6f, 3.4f, 3.8f, 4.2f, 2.0f, 0.8f, 1.5f)
        ),
        AutoEqProfile(
            id = "sony_wh1000xm4",
            brand = "Sony",
            model = "WH-1000XM4 (ANC On)",
            category = "Over-Ear ANC",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(-1.8f, -3.2f, -4.5f, -5.0f, -3.8f, -2.0f, 0.6f, 1.4f, 2.2f, 2.8f, 3.5f, 4.0f, 1.5f, -0.5f, 1.2f)
        ),
        AutoEqProfile(
            id = "sony_wf1000xm5",
            brand = "Sony",
            model = "WF-1000XM5",
            category = "TWS Earbuds",
            target = "Harman IE 2019",
            bandLevelsDb = listOf(-0.6f, -1.0f, -1.8f, -2.2f, -1.4f, -0.4f, 0.8f, 1.4f, 1.8f, 2.6f, 3.2f, 3.8f, 2.4f, 1.6f, 0.5f)
        ),
        AutoEqProfile(
            id = "apple_airpods_pro_2",
            brand = "Apple",
            model = "AirPods Pro (2nd Gen)",
            category = "TWS Earbuds",
            target = "Harman IE 2019",
            bandLevelsDb = listOf(1.4f, 1.2f, 0.6f, -0.5f, -1.0f, -0.8f, 0.0f, 0.5f, 1.2f, 2.0f, 1.8f, 1.2f, -1.6f, 1.0f, 1.8f)
        ),
        AutoEqProfile(
            id = "apple_airpods_max",
            brand = "Apple",
            model = "AirPods Max",
            category = "Over-Ear ANC",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(0.8f, 0.5f, -0.4f, -1.2f, -0.8f, 0.0f, 0.5f, 0.8f, 1.0f, 1.8f, 3.2f, 3.8f, 1.4f, -0.8f, 0.6f)
        ),
        AutoEqProfile(
            id = "samsung_galaxy_buds2_pro",
            brand = "Samsung",
            model = "Galaxy Buds2 Pro",
            category = "TWS Earbuds",
            target = "Harman IE 2019",
            bandLevelsDb = listOf(-0.5f, -0.8f, -1.2f, -1.4f, -0.6f, 0.2f, 0.8f, 1.0f, 0.6f, 0.0f, -0.8f, -2.2f, -3.5f, -1.8f, 0.4f)
        ),
        AutoEqProfile(
            id = "sennheiser_hd600",
            brand = "Sennheiser",
            model = "HD 600",
            category = "Open-Back Studio",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(5.8f, 5.2f, 3.8f, 1.8f, 0.4f, -0.6f, -0.4f, -0.2f, 0.2f, 0.0f, -1.0f, -1.8f, 0.6f, 1.2f, 2.4f)
        ),
        AutoEqProfile(
            id = "sennheiser_hd650",
            brand = "Sennheiser",
            model = "HD 650 / HD 6XX",
            category = "Open-Back Studio",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(5.4f, 4.6f, 3.0f, 1.0f, -0.4f, -1.2f, -0.6f, 0.0f, 0.4f, 0.8f, 1.0f, 1.4f, 2.0f, 1.8f, 2.6f)
        ),
        AutoEqProfile(
            id = "sennheiser_hd800s",
            brand = "Sennheiser",
            model = "HD 800 S",
            category = "Open-Back Reference",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(5.2f, 4.4f, 3.2f, 1.6f, 0.4f, -0.5f, 0.2f, 0.8f, 1.2f, 2.2f, 1.6f, -1.8f, -4.4f, -2.0f, 1.4f)
        ),
        AutoEqProfile(
            id = "beyerdynamic_dt770_80",
            brand = "Beyerdynamic",
            model = "DT 770 Pro (80 Ohm)",
            category = "Closed-Back Studio",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(1.2f, 0.6f, -0.4f, -0.8f, 0.5f, 2.4f, 1.6f, 0.4f, 0.0f, 0.6f, 1.8f, -1.4f, -4.8f, -3.6f, 0.8f)
        ),
        AutoEqProfile(
            id = "beyerdynamic_dt990_250",
            brand = "Beyerdynamic",
            model = "DT 990 Pro (250 Ohm)",
            category = "Open-Back Studio",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(4.2f, 3.4f, 1.8f, -0.4f, -1.6f, -1.8f, -0.6f, 0.4f, 1.0f, 1.6f, 2.0f, -1.2f, -5.6f, -4.4f, -1.0f)
        ),
        AutoEqProfile(
            id = "audiotechnica_m50x",
            brand = "Audio-Technica",
            model = "ATH-M50x",
            category = "Closed-Back Studio",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(0.8f, 0.2f, -0.8f, -2.0f, -1.8f, -0.6f, 1.2f, 1.6f, 1.2f, 0.4f, -0.8f, -2.4f, -2.8f, -1.4f, 1.0f)
        ),
        AutoEqProfile(
            id = "moondrop_blessing_3",
            brand = "Moondrop",
            model = "Blessing 3",
            category = "Hybrid IEM",
            target = "Harman IE 2019",
            bandLevelsDb = listOf(2.0f, 1.8f, 1.4f, 0.8f, 0.4f, 0.2f, 0.4f, 0.2f, -0.2f, -0.6f, -1.2f, -0.8f, 0.8f, 0.4f, -1.2f)
        ),
        AutoEqProfile(
            id = "moondrop_chu_2",
            brand = "Moondrop",
            model = "Chu II",
            category = "Dynamic IEM",
            target = "Harman IE 2019",
            bandLevelsDb = listOf(0.8f, 0.6f, 0.2f, -0.4f, -0.6f, -0.2f, 0.4f, 0.6f, 0.4f, -0.4f, -1.0f, -1.4f, -0.6f, 0.8f, 0.4f)
        ),
        AutoEqProfile(
            id = "truthear_zero_red",
            brand = "Truthear",
            model = "x Crinacle ZERO:RED",
            category = "Dual-DD IEM",
            target = "Harman IE 2019",
            bandLevelsDb = listOf(2.2f, 1.8f, 1.0f, 0.2f, -0.2f, 0.0f, 0.4f, 0.4f, 0.2f, 0.6f, 1.2f, 0.6f, -0.4f, 0.8f, 1.2f)
        ),
        AutoEqProfile(
            id = "hifiman_sundara",
            brand = "HiFiMAN",
            model = "Sundara (2020)",
            category = "Planar Open-Back",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(5.2f, 4.2f, 2.8f, 1.2f, 0.2f, -0.2f, -0.6f, -0.8f, -1.0f, 1.4f, 2.2f, 0.4f, -1.8f, -1.2f, 0.6f)
        ),
        AutoEqProfile(
            id = "bose_qc45",
            brand = "Bose",
            model = "QuietComfort 45",
            category = "Over-Ear ANC",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(1.2f, 0.8f, -0.6f, -1.8f, -1.2f, 0.0f, 0.8f, 1.0f, 0.6f, 0.2f, -1.2f, -2.6f, -3.4f, -2.0f, 0.4f)
        ),
        AutoEqProfile(
            id = "koss_porta_pro",
            brand = "Koss",
            model = "Porta Pro",
            category = "On-Ear Classic",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(3.8f, 2.2f, -0.6f, -3.2f, -3.8f, -2.4f, 0.0f, 1.2f, 1.8f, 2.8f, 3.6f, 4.2f, 3.0f, 2.2f, 3.2f)
        ),
        AutoEqProfile(
            id = "focal_clear",
            brand = "Focal",
            model = "Clear OG",
            category = "Open-Back Reference",
            target = "Harman OE 2018",
            bandLevelsDb = listOf(4.2f, 3.2f, 1.8f, 0.2f, -0.8f, -1.0f, -0.2f, -0.6f, -1.4f, -0.2f, 1.2f, 0.4f, -1.2f, -0.8f, 1.2f)
        ),
        AutoEqProfile(
            id = "oneplus_buds_pro_2",
            brand = "OnePlus",
            model = "Buds Pro 2",
            category = "TWS Earbuds",
            target = "Harman IE 2019",
            bandLevelsDb = listOf(-1.2f, -1.8f, -2.6f, -2.8f, -1.8f, -0.6f, 0.6f, 1.4f, 1.8f, 1.2f, 0.2f, -1.8f, -3.0f, -1.4f, 0.8f)
        )
    )

    fun search(query: String): List<AutoEqProfile> {
        val cleaned = query.trim().lowercase()
        if (cleaned.isEmpty()) return profiles
        val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        return profiles.filter { profile ->
            val haystack = "${profile.brand} ${profile.model} ${profile.category} ${profile.target}".lowercase()
            tokens.all { haystack.contains(it) }
        }
    }

    fun findByName(name: String): AutoEqProfile? {
        if (name.isBlank()) return null
        return profiles.firstOrNull {
            it.id.equals(name, ignoreCase = true) ||
                "${it.brand} ${it.model}".equals(name, ignoreCase = true) ||
                it.model.equals(name, ignoreCase = true)
        }
    }

    fun resampleBandCurve(sourceBands: List<Float>, targetCount: Int = EqualizerSpec.BAND_COUNT): List<Float> {
        if (sourceBands.size == targetCount) return sourceBands.map { EqualizerSpec.clampDb(it) }
        if (sourceBands.isEmpty()) return List(targetCount) { 0f }
        return List(targetCount) { idx ->
            val pos = idx.toFloat() * (sourceBands.lastIndex.coerceAtLeast(1)) / (targetCount - 1).coerceAtLeast(1)
            val lo = pos.toInt().coerceIn(0, sourceBands.lastIndex)
            val hi = (lo + 1).coerceIn(0, sourceBands.lastIndex)
            val frac = pos - lo
            val interpolated = sourceBands[lo] + (sourceBands[hi] - sourceBands[lo]) * frac
            EqualizerSpec.clampDb((interpolated * 10f).roundToInt() / 10f)
        }
    }
}

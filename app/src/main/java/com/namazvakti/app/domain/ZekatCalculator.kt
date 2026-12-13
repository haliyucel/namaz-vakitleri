package com.namazvakti.app.domain

enum class NisapBasis(val label: String, val grams: Double) {
    GOLD("Altın Nisabı (80,18 gr)", 80.18),
    SILVER("Gümüş Nisabı (561,2 gr)", 561.2)
}

data class ZekatInput(
    val goldGrams: Double = 0.0,
    val goldPricePerGram: Double = 3200.0,
    val silverGrams: Double = 0.0,
    val silverPricePerGram: Double = 40.0,
    val cashTl: Double = 0.0,
    val foreignCurrencyTl: Double = 0.0,
    val tradeAndReceivablesTl: Double = 0.0,
    val debtsTl: Double = 0.0,
    val nisapBasis: NisapBasis = NisapBasis.GOLD,
    val fitrePerPerson: Double = 180.0,
    val householdCount: Int = 1
)

data class ZekatResult(
    val totalAssets: Double,
    val debts: Double,
    val netWealth: Double,
    val nisapThreshold: Double,
    val isZekatRequired: Boolean,
    val zekatAmount: Double,
    val fitreTotal: Double,
    val grandTotal: Double
)

/**
 * Hanefi / Diyanet standard Zekat (2.5% above 80.18g gold or 561.2g silver nisap)
 * and Fitre (Fıtır Sadakası) calculator.
 */
object ZekatCalculator {

    const val GOLD_NISAP_GRAMS = 80.18
    const val SILVER_NISAP_GRAMS = 561.2
    const val ZEKAT_RATE = 0.025

    private val TURKISH_THOUSANDS_REGEX = Regex("^\\d{1,3}(\\.\\d{3})+$")

    /**
     * Parses Turkish-formatted monetary / weight strings safely:
     * - "300.000" -> 300000.0 (thousands dot)
     * - "300.000,50" -> 300000.5 (thousands dot + decimal comma)
     * - "80,18" or "80.18" -> 80.18
     */
    fun parseTurkishAmount(raw: String): Double {
        val cleaned = raw.trim().replace(" ", "")
        if (cleaned.isBlank()) return 0.0
        val normalized = when {
            cleaned.contains(',') -> {
                val lastComma = cleaned.lastIndexOf(',')
                val intPart = cleaned.substring(0, lastComma).replace(".", "").replace(",", "")
                val fracPart = cleaned.substring(lastComma + 1).replace(".", "").replace(",", "")
                if (fracPart.isEmpty()) intPart else "$intPart.$fracPart"
            }
            TURKISH_THOUSANDS_REGEX.matches(cleaned) -> cleaned.replace(".", "")
            cleaned.count { it == '.' } > 1 -> cleaned.replace(".", "")
            else -> cleaned
        }
        return normalized.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    }

    fun calculate(input: ZekatInput): ZekatResult {
        val goldValue = input.goldGrams.coerceAtLeast(0.0) * input.goldPricePerGram.coerceAtLeast(0.0)
        val silverValue = input.silverGrams.coerceAtLeast(0.0) * input.silverPricePerGram.coerceAtLeast(0.0)
        val cash = input.cashTl.coerceAtLeast(0.0)
        val fx = input.foreignCurrencyTl.coerceAtLeast(0.0)
        val trade = input.tradeAndReceivablesTl.coerceAtLeast(0.0)
        val debts = input.debtsTl.coerceAtLeast(0.0)

        val totalAssets = goldValue + silverValue + cash + fx + trade
        val netWealth = (totalAssets - debts).coerceAtLeast(0.0)

        val nisapThreshold = when (input.nisapBasis) {
            NisapBasis.GOLD -> GOLD_NISAP_GRAMS * input.goldPricePerGram.coerceAtLeast(0.0)
            NisapBasis.SILVER -> SILVER_NISAP_GRAMS * input.silverPricePerGram.coerceAtLeast(0.0)
        }

        val isRequired = nisapThreshold > 0.0 && netWealth >= nisapThreshold
        val zekatAmount = if (isRequired) netWealth * ZEKAT_RATE else 0.0
        val fitreTotal = input.fitrePerPerson.coerceAtLeast(0.0) * input.householdCount.coerceAtLeast(0)

        return ZekatResult(
            totalAssets = totalAssets,
            debts = debts,
            netWealth = netWealth,
            nisapThreshold = nisapThreshold,
            isZekatRequired = isRequired,
            zekatAmount = zekatAmount,
            fitreTotal = fitreTotal,
            grandTotal = zekatAmount + fitreTotal
        )
    }
}

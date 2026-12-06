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

package network.flop.go.app.ui

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * FLOP planck formatting (18 decimals) with Indonesian grouping ("12.345,678").
 * null / blank input renders as an em dash.
 */
object FormatFlop {

    private val ID: Locale = Locale("id", "ID")
    private const val DECIMALS = 18

    private fun symbols(): DecimalFormatSymbols = DecimalFormatSymbols(ID).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }

    /** Parses planck (may be null/blank/plain integer string). Returns null when unusable. */
    private fun planckToBigDecimal(planck: String?): BigDecimal? {
        if (planck.isNullOrBlank()) return null
        val cleaned = planck.trim().removePrefix("-")
        if (cleaned.isEmpty()) return null
        val bd = try {
            BigDecimal(cleaned)
        } catch (e: NumberFormatException) {
            null
        }
        return bd
    }

    /** Converts planck to FLOP units (divide by 10^18), returns null on unusable input. */
    private fun planckToFlopDecimal(planck: String?): BigDecimal? {
        val bd = planckToBigDecimal(planck) ?: return null
        return bd.movePointLeft(DECIMALS)
    }

    /** Full form: exact 18 decimals, grouped Indonesian style, e.g. "12.345,678000000000000000". */
    fun planckToFlop(planck: String?): String {
        val flop = planckToFlopDecimal(planck) ?: return "—"
        val df = DecimalFormat("#,##0.################0", symbols())
        return df.format(flop)
    }

    /** Compact form with Indonesian suffixes: rb (ribu), jt (juta), M (miliar). */
    fun compact(planck: String?): String {
        val flop = planckToFlopDecimal(planck) ?: return "—"
        val abs = flop.abs()
        return when {
            abs >= BigDecimal(1_000_000_000) -> trimTrailingZeroes(flop.movePointLeft(9), 2) + " M"
            abs >= BigDecimal(1_000_000) -> trimTrailingZeroes(flop.movePointLeft(6), 2) + " jt"
            abs >= BigDecimal(10_000) -> trimTrailingZeroes(flop.movePointLeft(3), 1) + " rb"
            else -> trimTrailingZeroes(flop, 3)
        }
    }

    /** Whole FLOP count (Long from faucet limits) formatted with Indonesian grouping. */
    fun wholeFlop(amount: Long?): String {
        if (amount == null) return "—"
        val df = DecimalFormat("#,##0", symbols())
        return df.format(BigDecimal(amount))
    }

    private fun trimTrailingZeroes(value: BigDecimal, maxDecimals: Int): String {
        val df = DecimalFormat("0.######", symbols())
        df.maximumFractionDigits = maxDecimals
        df.roundingMode = RoundingMode.DOWN
        return df.format(value)
    }
}

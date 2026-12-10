package cn.campus.ledger.data

import java.math.BigDecimal

object Money {
    private val amountPattern = Regex("[0-9]{1,8}(\\.[0-9]{1,2})?")

    fun parse(raw: String): Long {
        require(amountPattern.matches(raw))
        val cents = raw.toBigDecimal().movePointRight(2).longValueExact()
        require(cents > 0)
        return cents
    }

    fun format(cents: Long): String = BigDecimal.valueOf(cents, 2).toPlainString()
}

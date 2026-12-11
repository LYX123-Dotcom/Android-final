package cn.campus.ledger.data

import java.math.BigDecimal

/** 金额工具：内部一律用整数分，界面显示时才转成元字符串。 */
object Money {
    private val amountPattern = Regex("[0-9]{1,8}(\\.[0-9]{1,2})?")

    /** 元字符串转分：正数、最多 8 位整数 + 2 位小数，非法输入由调用方提示。 */
    fun parse(raw: String): Long {
        require(amountPattern.matches(raw))
        val cents = raw.toBigDecimal().movePointRight(2).longValueExact()
        require(cents > 0)
        return cents
    }

    fun format(cents: Long): String = BigDecimal.valueOf(cents, 2).toPlainString()
}

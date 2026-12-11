package cn.campus.ledger.overview

import cn.campus.ledger.data.Bill

/**
 * 月度汇总：一次遍历同时算出收入、支出和各自的分类排行。
 * 排行按金额降序，金额相同按分类名排序，保证结果稳定。
 */
class MonthReport(val bills: List<Bill>) {
    val income: Long
    val expense: Long
    val incomeRanking: List<Map.Entry<String, Long>>
    val expenseRanking: List<Map.Entry<String, Long>>

    init {
        val incomeByCategory = mutableMapOf<String, Long>()
        val expenseByCategory = mutableMapOf<String, Long>()
        var incoming = 0L
        var outgoing = 0L
        for (bill in bills) {
            if (bill.income) {
                incoming += bill.cents
                incomeByCategory.merge(bill.category, bill.cents, Long::plus)
            } else {
                outgoing += bill.cents
                expenseByCategory.merge(bill.category, bill.cents, Long::plus)
            }
        }
        income = incoming
        expense = outgoing
        incomeRanking = rank(incomeByCategory)
        expenseRanking = rank(expenseByCategory)
    }

    private fun rank(categories: Map<String, Long>) =
        categories.entries.sortedWith(
            compareByDescending<Map.Entry<String, Long>> { it.value }.thenBy { it.key }
        )
}

package cn.campus.ledger.overview;

import cn.campus.ledger.data.Bill;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class MonthReport {
    final List<Bill> bills;
    final List<Map.Entry<String, Long>> incomeRanking;
    final List<Map.Entry<String, Long>> expenseRanking;
    final long income, expense;

    MonthReport(List<Bill> bills) {
        this.bills = bills;
        long incoming = 0, outgoing = 0;
        Map<String, Long> incomeByCategory = new HashMap<>();
        Map<String, Long> expenseByCategory = new HashMap<>();
        for (Bill bill : bills) {
            if (bill.income) {
                incoming += bill.cents;
                incomeByCategory.merge(bill.category, bill.cents, Long::sum);
            } else {
                outgoing += bill.cents;
                expenseByCategory.merge(bill.category, bill.cents, Long::sum);
            }
        }
        income = incoming;
        expense = outgoing;
        incomeRanking = rankedCategories(incomeByCategory);
        expenseRanking = rankedCategories(expenseByCategory);
    }

    private static List<Map.Entry<String, Long>> rankedCategories(Map<String, Long> byCategory) {
        List<Map.Entry<String, Long>> ranking = new ArrayList<>(byCategory.entrySet());
        ranking.sort(Map.Entry.<String, Long>comparingByValue().reversed()
                .thenComparing(Map.Entry.comparingByKey()));
        return ranking;
    }
}

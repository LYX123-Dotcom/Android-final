package cn.campus.ledger.overview;

import android.os.Bundle;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import cn.campus.ledger.MainActivity;
import cn.campus.ledger.R;
import cn.campus.ledger.data.Bill;
import cn.campus.ledger.data.Money;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StatsPage extends MonthlyPage {
    private MonthReport report;

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        return inflater.inflate(R.layout.monthly_stats, parent, false);
    }

    @Override public void onViewCreated(View page, Bundle state) {
        MainActivity host = (MainActivity) requireActivity();
        RadioGroup mode = page.findViewById(R.id.stats_mode);
        mode.check(host.isShowingIncomeStats() ? R.id.stats_income : R.id.stats_expenses);
        mode.setOnCheckedChangeListener((group, button) -> {
            host.setShowingIncomeStats(button == R.id.stats_income);
            if (report != null) showStats();
        });
    }

    @Override protected void display(MonthReport loaded) {
        report = loaded;
        showStats();
    }

    @Override public void onDestroyView() {
        report = null;
        super.onDestroyView();
    }

    private void showStats() {
        View page = requireView();
        boolean income = ((MainActivity) requireActivity()).isShowingIncomeStats();
        String kind = income ? "收入" : "支出";
        long total = income ? report.income : report.expense;
        List<Map.Entry<String, Long>> ranking = income ? report.incomeRanking : report.expenseRanking;
        text(page, R.id.stats_total_label, "当月总" + kind + "（元）");
        text(page, R.id.stats_total, Money.format(total));
        text(page, R.id.stats_empty, "本月暂无" + kind);
        page.findViewById(R.id.stats_scroll).scrollTo(0, 0);
        page.findViewById(R.id.stats_empty).setVisibility(total == 0 ? View.VISIBLE : View.GONE);
        page.findViewById(R.id.stats_charts).setVisibility(total == 0 ? View.GONE : View.VISIBLE);
        LinearLayout list = page.findViewById(R.id.ranking);
        list.removeAllViews();
        if (total == 0) return;

        text(page, R.id.stats_distribution_label, kind + "分布");
        text(page, R.id.stats_trend_label, "每日" + kind + "走势（元）");
        CategoryRing ring = page.findViewById(R.id.category_ring);
        ring.show(ranking, total);
        NumberFormat percent = NumberFormat.getPercentInstance(Locale.CHINA);
        percent.setMaximumFractionDigits(1);
        for (Map.Entry<String, Long> category : ranking) {
            double share = (double) category.getValue() / total;
            View row = getLayoutInflater().inflate(R.layout.stat_category_row, list, false);
            text(row, R.id.category_name, category.getKey());
            text(row, R.id.category_sum, "¥" + Money.format(category.getValue()));
            text(row, R.id.category_share, percent.format(share));
            GradientDrawable marker = new GradientDrawable();
            marker.setShape(GradientDrawable.OVAL);
            marker.setColor(CategoryRing.categoryColor(requireContext(), category.getKey()));
            row.findViewById(R.id.category_marker).setBackground(marker);
            list.addView(row);
        }
        showTrend(page, income, kind);
    }

    private void showTrend(View page, boolean income, String kind) {
        YearMonth month = selectedMonth();
        LocalDate today = LocalDate.now();
        long[] daily = new long[month.lengthOfMonth()];
        int lastDay = month.equals(YearMonth.from(today)) ? today.getDayOfMonth() : daily.length;
        for (Bill bill : report.bills) {
            if (bill.income != income) continue;
            int day = LocalDate.parse(bill.day).getDayOfMonth();
            daily[day - 1] += bill.cents;
            lastDay = Math.max(lastDay, day);
        }

        int peak = 0;
        for (int index = 1; index < lastDay; index++) {
            if (daily[index] > daily[peak]) peak = index;
        }
        String summary = "最高 " + (peak + 1) + " 日  ¥" + Money.format(daily[peak]);
        text(page, R.id.stats_peak, summary);
        DailyTrend trend = page.findViewById(R.id.daily_trend);
        trend.setContentDescription("每日" + kind + "折线图。1 日至 " + lastDay + " 日。" + summary);
        trend.show(Arrays.copyOf(daily, lastDay), daily[peak]);
    }

    private static void text(View root, int id, String content) {
        ((TextView) root.findViewById(id)).setText(content);
    }
}

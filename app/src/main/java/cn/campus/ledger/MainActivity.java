package cn.campus.ledger;

import android.os.Bundle;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import cn.campus.ledger.budget.BudgetPage;
import cn.campus.ledger.overview.*;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class MainActivity extends FragmentActivity {
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA);
    private static final int[] TABS = {R.id.nav_ledger, R.id.nav_stats, R.id.nav_budget};
    private static final String[] TITLES = {"校园账本", "分类统计", "生活费预算"};
    private YearMonth month;
    private int tab;
    private boolean showingIncomeStats;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        month = state == null ? YearMonth.now() : YearMonth.parse(state.getString("month"));
        tab = state == null ? 0 : state.getInt("tab");
        showingIncomeStats = state != null && state.getBoolean("showingIncomeStats");
        setContentView(R.layout.activity_main);
        Ui.insets(findViewById(R.id.root));
        findViewById(R.id.previous).setOnClickListener(v -> moveMonth(-1));
        findViewById(R.id.next).setOnClickListener(v -> moveMonth(1));
        for (int i = 0; i < TABS.length; i++) {
            final int destination = i;
            findViewById(TABS[i]).setOnClickListener(v -> openTab(destination));
        }
        refreshHeader();
        if (getSupportFragmentManager().findFragmentById(R.id.content) == null) showPage();
    }

    public YearMonth selectedMonth() { return month; }

    public boolean isShowingIncomeStats() { return showingIncomeStats; }

    public void setShowingIncomeStats(boolean showingIncomeStats) {
        this.showingIncomeStats = showingIncomeStats;
    }

    private void moveMonth(int step) {
        month = month.plusMonths(step);
        refreshHeader();
        Fragment page = getSupportFragmentManager().findFragmentById(R.id.content);
        if (page instanceof MonthlyPage) ((MonthlyPage)page).reload();
        if (page instanceof BudgetPage) ((BudgetPage)page).reload();
    }

    private void openTab(int destination) {
        if (tab == destination) return;
        tab = destination;
        refreshHeader();
        showPage();
    }

    private void showPage() {
        Fragment page;
        switch (tab) {
            case 1: page = new StatsPage(); break;
            case 2: page = new BudgetPage(); break;
            default: page = new DetailsPage();
        }
        getSupportFragmentManager().beginTransaction().replace(R.id.content, page).commit();
    }

    private void refreshHeader() {
        ((TextView)findViewById(R.id.month)).setText(month.format(MONTH_LABEL));
        ((TextView)findViewById(R.id.page_title)).setText(TITLES[tab]);
        for (int i = 0; i < TABS.length; i++) {
            TextView nav = findViewById(TABS[i]);
            nav.setSelected(i == tab);
            nav.setBackgroundResource(i == tab ? R.drawable.active_tab : android.R.color.transparent);
        }
    }

    @Override public void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("month", month.toString());
        out.putInt("tab", tab);
        out.putBoolean("showingIncomeStats", showingIncomeStats);
    }
}

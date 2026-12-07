package cn.campus.ledger.overview;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import cn.campus.ledger.Ui;
import cn.campus.ledger.entry.EntryActivity;
import java.time.LocalDate;
import java.time.YearMonth;

public class DetailsPage extends MonthlyPage {
    private BillListAdapter adapter;
    private RecyclerView list;
    private YearMonth displayedMonth;

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        list = new RecyclerView(requireContext());
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        int spacing = Ui.dp(requireContext(), 16);
        list.setPadding(spacing, 0, spacing, spacing);
        list.setClipToPadding(false);
        adapter = new BillListAdapter(this::newEntry, id -> startActivity(
                new Intent(requireContext(), EntryActivity.class).putExtra(EntryActivity.BILL_ID, id)));
        list.setAdapter(adapter);
        return list;
    }

    private void newEntry() {
        YearMonth month = selectedMonth();
        LocalDate today = LocalDate.now();
        LocalDate date = month.equals(YearMonth.from(today)) ? today : month.atDay(1);
        startActivity(new Intent(requireContext(), EntryActivity.class)
                .putExtra(EntryActivity.DEFAULT_DAY, date.toString()));
    }

    @Override protected void display(MonthReport report) {
        adapter.show(report);
        if (!selectedMonth().equals(displayedMonth)) list.scrollToPosition(0);
        displayedMonth = selectedMonth();
    }

    @Override public void onDestroyView() {
        list.setAdapter(null);
        list = null;
        adapter = null;
        super.onDestroyView();
    }
}

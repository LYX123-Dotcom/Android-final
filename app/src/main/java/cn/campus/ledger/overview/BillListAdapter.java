package cn.campus.ledger.overview;

import android.view.*;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import cn.campus.ledger.R;
import cn.campus.ledger.Ui;
import cn.campus.ledger.data.Bill;
import cn.campus.ledger.data.Money;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.LongConsumer;

final class BillListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("M月d日  EEEE", Locale.CHINA);
    private final Runnable add;
    private final LongConsumer edit;
    private MonthReport report;

    BillListAdapter(Runnable add, LongConsumer edit) {
        this.add = add;
        this.edit = edit;
    }

    void show(MonthReport updated) {
        report = updated;
        notifyDataSetChanged();
    }

    @Override public int getItemCount() { return report == null ? 0 : report.bills.size() + 1; }
    @Override public int getItemViewType(int position) { return position == 0 ? 0 : 1; }

    @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (type == 0) return new Header(inflater.inflate(R.layout.ledger_header, parent, false));
        return new Row(inflater.inflate(R.layout.bill_row, parent, false));
    }

    @Override public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof Header) {
            Header header = (Header)holder;
            header.balance.setText(Money.format(report.income - report.expense));
            header.income.setText(Money.format(report.income));
            header.expense.setText(Money.format(report.expense));
            header.empty.setVisibility(report.bills.isEmpty() ? View.VISIBLE : View.GONE);
            return;
        }
        Row row = (Row)holder;
        Bill bill = report.bills.get(position - 1);
        boolean firstOfDay = position == 1 || !bill.day.equals(report.bills.get(position - 2).day);
        row.date.setVisibility(firstOfDay ? View.VISIBLE : View.GONE);
        if (firstOfDay) row.date.setText(LocalDate.parse(bill.day).format(DAY));
        row.category.setText(bill.category);
        row.note.setText(bill.note);
        row.note.setVisibility(bill.note.isEmpty() ? View.GONE : View.VISIBLE);
        row.amount.setText((bill.income ? "+¥" : "−¥") + Money.format(bill.cents));
        row.amount.setTextColor(row.amount.getContext().getColor(bill.income ? R.color.brand : R.color.ink));
        row.icon.setImageResource(categoryIcon(bill));
        int iconTint = row.icon.getContext().getColor(bill.income ? R.color.brand_tint : R.color.icon_tint);
        row.icon.setBackground(Ui.background(row.icon.getContext(), iconTint, 12));
        row.editable.setOnClickListener(v -> edit.accept(bill.id));
    }

    private static int categoryIcon(Bill bill) {
        if (bill.income) return R.drawable.ic_income;
        switch (bill.category) {
            case "餐饮": return R.drawable.ic_food;
            case "交通": return R.drawable.ic_commute;
            case "学习": return R.drawable.ic_study;
            case "日用": return R.drawable.ic_daily;
            default: return R.drawable.ic_other;
        }
    }

    private class Header extends RecyclerView.ViewHolder {
        final TextView balance, income, expense;
        final View empty;
        Header(View root) {
            super(root);
            balance = root.findViewById(R.id.balance);
            income = root.findViewById(R.id.month_income);
            expense = root.findViewById(R.id.month_expense);
            empty = root.findViewById(R.id.empty);
            root.findViewById(R.id.add).setOnClickListener(v -> add.run());
        }
    }

    private static class Row extends RecyclerView.ViewHolder {
        final TextView date, category, note, amount;
        final ImageView icon;
        final View editable;
        Row(View root) {
            super(root);
            date = root.findViewById(R.id.date_group);
            category = root.findViewById(R.id.bill_category);
            note = root.findViewById(R.id.bill_note);
            amount = root.findViewById(R.id.bill_amount);
            icon = root.findViewById(R.id.bill_icon);
            editable = root.findViewById(R.id.edit_row);
        }
    }
}

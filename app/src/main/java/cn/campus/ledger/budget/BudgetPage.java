package cn.campus.ledger.budget;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.fragment.app.Fragment;
import cn.campus.ledger.MainActivity;
import cn.campus.ledger.R;
import cn.campus.ledger.Ui;
import cn.campus.ledger.data.LedgerDao;
import cn.campus.ledger.data.LedgerDb;
import cn.campus.ledger.data.Money;
import java.time.LocalDate;
import java.time.YearMonth;

public class BudgetPage extends Fragment {
    private LedgerDao dao;
    private Long limit;
    private int requestNumber;

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        return inflater.inflate(R.layout.page_budget, parent, false);
    }

    @Override public void onViewCreated(View view, Bundle state) {
        dao = LedgerDb.get(requireContext());
        view.findViewById(R.id.edit_budget).setOnClickListener(v -> editBudget());
    }

    @Override public void onResume() {
        super.onResume();
        reload();
    }

    private YearMonth selectedMonth() {
        return ((MainActivity) requireActivity()).selectedMonth();
    }

    public void reload() {
        View root = getView();
        if (root == null) return;

        YearMonth month = selectedMonth();
        int request = ++requestNumber;
        root.findViewById(R.id.edit_budget).setEnabled(false);
        put(root, R.id.budget_label, "月预算");
        put(root, R.id.budget_result, "正在读取");
        put(root, R.id.budget_values, "");
        root.findViewById(R.id.daily_card).setVisibility(View.GONE);
        root.findViewById(R.id.budget_progress).setVisibility(View.GONE);
        LedgerDb.run(() -> new Amounts(dao.budget(month.toString()), dao.expenses(
                month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString())), amounts -> {
            if (request != requestNumber || getView() != root) return;
            showBudget(root, month, amounts);
        }, () -> {
            if (request == requestNumber && getView() == root) {
                put(root, R.id.budget_result, "读取失败");
                put(root, R.id.budget_values, "可切换月份后重试");
            }
        });
    }

    private void showBudget(View root, YearMonth month, Amounts amounts) {
        limit = amounts.limit;
        Button button = root.findViewById(R.id.edit_budget);
        button.setEnabled(true);
        button.setText(limit == null ? "设置预算" : "修改预算");

        ProgressBar progress = root.findViewById(R.id.budget_progress);
        if (limit == null) {
            put(root, R.id.budget_result, "尚未设置");
            put(root, R.id.budget_values, "本月已用 ¥" + Money.format(amounts.used));
            return;
        }

        long remaining = limit - amounts.used;
        String label = remaining < 0 ? "已超出预算" : remaining == 0 ? "预算已用完" : "剩余预算";
        put(root, R.id.budget_label, label);
        put(root, R.id.budget_result, "¥" + Money.format(Math.abs(remaining)));
        put(root, R.id.budget_values, "预算 ¥" + Money.format(limit) + "  ·  已用 ¥" + Money.format(amounts.used));
        progress.setVisibility(View.VISIBLE);
        progress.setProgress((int) Math.round(1000 * Math.min(1d, (double) amounts.used / limit)));
        progress.setContentDescription("预算使用进度");

        LocalDate today = LocalDate.now();
        if (month.equals(YearMonth.from(today))) {
            int days = month.lengthOfMonth() - today.getDayOfMonth() + 1;
            long dailyCents = Math.max(0, remaining) / days;
            root.findViewById(R.id.daily_card).setVisibility(View.VISIBLE);
            put(root, R.id.daily_allowance, "¥" + Money.format(dailyCents));
            put(root, R.id.daily_days, "剩余 " + days + " 天（含今天）");
        }
    }

    private void editBudget() {
        YearMonth month = selectedMonth();
        EditText input = new EditText(requireContext());
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("输入金额（元）");
        if (limit != null) input.setText(Money.format(limit));
        FrameLayout field = new FrameLayout(requireContext());
        int margin = Ui.dp(requireContext(), 24);
        field.setPadding(margin, 0, margin, 0);
        field.addView(input);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(month + " 生活费预算")
                .setView(field)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", null)
                .show();
        Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        save.setOnClickListener(v -> {
            long cents;
            try {
                cents = Money.parse(input.getText().toString().trim());
            } catch (IllegalArgumentException e) {
                input.setError("请输入大于零的金额，最多两位小数");
                return;
            }
            save.setEnabled(false);
            LedgerDb.run(() -> {
                dao.setBudget(new MonthlyBudget(month.toString(), cents));
                return true;
            }, saved -> {
                dialog.dismiss();
                reload();
            }, () -> {
                save.setEnabled(true);
                notifyUser("预算保存失败，请重试");
            });
        });
    }

    private void notifyUser(String text) {
        if (isAdded()) Toast.makeText(requireContext(), text, Toast.LENGTH_SHORT).show();
    }

    private static void put(View view, int id, String text) {
        ((TextView) view.findViewById(id)).setText(text);
    }

    private static class Amounts {
        final Long limit;
        final long used;

        Amounts(Long limit, long used) {
            this.limit = limit;
            this.used = used;
        }
    }
}

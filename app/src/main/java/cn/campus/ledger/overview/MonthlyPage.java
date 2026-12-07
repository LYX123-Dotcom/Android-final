package cn.campus.ledger.overview;

import android.content.Context;
import android.view.View;
import android.widget.Toast;
import androidx.fragment.app.Fragment;
import cn.campus.ledger.MainActivity;
import cn.campus.ledger.data.LedgerDao;
import cn.campus.ledger.data.LedgerDb;
import java.time.YearMonth;

public abstract class MonthlyPage extends Fragment {
    private int requestNumber;

    protected YearMonth selectedMonth() {
        return ((MainActivity)requireActivity()).selectedMonth();
    }

    @Override public void onResume() {
        super.onResume();
        reload();
    }

    public final void reload() {
        View root = getView();
        if (root == null) return;
        YearMonth month = selectedMonth();
        Context context = requireContext().getApplicationContext();
        int request = ++requestNumber;
        root.setVisibility(View.INVISIBLE);
        LedgerDb.run(() -> {
            LedgerDao dao = LedgerDb.get(context);
            return new MonthReport(dao.month(month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString()));
        }, report -> {
            if (request != requestNumber || root != getView()) return;
            display(report);
            root.setVisibility(View.VISIBLE);
        }, () -> {
            if (request != requestNumber || root != getView()) return;
            Toast.makeText(context, "账单读取失败，请切换月份重试", Toast.LENGTH_LONG).show();
        });
    }

    protected abstract void display(MonthReport report);
}

package cn.campus.ledger.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.OnConflictStrategy;
import cn.campus.ledger.budget.MonthlyBudget;
import java.util.List;

@Dao
public interface LedgerDao {
    @Query("SELECT * FROM bills ORDER BY day DESC, id DESC")
    List<Bill> all();

    // Half-open date range, e.g. 2026-11-01 to 2026-12-01.
    @Query("SELECT * FROM bills WHERE day >= :start AND day < :end ORDER BY day DESC, id DESC")
    List<Bill> month(String start, String end);

    @Query("SELECT * FROM bills WHERE id = :id")
    Bill bill(long id);

    @Insert long add(Bill bill);
    @Update int update(Bill bill);
    @Delete int remove(Bill bill);

    @Query("SELECT COALESCE(SUM(cents), 0) FROM bills WHERE income = 0 AND day >= :start AND day < :end")
    long expenses(String start, String end);

    @Query("SELECT cents FROM monthly_budgets WHERE month = :month")
    Long budget(String month);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void setBudget(MonthlyBudget budget);
}

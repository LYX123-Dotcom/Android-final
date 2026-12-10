package cn.campus.ledger.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import cn.campus.ledger.budget.MonthlyBudget

@Dao
interface LedgerDao {
    @Query("SELECT * FROM bills WHERE day >= :start AND day < :end ORDER BY day DESC, id DESC")
    fun month(start: String, end: String): List<Bill>

    @Query("SELECT * FROM bills WHERE id = :id")
    fun bill(id: Long): Bill?

    @Insert fun add(bill: Bill): Long
    @Update fun update(bill: Bill): Int
    @Delete fun remove(bill: Bill): Int

    @Query("SELECT COALESCE(SUM(cents), 0) FROM bills WHERE income = 0 AND day >= :start AND day < :end")
    fun expenses(start: String, end: String): Long

    @Query("SELECT cents FROM monthly_budgets WHERE month = :month")
    fun budget(month: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun setBudget(budget: MonthlyBudget)
}

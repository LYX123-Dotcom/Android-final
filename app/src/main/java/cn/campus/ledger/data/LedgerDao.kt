package cn.campus.ledger.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import cn.campus.ledger.budget.MonthlyBudget

/** 数据访问层：所有 SQL 集中在这里，写操作走后台线程调用。 */
@Dao
interface LedgerDao {
    /** 按月查询：起始含、结束不含，即 [月初, 下月初)，所以切月不会漏账或重复。 */
    @Query("SELECT * FROM bills WHERE day >= :start AND day < :end ORDER BY day DESC, id DESC")
    fun month(start: String, end: String): List<Bill>

    @Query("SELECT * FROM bills WHERE id = :id")
    fun bill(id: Long): Bill?

    @Insert fun add(bill: Bill): Long
    @Update fun update(bill: Bill): Int
    @Delete fun remove(bill: Bill): Int

    /** 当月支出合计：income = 0 只算支出；COALESCE 保证空月返回 0 而不是 null。 */
    @Query("SELECT COALESCE(SUM(cents), 0) FROM bills WHERE income = 0 AND day >= :start AND day < :end")
    fun expenses(start: String, end: String): Long

    @Query("SELECT cents FROM monthly_budgets WHERE month = :month")
    fun budget(month: String): Long?

    /** 保存预算：同一年月 REPLACE 覆盖，实现「修改预算」而不是追加新行。 */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun setBudget(budget: MonthlyBudget)
}

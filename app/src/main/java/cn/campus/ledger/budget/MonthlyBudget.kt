package cn.campus.ledger.budget

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 月度预算实体：month（yyyy-MM）为主键，一个月只有一条额度记录。 */
@Entity(tableName = "monthly_budgets")
data class MonthlyBudget(@PrimaryKey val month: String, val cents: Long)

package cn.campus.ledger.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey val month: String = "",
    var cents: Long = 0L
)

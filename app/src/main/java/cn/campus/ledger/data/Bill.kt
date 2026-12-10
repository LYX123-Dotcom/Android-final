package cn.campus.ledger.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    var income: Boolean = false,
    var cents: Long = 0,
    var day: String = "",
    var category: String = "",
    var note: String = ""
)

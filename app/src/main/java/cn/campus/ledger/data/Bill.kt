package cn.campus.ledger.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 账单实体：一行对应一笔收支。
 * cents 为整数分（18.50 元 = 1850），避免浮点误差；day 用 yyyy-MM-dd 存字符串。
 */
@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    var income: Boolean = false,
    var cents: Long = 0,
    var day: String = "",
    var category: String = "",
    var note: String = ""
)

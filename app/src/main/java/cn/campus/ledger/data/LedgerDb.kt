package cn.campus.ledger.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cn.campus.ledger.budget.MonthlyBudget
import java.util.concurrent.Executors

/**
 * Room 数据库单例：库名 campus-ledger.db，版本 4，含账单表和月度预算表。
 * 所有读写统一走 run()，在单线程后台执行、主线程回调，避免阻塞界面。
 */
@Database(entities = [Bill::class, MonthlyBudget::class], version = 4, exportSchema = false)
abstract class LedgerDb : RoomDatabase() {
    abstract fun dao(): LedgerDao

    companion object {
        private var instance: LedgerDb? = null
        private val worker = Executors.newSingleThreadExecutor()
        private val main = Handler(Looper.getMainLooper())

        /** 1/2/3 版统一升到 4：建预算表，并把组员分支旧表名 budgets 的数据迁进来。 */
        private fun addBudgetTable(fromVersion: Int) = object : Migration(fromVersion, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS monthly_budgets (
                        month TEXT NOT NULL PRIMARY KEY, cents INTEGER NOT NULL
                    )
                """.trimIndent())
                // The Kotlin team branch used 'budgets' for the same monthly data.
                val hasTeamBudgetTable = db.query(
                    "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'budgets'"
                ).use { it.moveToFirst() }
                if (hasTeamBudgetTable) {
                    db.execSQL("INSERT OR IGNORE INTO monthly_budgets SELECT month, cents FROM budgets")
                }
            }
        }

        @Synchronized
        fun get(context: Context): LedgerDao {
            val db = instance ?: Room.databaseBuilder(
                context.applicationContext, LedgerDb::class.java, "campus-ledger.db"
            ).addMigrations(addBudgetTable(1), addBudgetTable(2), addBudgetTable(3))
                .build()
                .also { instance = it }
            return db.dao()
        }

        /** 后台执行 job，结果 post 回主线程；异常走 onFailure，界面不至于卡死或崩掉。 */
        fun <T> run(job: () -> T, onSuccess: (T) -> Unit, onFailure: () -> Unit) {
            worker.execute {
                try {
                    val result = job()
                    main.post { onSuccess(result) }
                } catch (exception: Exception) {
                    Log.e("CampusLedger", "Database operation failed", exception)
                    main.post { onFailure() }
                }
            }
        }
    }
}

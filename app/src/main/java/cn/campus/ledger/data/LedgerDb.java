package cn.campus.ledger.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import cn.campus.ledger.budget.MonthlyBudget;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

@Database(entities = {Bill.class, MonthlyBudget.class}, version = 3, exportSchema = false)
public abstract class LedgerDb extends RoomDatabase {
    public abstract LedgerDao dao();
    private static LedgerDb instance;
    private static final ExecutorService worker = Executors.newSingleThreadExecutor();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final Migration MIGRATION_1_3 = new Migration(1, 3) {
        @Override public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE monthly_budgets (month TEXT NOT NULL PRIMARY KEY, cents INTEGER NOT NULL)");
        }
    };
    private static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override public void migrate(SupportSQLiteDatabase database) {
            // The active tables already match version 3. Preserve historical rows during the upgrade.
        }
    };

    public static synchronized LedgerDao get(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    LedgerDb.class, "campus-ledger.db").addMigrations(MIGRATION_1_3, MIGRATION_2_3).build();
        }
        return instance.dao();
    }

    public static <T> void run(Callable<T> job, Consumer<T> onSuccess, Runnable onFailure) {
        worker.execute(() -> {
            try {
                T result = job.call();
                main.post(() -> onSuccess.accept(result));
            } catch (Exception e) {
                Log.e("CampusLedger", "Database operation failed", e);
                main.post(onFailure);
            }
        });
    }
}

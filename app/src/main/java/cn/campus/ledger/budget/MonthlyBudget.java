package cn.campus.ledger.budget;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "monthly_budgets")
public class MonthlyBudget {
    @PrimaryKey @NonNull public final String month;
    public final long cents;

    public MonthlyBudget(@NonNull String month, long cents) {
        this.month = month;
        this.cents = cents;
    }
}

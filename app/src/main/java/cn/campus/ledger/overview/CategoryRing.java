package cn.campus.ledger.overview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import cn.campus.ledger.R;
import cn.campus.ledger.Ui;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CategoryRing extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private List<Map.Entry<String, Long>> ranking = new ArrayList<>();
    private long total;

    public CategoryRing(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(context, 19));
    }

    void show(List<Map.Entry<String, Long>> ranking, long total) {
        this.ranking = ranking;
        this.total = total;
        invalidate();
    }

    static int categoryColor(Context context, String name) {
        switch (name) {
            case "生活费":
            case "餐饮": return context.getColor(R.color.chart_food);
            case "交通": return context.getColor(R.color.chart_transport);
            case "兼职":
            case "学习": return context.getColor(R.color.chart_study);
            case "日用": return context.getColor(R.color.chart_daily);
            default: return context.getColor(R.color.chart_other);
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (total <= 0) return;

        float middleX = getWidth() / 2f;
        float middleY = getHeight() / 2f;
        float radius = (Math.min(getWidth(), getHeight()) - paint.getStrokeWidth()) / 2f - Ui.dp(getContext(), 2);
        if (radius <= 0) return;
        bounds.set(middleX - radius, middleY - radius, middleX + radius, middleY + radius);

        float start = -90;
        for (Map.Entry<String, Long> category : ranking) {
            float span = (float) (360d * category.getValue() / total);
            paint.setColor(categoryColor(getContext(), category.getKey()));
            canvas.drawArc(bounds, start, span, false, paint);
            start += span;
        }
    }
}

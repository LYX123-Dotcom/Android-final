package cn.campus.ledger.overview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.icu.text.CompactDecimalFormat;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import cn.campus.ledger.R;
import cn.campus.ledger.Ui;
import java.math.BigDecimal;
import java.util.Locale;

public class DailyTrend extends View {
    private static final int LEVELS = 3;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final Path area = new Path();
    private final int lineColor;
    private final int gridColor;
    private final int labelColor;
    private final int fillStart;
    private final int fillEnd;
    private final CompactDecimalFormat compact = CompactDecimalFormat.getInstance(
            Locale.CHINA, CompactDecimalFormat.CompactStyle.SHORT);
    private long[] daily = new long[0];
    private long step;

    public DailyTrend(Context context, AttributeSet attrs) {
        super(context, attrs);
        lineColor = context.getColor(R.color.brand);
        gridColor = context.getColor(R.color.outline);
        labelColor = context.getColor(R.color.muted);
        fillStart = context.getColor(R.color.chart_fill_start);
        fillEnd = context.getColor(R.color.chart_fill_end);
    }

    void show(long[] daily, long peak) {
        this.daily = daily;
        step = axisStep(peak);
        invalidate();
    }

    private static long axisStep(long peak) {
        double target = Math.max(1d, peak / (double) LEVELS);
        double base = Math.pow(10, Math.floor(Math.log10(target)));
        for (double multiple : new double[]{1, 2, 2.5, 5, 10}) {
            if (multiple * base >= target) return (long) Math.ceil(multiple * base);
        }
        return (long) Math.ceil(target);
    }

    private String formatAxis(long cents) {
        if (cents >= 1_000_000) return compact.format(cents / 100d);
        return BigDecimal.valueOf(cents, 2).stripTrailingZeros().toPlainString();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (daily.length == 0) return;

        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11,
                getResources().getDisplayMetrics()));
        paint.setTextAlign(Paint.Align.LEFT);
        String[] ticks = new String[LEVELS + 1];
        float labelWidth = 0;
        for (int i = 0; i <= LEVELS; i++) {
            ticks[i] = formatAxis(step * i);
            labelWidth = Math.max(labelWidth, paint.measureText(ticks[i]));
        }
        float left = labelWidth + Ui.dp(getContext(), 10);
        float right = getWidth() - Ui.dp(getContext(), 10);
        float top = -paint.ascent() + Ui.dp(getContext(), 2);
        float bottom = getHeight() - (paint.descent() - paint.ascent()) - Ui.dp(getContext(), 7);
        if (right <= left || bottom <= top) return;

        for (int i = 0; i <= LEVELS; i++) {
            float y = bottom - (bottom - top) * i / LEVELS;
            paint.setColor(gridColor);
            paint.setStrokeWidth(Ui.dp(getContext(), 1));
            canvas.drawLine(left, y, right, y, paint);
            paint.setColor(labelColor);
            canvas.drawText(ticks[i], 0, y - (paint.ascent() + paint.descent()) / 2f, paint);
        }

        line.reset();
        for (int index = 0; index < daily.length; index++) {
            float x = pointX(index, left, right);
            float y = pointY(index, top, bottom);
            if (index == 0) line.moveTo(x, y);
            else line.lineTo(x, y);
        }
        area.set(line);
        area.lineTo(pointX(daily.length - 1, left, right), bottom);
        area.lineTo(pointX(0, left, right), bottom);
        area.close();
        paint.setColor(lineColor);
        paint.setShader(new LinearGradient(0, top, 0, bottom, fillStart, fillEnd, Shader.TileMode.CLAMP));
        canvas.drawPath(area, paint);
        paint.setShader(null);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(getContext(), 2));
        paint.setStrokeJoin(Paint.Join.ROUND);
        canvas.drawPath(line, paint);
        paint.setStyle(Paint.Style.FILL);
        for (int index = 0; index < daily.length; index++) {
            if (daily[index] != 0) {
                canvas.drawCircle(pointX(index, left, right), pointY(index, top, bottom),
                        Ui.dp(getContext(), 3), paint);
            }
        }

        paint.setColor(labelColor);
        float baseline = getHeight() - paint.descent();
        canvas.drawText("1日", left, baseline, paint);
        if (daily.length >= 8) {
            int middleDay = (daily.length + 1) / 2;
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(middleDay + "日", pointX(middleDay - 1, left, right), baseline, paint);
        }
        if (daily.length > 1) {
            paint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(daily.length + "日", right, baseline, paint);
        }
    }

    private float pointX(int index, float left, float right) {
        return daily.length == 1 ? (left + right) / 2 : left + (right - left) * index / (daily.length - 1);
    }

    private float pointY(int index, float top, float bottom) {
        return bottom - (float) ((bottom - top) * daily[index] / (step * (double) LEVELS));
    }
}

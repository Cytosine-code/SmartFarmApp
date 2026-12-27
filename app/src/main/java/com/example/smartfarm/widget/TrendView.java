package com.example.smartfarm.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 实时趋势折线图：自定义 View，按传入的数值序列绘制网格、渐变填充折线、数据点与最值刻度。
 */
public class TrendView extends View {
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final List<Float> values = new ArrayList<>();
    private int accentColor = Color.parseColor("#2E7D32");
    private int decimals = 1;

    public TrendView(Context context) {
        this(context, null);
    }

    public TrendView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        gridPaint.setColor(Color.parseColor("#E3EBE4"));
        gridPaint.setStrokeWidth(dp(1f));
        gridPaint.setStyle(Paint.Style.STROKE);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(2.4f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setColor(accentColor);

        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(accentColor);
        fillPaint.setAlpha(38);

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(accentColor);

        textPaint.setColor(Color.parseColor("#9AA8A0"));
        textPaint.setTextSize(sp(10f));
    }

    /**
     * 设置要绘制的数据（按时间从旧到新排列）。
     *
     * @param data     数值序列
     * @param color    线条颜色
     * @param decimals 标签保留的小数位
     */
    public void setData(List<Float> data, int color, int decimals) {
        values.clear();
        if (data != null) {
            values.addAll(data);
        }
        accentColor = color;
        this.decimals = decimals;
        linePaint.setColor(color);
        fillPaint.setColor(color);
        fillPaint.setAlpha(38);
        dotPaint.setColor(color);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }
        float left = dp(4f);
        float right = w - dp(4f);
        float top = dp(16f);
        float bottom = h - dp(18f);
        float chartHeight = bottom - top;

        if (values.isEmpty()) {
            return;
        }

        float min = Collections.min(values);
        float max = Collections.max(values);
        if (max - min < 0.001f) {
            max += 1f;
            min -= 1f;
        }
        float margin = (max - min) * 0.12f;
        max += margin;
        min -= margin;
        float range = max - min;

        // 三条水平网格线与刻度
        int[] gridRows = {0, 1, 2};
        for (int row : gridRows) {
            float y = top + chartHeight * row / 2f;
            canvas.drawLine(left, y, right, y, gridPaint);
            float labelValue = max - range * row / 2f;
            String label = String.format(Locale.CHINA, "%." + decimals + "f", labelValue);
            float labelY = row == 0 ? y + sp(10f) : y - dp(4f);
            canvas.drawText(label, left, labelY, textPaint);
        }

        int n = values.size();
        float[] xs = new float[n];
        float[] ys = new float[n];
        for (int i = 0; i < n; i++) {
            xs[i] = n == 1 ? (left + right) / 2f : left + (right - left) * i / (n - 1);
            ys[i] = bottom - ((values.get(i) - min) / range) * chartHeight;
        }

        // 填充区域
        Path fillPath = new Path();
        fillPath.moveTo(xs[0], bottom);
        for (int i = 0; i < n; i++) {
            fillPath.lineTo(xs[i], ys[i]);
        }
        fillPath.lineTo(xs[n - 1], bottom);
        fillPath.close();
        canvas.drawPath(fillPath, fillPaint);

        // 折线
        Path linePath = new Path();
        linePath.moveTo(xs[0], ys[0]);
        for (int i = 1; i < n; i++) {
            float midX = (xs[i - 1] + xs[i]) / 2f;
            linePath.cubicTo(midX, ys[i - 1], midX, ys[i], xs[i], ys[i]);
        }
        canvas.drawPath(linePath, linePaint);

        // 数据点：普通点小圆，最新点带白圈强调
        for (int i = 0; i < n - 1; i++) {
            canvas.drawCircle(xs[i], ys[i], dp(2.6f), dotPaint);
        }
        canvas.drawCircle(xs[n - 1], ys[n - 1], dp(6f), dotPaint);
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.FILL);
        ring.setColor(Color.WHITE);
        canvas.drawCircle(xs[n - 1], ys[n - 1], dp(3f), ring);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}

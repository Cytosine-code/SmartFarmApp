package com.example.smartfarm.ui;

import android.content.Context;

import com.example.smartfarm.R;
import com.example.smartfarm.model.Reading;

/**
 * 参数与界面资源的映射：名称、单位、图标、配色。
 */
public final class MetricMeta {
    private MetricMeta() {
    }

    public static int labelRes(String metric) {
        if (metric == null) {
            return R.string.unknown;
        }
        switch (metric) {
            case Reading.TEMPERATURE:
                return R.string.metric_temperature;
            case Reading.HUMIDITY:
                return R.string.metric_humidity;
            case Reading.LIGHT:
                return R.string.metric_light;
            case Reading.CO2:
                return R.string.metric_co2;
            case Reading.SOIL_TEMPERATURE:
                return R.string.metric_soilTemperature;
            case Reading.SOIL_HUMIDITY:
                return R.string.metric_soilHumidity;
            default:
                return R.string.unknown;
        }
    }

    public static String label(Context context, String metric) {
        return context.getString(labelRes(metric));
    }

    public static String unit(String metric) {
        if (metric == null) {
            return "";
        }
        switch (metric) {
            case Reading.TEMPERATURE:
            case Reading.SOIL_TEMPERATURE:
                return "℃";
            case Reading.HUMIDITY:
            case Reading.SOIL_HUMIDITY:
                return "%";
            case Reading.LIGHT:
                return "lx";
            case Reading.CO2:
                return "ppm";
            default:
                return "";
        }
    }

    public static String format(String metric, double value) {
        if (Reading.TEMPERATURE.equals(metric) || Reading.SOIL_TEMPERATURE.equals(metric)) {
            return String.format(java.util.Locale.CHINA, "%.1f", value);
        }
        return String.format(java.util.Locale.CHINA, "%.0f", value);
    }

    public static int iconRes(String metric) {
        if (metric == null) {
            return R.drawable.ic_device;
        }
        switch (metric) {
            case Reading.TEMPERATURE:
                return R.drawable.ic_temp;
            case Reading.HUMIDITY:
                return R.drawable.ic_humidity;
            case Reading.LIGHT:
                return R.drawable.ic_light;
            case Reading.CO2:
                return R.drawable.ic_co2;
            case Reading.SOIL_TEMPERATURE:
                return R.drawable.ic_sprout;
            case Reading.SOIL_HUMIDITY:
                return R.drawable.ic_humidity;
            default:
                return R.drawable.ic_device;
        }
    }

    public static int iconBgRes(String metric) {
        if (metric == null) {
            return R.drawable.bg_icon_gray;
        }
        switch (metric) {
            case Reading.TEMPERATURE:
                return R.drawable.bg_icon_amber;
            case Reading.HUMIDITY:
            case Reading.SOIL_HUMIDITY:
                return R.drawable.bg_icon_blue;
            case Reading.LIGHT:
                return R.drawable.bg_icon_teal;
            case Reading.CO2:
                return R.drawable.bg_icon_gray;
            case Reading.SOIL_TEMPERATURE:
                return R.drawable.bg_icon_green;
            default:
                return R.drawable.bg_icon_gray;
        }
    }

    public static int tintRes(String metric) {
        if (metric == null) {
            return R.color.textSecondary;
        }
        switch (metric) {
            case Reading.TEMPERATURE:
                return R.color.warning;
            case Reading.HUMIDITY:
            case Reading.SOIL_HUMIDITY:
                return R.color.sky;
            case Reading.LIGHT:
                return R.color.teal;
            case Reading.CO2:
                return R.color.co2;
            case Reading.SOIL_TEMPERATURE:
                return R.color.brand;
            default:
                return R.color.textSecondary;
        }
    }

    /** 趋势图线条颜色 */
    public static int chartColorRes(String metric) {
        if (metric == null) {
            return R.color.brand;
        }
        switch (metric) {
            case Reading.TEMPERATURE:
                return R.color.warning;
            case Reading.HUMIDITY:
                return R.color.sky;
            case Reading.LIGHT:
                return R.color.teal;
            case Reading.CO2:
                return R.color.co2;
            default:
                return R.color.brand;
        }
    }

    /** 取两位小数的时刻：2026-12-26 13:40:05 → 12-26 13:40 */
    public static String shortTime(String time) {
        if (time == null) {
            return "";
        }
        if (time.length() >= 16) {
            return time.substring(5, 16);
        }
        return time;
    }

    /** 完整时刻只保留 时:分:秒 */
    public static String clock(String time) {
        if (time == null) {
            return "";
        }
        if (time.length() >= 19) {
            return time.substring(11, 19);
        }
        return time;
    }
}

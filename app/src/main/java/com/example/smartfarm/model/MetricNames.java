package com.example.smartfarm.model;

/**
 * 参数名 / 单位 / 精度的静态映射，纯 Java，供实体与联动引擎使用。
 */
public final class MetricNames {
    private MetricNames() {
    }

    public static String label(String metric) {
        if (metric == null) {
            return "";
        }
        switch (metric) {
            case Reading.TEMPERATURE:
                return "空气温度";
            case Reading.HUMIDITY:
                return "空气湿度";
            case Reading.LIGHT:
                return "光照强度";
            case Reading.CO2:
                return "CO₂浓度";
            case Reading.SOIL_TEMPERATURE:
                return "土壤温度";
            case Reading.SOIL_HUMIDITY:
                return "土壤湿度";
            default:
                return metric;
        }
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
}

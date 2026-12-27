package com.example.smartfarm.model;

import java.util.Locale;

/**
 * 一次环境采集数据快照，对应 json-server 的 /readings 资源。
 */
public class Reading {
    public static final String TEMPERATURE = "temperature";
    public static final String HUMIDITY = "humidity";
    public static final String LIGHT = "light";
    public static final String CO2 = "co2";
    public static final String SOIL_TEMPERATURE = "soilTemperature";
    public static final String SOIL_HUMIDITY = "soilHumidity";

    private long id;
    private String time;
    private double temperature;
    private double humidity;
    private double light;
    private double co2;
    private double soilTemperature;
    private double soilHumidity;

    public Reading() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }

    public double getHumidity() {
        return humidity;
    }

    public void setHumidity(double humidity) {
        this.humidity = humidity;
    }

    public double getLight() {
        return light;
    }

    public void setLight(double light) {
        this.light = light;
    }

    public double getCo2() {
        return co2;
    }

    public void setCo2(double co2) {
        this.co2 = co2;
    }

    public double getSoilTemperature() {
        return soilTemperature;
    }

    public void setSoilTemperature(double soilTemperature) {
        this.soilTemperature = soilTemperature;
    }

    public double getSoilHumidity() {
        return soilHumidity;
    }

    public void setSoilHumidity(double soilHumidity) {
        this.soilHumidity = soilHumidity;
    }

    /** 按参数名取当前值，供预警引擎统一读取 */
    public double getValue(String metric) {
        if (metric == null) {
            return 0;
        }
        switch (metric) {
            case TEMPERATURE:
                return temperature;
            case HUMIDITY:
                return humidity;
            case LIGHT:
                return light;
            case CO2:
                return co2;
            case SOIL_TEMPERATURE:
                return soilTemperature;
            case SOIL_HUMIDITY:
                return soilHumidity;
            default:
                return 0;
        }
    }

    /** 按参数名写入数值，供模拟网关生成数据使用 */
    public void setValue(String metric, double value) {
        if (metric == null) {
            return;
        }
        switch (metric) {
            case TEMPERATURE:
                temperature = value;
                break;
            case HUMIDITY:
                humidity = value;
                break;
            case LIGHT:
                light = value;
                break;
            case CO2:
                co2 = value;
                break;
            case SOIL_TEMPERATURE:
                soilTemperature = value;
                break;
            case SOIL_HUMIDITY:
                soilHumidity = value;
                break;
            default:
                break;
        }
    }

    /** 数值展示格式：温度类保留 1 位小数，其余取整 */
    public static String formatValue(String metric, double value) {
        if (TEMPERATURE.equals(metric) || SOIL_TEMPERATURE.equals(metric)) {
            return String.format(Locale.CHINA, "%.1f", value);
        }
        return String.format(Locale.CHINA, "%.0f", value);
    }
}

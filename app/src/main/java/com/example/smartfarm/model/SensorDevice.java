package com.example.smartfarm.model;

/**
 * 传感器设备：采集温度、湿度、光照、CO₂、土壤温度、土壤湿度等参数。
 */
public class SensorDevice extends Device {
    private String metric;
    private double value;

    public SensorDevice() {
        setType(TYPE_SENSOR);
    }

    public String getMetric() {
        return metric;
    }

    public void setMetric(String metric) {
        this.metric = metric;
    }

    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    @Override
    public String getTypeName() {
        return "传感器";
    }

    @Override
    public String getSummary() {
        return (getLocation() == null ? "" : getLocation()) + " · " + MetricNames.label(metric);
    }
}

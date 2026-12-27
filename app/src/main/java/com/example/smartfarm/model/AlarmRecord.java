package com.example.smartfarm.model;

/**
 * 告警记录，对应 json-server 的 /alarms 资源。
 */
public class AlarmRecord {
    public static final String LEVEL_HIGH = "high";
    public static final String LEVEL_LOW = "low";

    private long id;
    private String ruleId;
    private String time;
    private String metric;
    private String level;
    private double value;
    private String message;
    private boolean handled;

    public AlarmRecord() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getRuleId() {
        return ruleId;
    }

    public void setRuleId(String ruleId) {
        this.ruleId = ruleId;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getMetric() {
        return metric;
    }

    public void setMetric(String metric) {
        this.metric = metric;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isHandled() {
        return handled;
    }

    public void setHandled(boolean handled) {
        this.handled = handled;
    }
}

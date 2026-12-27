package com.example.smartfarm.model;

import java.util.Locale;

/**
 * 阈值预警规则，对应 json-server 的 /rules 资源。
 * linkDirection 表示联动方向："low" 低于下限时联动，"high" 高于上限时联动。
 */
public class AlarmRule {
    public static final String DIRECTION_LOW = "low";
    public static final String DIRECTION_HIGH = "high";

    private String id;
    private String metric;
    private String name;
    private String unit;
    private double low;
    private double high;
    private boolean enabled = true;
    private boolean autoLink;
    private String linkDirection = DIRECTION_LOW;
    private String linkDeviceId;
    private int linkValue = 100;

    public AlarmRule() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMetric() {
        return metric;
    }

    public void setMetric(String metric) {
        this.metric = metric;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public double getLow() {
        return low;
    }

    public void setLow(double low) {
        this.low = low;
    }

    public double getHigh() {
        return high;
    }

    public void setHigh(double high) {
        this.high = high;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isAutoLink() {
        return autoLink;
    }

    public void setAutoLink(boolean autoLink) {
        this.autoLink = autoLink;
    }

    public String getLinkDirection() {
        return linkDirection;
    }

    public void setLinkDirection(String linkDirection) {
        this.linkDirection = linkDirection;
    }

    public String getLinkDeviceId() {
        return linkDeviceId;
    }

    public void setLinkDeviceId(String linkDeviceId) {
        this.linkDeviceId = linkDeviceId;
    }

    public int getLinkValue() {
        return linkValue;
    }

    public void setLinkValue(int linkValue) {
        this.linkValue = linkValue;
    }

    /** 当前值是否落在 [low, high] 区间内 */
    public boolean inRange(double value) {
        return value >= low && value <= high;
    }

    /** 是否超过上限 / 低于下限 */
    public boolean isAbove(double value) {
        return value > high;
    }

    public boolean isBelow(double value) {
        return value < low;
    }

    public String getRangeText() {
        return String.format(Locale.CHINA, "%s ~ %s %s", trim(low), trim(high), unit == null ? "" : unit);
    }

    public static String trim(double v) {
        if (Math.abs(v - Math.rint(v)) < 0.001) {
            return String.format(Locale.CHINA, "%.0f", v);
        }
        return String.format(Locale.CHINA, "%.1f", v);
    }
}

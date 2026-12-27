package com.example.smartfarm.model;

/**
 * LED 补光灯：继承自 ActuatorDevice，额外拥有 0~100 的亮度属性。
 */
public class LightDevice extends ActuatorDevice {
    private int brightness;

    public LightDevice() {
        setType(TYPE_LED);
    }

    public int getBrightness() {
        return brightness;
    }

    public void setBrightness(int brightness) {
        this.brightness = Math.max(0, Math.min(100, brightness));
    }

    @Override
    public String getTypeName() {
        return "LED 补光灯";
    }

    @Override
    public String getSummary() {
        String state = isOn() ? "已开启，亮度 " + brightness + "%" : "已关闭";
        return (getLocation() == null ? "" : getLocation()) + " · " + state;
    }
}

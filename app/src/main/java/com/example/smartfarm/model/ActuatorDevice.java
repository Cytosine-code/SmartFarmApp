package com.example.smartfarm.model;

/**
 * 执行器设备：水泵、水阀、通风扇等可以开/关的设备。
 * 是 LightDevice 的父类，体现继承关系。
 */
public class ActuatorDevice extends Device {
    private String channel;
    private boolean on;
    private int power;

    public ActuatorDevice() {
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public boolean isOn() {
        return on;
    }

    public void setOn(boolean on) {
        this.on = on;
    }

    /** 输出功率百分比 0~100（水泵/水阀开时为 100） */
    public int getPower() {
        return power;
    }

    public void setPower(int power) {
        this.power = power;
    }

    @Override
    public boolean isControllable() {
        return true;
    }

    @Override
    public String getTypeName() {
        if (TYPE_VALVE.equals(getType())) {
            return "水阀";
        }
        if (TYPE_FAN.equals(getType())) {
            return "通风扇";
        }
        return "水泵";
    }

    @Override
    public String getSummary() {
        String state = on ? "运行中" : "已关闭";
        return (getLocation() == null ? "" : getLocation()) + " · " + state;
    }
}

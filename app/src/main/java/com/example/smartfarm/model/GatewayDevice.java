package com.example.smartfarm.model;

/**
 * 网关设备：负责与云端/APP 之间的数据转发，记录了 MAC、固件版本与信号强度。
 */
public class GatewayDevice extends Device {
    private String mac;
    private String firmware;
    private int signal;
    private boolean connected;

    public GatewayDevice() {
        setType(TYPE_GATEWAY);
    }

    public String getMac() {
        return mac;
    }

    public void setMac(String mac) {
        this.mac = mac;
    }

    public String getFirmware() {
        return firmware;
    }

    public void setFirmware(String firmware) {
        this.firmware = firmware;
    }

    public int getSignal() {
        return signal;
    }

    public void setSignal(int signal) {
        this.signal = signal;
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    @Override
    public String getTypeName() {
        return "温室网关";
    }

    @Override
    public String getSummary() {
        return (getLocation() == null ? "" : getLocation()) + " · 信号 " + signal + "%";
    }
}

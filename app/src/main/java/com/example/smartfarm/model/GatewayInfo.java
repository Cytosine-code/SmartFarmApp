package com.example.smartfarm.model;

/**
 * 网关连接状态：供界面展示当前是模拟网关还是蓝牙网关、是否已连接。
 */
public class GatewayInfo {
    public static final int MODE_SIM = 0;
    public static final int MODE_BT = 1;

    private int mode;
    private boolean connected;
    private String name;
    private String detail;

    public GatewayInfo() {
    }

    public GatewayInfo(int mode, boolean connected, String name, String detail) {
        this.mode = mode;
        this.connected = connected;
        this.name = name;
        this.detail = detail;
    }

    public int getMode() {
        return mode;
    }

    public void setMode(int mode) {
        this.mode = mode;
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }
}

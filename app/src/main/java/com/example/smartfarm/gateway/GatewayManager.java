package com.example.smartfarm.gateway;

import android.content.Context;

import com.example.smartfarm.model.GatewayInfo;
import com.example.smartfarm.model.Reading;

/**
 * 网关管理器（单例）：负责创建、切换模拟网关与蓝牙网关，并把底层回调转发给唯一监听者（仓库层）。
 */
public class GatewayManager {
    private static GatewayManager instance;

    private final Context appContext;
    private Gateway gateway;
    private Gateway.Listener listener;
    private int mode = GatewayInfo.MODE_SIM;
    private boolean started;

    private final Gateway.Listener bridge = new Gateway.Listener() {
        @Override
        public void onFrame(Reading reading) {
            if (listener != null) {
                listener.onFrame(reading);
            }
        }

        @Override
        public void onStatus(boolean connected, String message) {
            if (listener != null) {
                listener.onStatus(connected, message);
            }
        }

        @Override
        public void onAck(String channel, int value) {
            if (listener != null) {
                listener.onAck(channel, value);
            }
        }
    };

    private GatewayManager(Context context) {
        appContext = context.getApplicationContext();
        gateway = new SimulatedGateway();
        gateway.setListener(bridge);
    }

    public static synchronized GatewayManager get(Context context) {
        if (instance == null) {
            instance = new GatewayManager(context);
        }
        return instance;
    }

    public void setListener(Gateway.Listener l) {
        listener = l;
    }

    /** 启动或切回模拟网关 */
    public void useSimulator() {
        if (gateway != null) {
            gateway.disconnect();
            gateway.setListener(null);
        }
        mode = GatewayInfo.MODE_SIM;
        gateway = new SimulatedGateway();
        gateway.setListener(bridge);
        started = true;
        gateway.connect();
    }

    /** 切换到指定 MAC 的蓝牙网关；连接结果通过 listener.onStatus 回调 */
    public void useBluetooth(String mac, String name) {
        if (gateway != null) {
            gateway.disconnect();
            gateway.setListener(null);
        }
        mode = GatewayInfo.MODE_BT;
        gateway = new BluetoothGateway(appContext, mac, name);
        gateway.setListener(bridge);
        started = true;
        gateway.connect();
    }

    public void sendCommand(String channel, int value) {
        if (gateway != null && gateway.isConnected()) {
            gateway.sendCommand(channel, value);
        }
    }

    public boolean isConnected() {
        return gateway != null && gateway.isConnected();
    }

    public int getMode() {
        return mode;
    }

    public String getGatewayName() {
        return gateway == null ? "" : gateway.getName();
    }

    public boolean isStarted() {
        return started;
    }
}

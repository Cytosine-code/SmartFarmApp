package com.example.smartfarm.gateway;

import com.example.smartfarm.model.Reading;

/**
 * 网关抽象：模拟网关与蓝牙网关都实现这套接口，上层只面向接口编程。
 */
public interface Gateway {

    interface Listener {
        /** 收到一条采集数据 */
        void onFrame(Reading reading);

        /** 连接状态变化 */
        void onStatus(boolean connected, String message);

        /** 收到设备指令应答 */
        void onAck(String channel, int value);
    }

    void connect();

    void disconnect();

    /** 下发指令：channel 为设备通道（pump/valve/led/fan），value 为 0~100 */
    void sendCommand(String channel, int value);

    boolean isConnected();

    String getName();

    void setListener(Listener listener);
}

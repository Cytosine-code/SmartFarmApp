package com.example.smartfarm.gateway;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.smartfarm.model.Reading;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * 蓝牙网关：通过经典蓝牙 SPP（串口协议）连接温室里的蓝牙串口模块（如 HC-05/HC-06）。
 * 读取线程按行接收数据帧，交给 FrameCodec 解析成 Reading；下发指令时写入指令帧。
 */
public class BluetoothGateway implements Gateway {
    /** 标准 SPP 服务的 UUID */
    private static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    private final Context appContext;
    private final String mac;
    private final String name;
    private final Handler main = new Handler(Looper.getMainLooper());

    private Listener listener;
    private volatile boolean connected;
    private volatile boolean stopped;

    private BluetoothSocket socket;
    private OutputStream output;
    private BufferedReader reader;
    private Thread worker;

    public BluetoothGateway(Context context, String mac, String name) {
        this.appContext = context.getApplicationContext();
        this.mac = mac;
        this.name = name;
    }

    @Override
    public void connect() {
        if (worker != null) {
            return;
        }
        stopped = false;
        worker = new Thread(this::connectInternal, "bt-gateway");
        worker.start();
    }

    @SuppressLint("MissingPermission")
    private void connectInternal() {
        try {
            BluetoothManager manager = (BluetoothManager) appContext.getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
            if (adapter == null) {
                throw new IllegalStateException("设备不支持蓝牙");
            }
            BluetoothDevice device = adapter.getRemoteDevice(mac);
            adapter.cancelDiscovery();
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID);
            socket.connect();
            output = socket.getOutputStream();
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            connected = true;
            notifyStatus(true, "蓝牙网关已连接");

            String line;
            while (!stopped && (line = reader.readLine()) != null) {
                handleLine(line.trim());
            }
            if (!stopped) {
                connected = false;
                notifyStatus(false, "蓝牙连接已断开");
            }
        } catch (Exception e) {
            connected = false;
            if (!stopped) {
                String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                notifyStatus(false, "蓝牙连接失败：" + reason);
            }
        } finally {
            closeQuietly();
            worker = null;
        }
    }

    private void handleLine(String line) {
        if (line.startsWith("$DATA")) {
            final Reading reading = FrameCodec.parseData(line);
            if (reading != null) {
                main.post(() -> {
                    if (listener != null) {
                        listener.onFrame(reading);
                    }
                });
            }
        } else if (line.startsWith("$ACK")) {
            final String[] ack = FrameCodec.parseAck(line);
            if (ack != null) {
                main.post(() -> {
                    if (listener != null) {
                        listener.onAck(ack[0], Integer.parseInt(ack[1]));
                    }
                });
            }
        }
    }

    @Override
    public void sendCommand(String channel, int value) {
        if (!connected || output == null) {
            return;
        }
        final String frame = FrameCodec.buildCommand(channel, value);
        new Thread(() -> {
            try {
                synchronized (this) {
                    output.write((frame + "\r\n").getBytes(StandardCharsets.UTF_8));
                    output.flush();
                }
                main.post(() -> {
                    if (listener != null) {
                        listener.onAck(channel, value);
                    }
                });
            } catch (Exception ignored) {
                // 写入失败时由读线程感知断连并通知上层
            }
        }, "bt-write").start();
    }

    @Override
    public void disconnect() {
        stopped = true;
        connected = false;
        closeQuietly();
    }

    private void closeQuietly() {
        try {
            if (reader != null) {
                reader.close();
            }
        } catch (Exception ignored) {
        }
        try {
            if (output != null) {
                output.close();
            }
        } catch (Exception ignored) {
        }
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (Exception ignored) {
        }
        reader = null;
        output = null;
        socket = null;
    }

    private void notifyStatus(boolean ok, String message) {
        main.post(() -> {
            if (listener != null) {
                listener.onStatus(ok, message);
            }
        });
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    @Override
    public String getName() {
        return "蓝牙网关（" + (name == null ? mac : name) + "）";
    }

    @Override
    public void setListener(Listener listener) {
        this.listener = listener;
    }
}

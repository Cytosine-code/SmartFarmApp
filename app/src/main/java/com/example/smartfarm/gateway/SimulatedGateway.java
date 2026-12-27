package com.example.smartfarm.gateway;

import android.os.Handler;
import android.os.Looper;

import com.example.smartfarm.model.Reading;

import java.util.Random;

/**
 * 模拟网关：在没有真实硬件的情况下，按照温室环境的变化规律生成传感器数据，
 * 并按 SPP 文本协议组装成数据帧、再解析回 Reading，走与真实蓝牙网关完全相同的链路。
 *
 * 设备开闭会影响模拟的环境数据：水泵开启时土壤湿度上升、通风扇开启时温度与 CO₂ 下降、
 * LED 开启时光照强度向 180 + 亮度 × 5.2 靠近。
 */
public class SimulatedGateway implements Gateway {
    private static final long TICK_MS = 2200L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private Listener listener;
    private boolean connected;
    private boolean running;

    private double temperature = 26.4;
    private double humidity = 61;
    private double light = 520;
    private double co2 = 480;
    private double soilTemperature = 21.3;
    private double soilHumidity = 36.5;

    private boolean pumpOn;
    private boolean valveOn;
    private boolean ledOn = true;
    private boolean fanOn;
    private int ledBrightness = 65;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!running) {
                return;
            }
            step();
            Reading data = currentReading();
            // 模拟真实链路：先把数据编成帧，再按帧解析
            String frame = FrameCodec.buildData(data);
            Reading parsed = FrameCodec.parseData(frame);
            if (parsed != null && listener != null) {
                listener.onFrame(parsed);
            }
            handler.postDelayed(this, TICK_MS);
        }
    };

    @Override
    public void connect() {
        if (running) {
            return;
        }
        running = true;
        connected = true;
        if (listener != null) {
            listener.onStatus(true, "模拟网关已连接");
        }
        handler.postDelayed(ticker, 800L);
    }

    @Override
    public void disconnect() {
        running = false;
        connected = false;
        handler.removeCallbacks(ticker);
    }

    @Override
    public void sendCommand(String channel, int value) {
        boolean on = value > 0;
        if ("pump".equals(channel)) {
            pumpOn = on;
        } else if ("valve".equals(channel)) {
            valveOn = on;
        } else if ("led".equals(channel)) {
            ledOn = on;
            if (on) {
                ledBrightness = Math.max(1, Math.min(100, value));
            }
        } else if ("fan".equals(channel)) {
            fanOn = on;
        }
        if (listener != null) {
            listener.onAck(channel, value);
        }
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    @Override
    public String getName() {
        return "模拟网关";
    }

    @Override
    public void setListener(Listener listener) {
        this.listener = listener;
    }

    private void step() {
        double noise = random.nextDouble() - 0.5;
        temperature += noise * 0.7 + (fanOn ? -0.4 : 0.22);
        temperature = clamp(temperature, 20, 36);

        humidity += (random.nextDouble() - 0.5) * 1.6 + (pumpOn ? 0.5 : -0.15);
        humidity = clamp(humidity, 38, 86);

        if (ledOn) {
            double target = 180 + ledBrightness * 5.2;
            light += (target - light) * 0.35 + (random.nextDouble() - 0.5) * 24;
        } else {
            light += (random.nextDouble() - 0.5) * 30 - 18;
        }
        light = clamp(light, 30, 1400);

        co2 += (fanOn ? -26 : 14) + (random.nextDouble() - 0.5) * 14;
        co2 = clamp(co2, 380, 1300);

        soilHumidity += (pumpOn ? 1.6 : (valveOn ? 1.0 : -0.45)) + (random.nextDouble() - 0.5) * 0.3;
        soilHumidity = clamp(soilHumidity, 22, 82);

        soilTemperature += (random.nextDouble() - 0.5) * 0.16 + (ledOn ? 0.04 : 0);
        soilTemperature = clamp(soilTemperature, 15, 30);
    }

    private Reading currentReading() {
        Reading r = new Reading();
        r.setTemperature(round1(temperature));
        r.setHumidity(Math.round(humidity));
        r.setLight(Math.round(light));
        r.setCo2(Math.round(co2));
        r.setSoilTemperature(round1(soilTemperature));
        r.setSoilHumidity(Math.round(soilHumidity));
        return r;
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}

package com.example.smartfarm.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.smartfarm.gateway.Gateway;
import com.example.smartfarm.gateway.GatewayManager;
import com.example.smartfarm.model.AlarmRecord;
import com.example.smartfarm.model.AlarmRule;
import com.example.smartfarm.model.ActuatorDevice;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.GatewayInfo;
import com.example.smartfarm.model.LightDevice;
import com.example.smartfarm.model.Reading;
import com.example.smartfarm.model.SensorDevice;
import com.example.smartfarm.model.User;
import com.example.smartfarm.net.FarmApi;
import com.example.smartfarm.net.RestClient;
import com.example.smartfarm.service.AutomationEngine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 数据仓库（单例）：统一管理 LiveData 状态、json-server 读写、网关数据接入与阈值联动。
 * 界面层只观察 LiveData、只调用这里的方法，不直接接触 OkHttp 或蓝牙。
 */
public class FarmRepository {
    private static final long ALARM_COOLDOWN_MS = 60_000L;
    private static final int MAX_HISTORY = 40;

    private static FarmRepository instance;

    private final GatewayManager gatewayManager;
    private final AutomationEngine engine = new AutomationEngine();

    private final MutableLiveData<User> user = new MutableLiveData<>();
    private final MutableLiveData<List<Device>> devices = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Reading>> history = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Reading> latestReading = new MutableLiveData<>();
    private final MutableLiveData<List<AlarmRule>> rules = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<AlarmRecord>> alarms = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<GatewayInfo> gatewayInfo =
            new MutableLiveData<>(new GatewayInfo(GatewayInfo.MODE_SIM, false, "模拟网关", "等待连接"));
    private final MutableLiveData<String> event = new MutableLiveData<>();

    /** 同一规则同一方向 60 秒内不重复产生告警 */
    private final Map<String, Long> lastAlarmAt = new HashMap<>();

    /** 由自动联动开启的设备 id；人工操作会把设备移出该集合，避免被自动复位逻辑误关 */
    private final Set<String> autoDriven = new HashSet<>();

    private FarmRepository(Context context) {
        gatewayManager = GatewayManager.get(context);
        gatewayManager.setListener(new Gateway.Listener() {
            @Override
            public void onFrame(Reading reading) {
                handleReading(reading);
            }

            @Override
            public void onStatus(boolean connected, String message) {
                handleGatewayStatus(connected, message);
            }

            @Override
            public void onAck(String channel, int value) {
                // 指令应答：真实场景可在此刷新设备状态
            }
        });
    }

    public static synchronized FarmRepository get(Context context) {
        if (instance == null) {
            instance = new FarmRepository(context.getApplicationContext());
        }
        return instance;
    }

    // ---------------- 对外暴露的状态 ----------------

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<List<Device>> getDevices() {
        return devices;
    }

    public LiveData<List<Reading>> getHistory() {
        return history;
    }

    public LiveData<Reading> getLatestReading() {
        return latestReading;
    }

    public LiveData<List<AlarmRule>> getRules() {
        return rules;
    }

    public LiveData<List<AlarmRecord>> getAlarms() {
        return alarms;
    }

    public LiveData<GatewayInfo> getGatewayInfo() {
        return gatewayInfo;
    }

    public LiveData<String> getEvent() {
        return event;
    }

    public void clearEvent() {
        event.setValue(null);
    }

    // ---------------- 登录用户 ----------------

    public void setUser(User u) {
        user.setValue(u);
    }

    // ---------------- 数据刷新 ----------------

    public void refreshAll() {
        FarmApi.devices(new RestClient.Callback<List<Device>>() {
            @Override
            public void onSuccess(List<Device> data) {
                devices.setValue(data == null ? new ArrayList<>() : data);
                Reading latest = latestReading.getValue();
                if (latest != null) {
                    updateSensorValues(latest);
                }
            }

            @Override
            public void onFailure(String message) {
                event.setValue("设备列表加载失败：" + message);
            }
        });

        FarmApi.readings(new RestClient.Callback<List<Reading>>() {
            @Override
            public void onSuccess(List<Reading> data) {
                List<Reading> list = data == null ? new ArrayList<>() : data;
                history.setValue(list);
                if (!list.isEmpty()) {
                    Reading latest = list.get(0);
                    latestReading.setValue(latest);
                    updateSensorValues(latest);
                }
            }

            @Override
            public void onFailure(String message) {
                event.setValue("历史数据加载失败：" + message);
            }
        });

        FarmApi.rules(new RestClient.Callback<List<AlarmRule>>() {
            @Override
            public void onSuccess(List<AlarmRule> data) {
                rules.setValue(data == null ? new ArrayList<>() : data);
            }

            @Override
            public void onFailure(String message) {
                event.setValue("预警规则加载失败：" + message);
            }
        });

        FarmApi.alarms(new RestClient.Callback<List<AlarmRecord>>() {
            @Override
            public void onSuccess(List<AlarmRecord> data) {
                alarms.setValue(data == null ? new ArrayList<>() : data);
            }

            @Override
            public void onFailure(String message) {
                event.setValue("告警记录加载失败：" + message);
            }
        });
    }

    // ---------------- 网关管理 ----------------

    public void startGateway() {
        if (!gatewayManager.isStarted()) {
            gatewayInfo.setValue(new GatewayInfo(GatewayInfo.MODE_SIM, false, "模拟网关", "正在连接模拟网关…"));
            gatewayManager.useSimulator();
        }
    }

    public void useSimulator() {
        gatewayInfo.setValue(new GatewayInfo(GatewayInfo.MODE_SIM, false, "模拟网关", "正在连接模拟网关…"));
        gatewayManager.useSimulator();
    }

    public void connectBluetooth(String mac, String name) {
        gatewayInfo.setValue(new GatewayInfo(GatewayInfo.MODE_BT, false, "蓝牙网关", "正在连接蓝牙网关…"));
        gatewayManager.useBluetooth(mac, name);
    }

    private void handleGatewayStatus(boolean connected, String message) {
        int mode = gatewayManager.getMode();
        String name = gatewayManager.getGatewayName();
        if (connected) {
            String detail = mode == GatewayInfo.MODE_BT ? message : "模拟数据 · 2 秒/次";
            gatewayInfo.setValue(new GatewayInfo(mode, true, name, detail));
        } else if (mode == GatewayInfo.MODE_BT) {
            event.setValue(message + "，已切换回模拟网关");
            useSimulator();
        } else {
            gatewayInfo.setValue(new GatewayInfo(mode, false, name, message));
        }
    }

    // ---------------- 采集数据接入 ----------------

    private void handleReading(Reading reading) {
        latestReading.setValue(reading);

        List<Reading> current = history.getValue();
        List<Reading> list = new ArrayList<>();
        list.add(reading);
        if (current != null) {
            list.addAll(current);
        }
        if (list.size() > MAX_HISTORY) {
            list = new ArrayList<>(list.subList(0, MAX_HISTORY));
        }
        history.setValue(list);

        updateSensorValues(reading);

        // 采集数据落库到 json-server，失败不影响界面刷新
        FarmApi.addReading(reading, new RestClient.Callback<Reading>() {
            @Override
            public void onSuccess(Reading data) {
            }

            @Override
            public void onFailure(String message) {
            }
        });

        evaluate(reading);
    }

    /** 把最新采集值同步到传感器设备对象上 */
    private void updateSensorValues(Reading reading) {
        List<Device> current = devices.getValue();
        if (current == null || current.isEmpty()) {
            return;
        }
        List<Device> copy = new ArrayList<>(current);
        boolean changed = false;
        for (int i = 0; i < copy.size(); i++) {
            Device d = copy.get(i);
            if (d instanceof SensorDevice) {
                SensorDevice sensor = (SensorDevice) d;
                double value = reading.getValue(sensor.getMetric());
                if (sensor.getValue() != value) {
                    Device fresh = copyDevice(sensor);
                    if (fresh instanceof SensorDevice) {
                        ((SensorDevice) fresh).setValue(value);
                        copy.set(i, fresh);
                        changed = true;
                    }
                }
            }
        }
        if (changed) {
            devices.setValue(copy);
        }
    }

    /** 阈值判断 + 设备联动 */
    private void evaluate(Reading reading) {
        List<AlarmRule> ruleList = rules.getValue();
        List<Device> deviceList = devices.getValue();
        if (ruleList == null || ruleList.isEmpty() || deviceList == null) {
            return;
        }

        long now = System.currentTimeMillis();
        // 参数回到正常范围后重新武装对应规则的冷却计时
        for (AlarmRule rule : ruleList) {
            double value = reading.getValue(rule.getMetric());
            if (rule.inRange(value)) {
                lastAlarmAt.remove(rule.getId() + ":high");
                lastAlarmAt.remove(rule.getId() + ":low");
            }
        }

        AutomationEngine.Evaluation result = engine.evaluate(reading, deviceList, ruleList, autoDriven);

        for (AlarmRecord record : result.getAlarms()) {
            String key = record.getRuleId() + ":" + record.getLevel();
            Long last = lastAlarmAt.get(key);
            if (last != null && now - last < ALARM_COOLDOWN_MS) {
                continue;
            }
            lastAlarmAt.put(key, now);
            addAlarm(record);
        }

        for (AutomationEngine.Command command : result.getCommands()) {
            // 记录联动开启的设备：只有它们才会在参数恢复后被自动关闭
            if (command.value > 0) {
                autoDriven.add(command.deviceId);
            } else {
                autoDriven.remove(command.deviceId);
            }
            applyCommand(command.deviceId, command.value);
        }
    }

    private void addAlarm(AlarmRecord record) {
        List<AlarmRecord> current = alarms.getValue();
        List<AlarmRecord> list = new ArrayList<>();
        list.add(record);
        if (current != null) {
            list.addAll(current);
        }
        if (list.size() > 60) {
            list = new ArrayList<>(list.subList(0, 60));
        }
        alarms.setValue(list);

        FarmApi.addAlarm(record, new RestClient.Callback<AlarmRecord>() {
            @Override
            public void onSuccess(AlarmRecord saved) {
                if (saved != null) {
                    record.setId(saved.getId());
                }
                List<AlarmRecord> now = alarms.getValue();
                if (now != null) {
                    alarms.setValue(new ArrayList<>(now));
                }
            }

            @Override
            public void onFailure(String message) {
            }
        });
    }

    // ---------------- 设备控制 ----------------

    /** 手动开关设备（LED 打开时恢复上次亮度，亮度为 0 则默认 60%） */
    public void setDeviceOn(String deviceId, boolean on) {
        Device device = findDevice(devices.getValue(), deviceId);
        if (!(device instanceof ActuatorDevice)) {
            return;
        }
        int value;
        if (device instanceof LightDevice) {
            int brightness = ((LightDevice) device).getBrightness();
            value = on ? (brightness <= 0 ? 60 : brightness) : 0;
        } else {
            value = on ? 100 : 0;
        }
        autoDriven.remove(deviceId); // 人工接管，不再由联动逻辑自动关闭
        applyCommand(deviceId, value);
    }

    /** 调节 LED 补光亮度（1~100），同时打开补光灯 */
    public void setLightBrightness(String deviceId, int brightness) {
        Device device = findDevice(devices.getValue(), deviceId);
        if (!(device instanceof LightDevice)) {
            return;
        }
        int value = Math.max(1, Math.min(100, brightness));
        autoDriven.remove(deviceId); // 人工接管，不再由联动逻辑自动关闭
        applyCommand(deviceId, value);
    }

    /**
     * 执行一条设备指令：先更新本地 LiveData，再通过网关下发指令帧，最后 PATCH 回 json-server。
     * value 为 0 表示关闭，1~100 表示开启（LED 为亮度）。
     */
    private void applyCommand(String deviceId, int value) {
        List<Device> current = devices.getValue();
        if (current == null) {
            return;
        }
        int index = -1;
        for (int i = 0; i < current.size(); i++) {
            if (deviceId.equals(current.get(i).getId())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            return;
        }
        Device old = current.get(index);
        if (!(old instanceof ActuatorDevice) || !old.isOnline()) {
            return;
        }
        boolean on = value > 0;
        Device fresh = copyDevice(old);
        Map<String, Object> patch = new HashMap<>();
        if (fresh instanceof LightDevice) {
            LightDevice led = (LightDevice) fresh;
            led.setOn(on);
            if (on) {
                led.setBrightness(value);
                led.setPower(value);
            } else {
                led.setPower(0);
            }
            if (sameState(old, fresh)) {
                return;
            }
            patch.put("on", led.isOn());
            patch.put("brightness", led.getBrightness());
            patch.put("power", led.getPower());
            replaceDevice(index, fresh);
            gatewayManager.sendCommand(led.getChannel(), on ? value : 0);
        } else {
            ActuatorDevice actuator = (ActuatorDevice) fresh;
            actuator.setOn(on);
            actuator.setPower(on ? 100 : 0);
            if (sameState(old, fresh)) {
                return;
            }
            patch.put("on", actuator.isOn());
            patch.put("power", actuator.getPower());
            replaceDevice(index, fresh);
            gatewayManager.sendCommand(actuator.getChannel(), on ? 100 : 0);
        }
        FarmApi.updateDevice(deviceId, patch, new RestClient.Callback<Device>() {
            @Override
            public void onSuccess(Device data) {
            }

            @Override
            public void onFailure(String message) {
            }
        });
    }

    private void replaceDevice(int index, Device fresh) {
        List<Device> current = devices.getValue();
        if (current == null || index < 0 || index >= current.size()) {
            return;
        }
        List<Device> copy = new ArrayList<>(current);
        copy.set(index, fresh);
        devices.setValue(copy);
    }

    private boolean sameState(Device a, Device b) {
        if (!(a instanceof ActuatorDevice) || !(b instanceof ActuatorDevice)) {
            return false;
        }
        ActuatorDevice x = (ActuatorDevice) a;
        ActuatorDevice y = (ActuatorDevice) b;
        if (x.isOn() != y.isOn() || x.getPower() != y.getPower()) {
            return false;
        }
        if (x instanceof LightDevice && y instanceof LightDevice) {
            return ((LightDevice) x).getBrightness() == ((LightDevice) y).getBrightness();
        }
        return true;
    }

    private Device copyDevice(Device d) {
        return RestClient.GSON.fromJson(RestClient.GSON.toJson(d), Device.class);
    }

    private Device findDevice(List<Device> list, String id) {
        if (list == null || id == null) {
            return null;
        }
        for (Device d : list) {
            if (id.equals(d.getId())) {
                return d;
            }
        }
        return null;
    }

    // ---------------- 规则与告警 ----------------

    /** 保存规则：先本地乐观更新，再 PATCH 到 json-server */
    public void saveRule(AlarmRule rule) {
        if (rule == null || rule.getId() == null) {
            return;
        }
        AlarmRule copy = RestClient.GSON.fromJson(RestClient.GSON.toJson(rule), AlarmRule.class);
        List<AlarmRule> current = rules.getValue();
        if (current != null) {
            List<AlarmRule> list = new ArrayList<>(current);
            for (int i = 0; i < list.size(); i++) {
                if (copy.getId().equals(list.get(i).getId())) {
                    list.set(i, copy);
                    break;
                }
            }
            rules.setValue(list);
        }
        FarmApi.updateRule(copy, new RestClient.Callback<AlarmRule>() {
            @Override
            public void onSuccess(AlarmRule data) {
            }

            @Override
            public void onFailure(String message) {
                event.setValue("规则保存失败：" + message);
            }
        });
    }

    /** 把告警标记为已处理并同步到 json-server */
    public void markAlarmHandled(long alarmId) {
        List<AlarmRecord> current = alarms.getValue();
        if (current == null) {
            return;
        }
        List<AlarmRecord> list = new ArrayList<>();
        AlarmRecord target = null;
        for (AlarmRecord a : current) {
            if (a.getId() == alarmId && !a.isHandled()) {
                AlarmRecord copy = RestClient.GSON.fromJson(RestClient.GSON.toJson(a), AlarmRecord.class);
                copy.setHandled(true);
                target = copy;
                list.add(copy);
            } else {
                list.add(a);
            }
        }
        if (target == null) {
            return;
        }
        alarms.setValue(list);
        FarmApi.updateAlarm(target, new RestClient.Callback<AlarmRecord>() {
            @Override
            public void onSuccess(AlarmRecord data) {
            }

            @Override
            public void onFailure(String message) {
                event.setValue("告警状态更新失败：" + message);
            }
        });
    }
}

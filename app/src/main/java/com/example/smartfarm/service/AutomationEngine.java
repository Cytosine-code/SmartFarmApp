package com.example.smartfarm.service;

import com.example.smartfarm.model.AlarmRecord;
import com.example.smartfarm.model.AlarmRule;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.LightDevice;
import com.example.smartfarm.model.MetricNames;
import com.example.smartfarm.model.Reading;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 阈值预警与设备联动引擎（纯 Java，不依赖 Android，可单独运行测试）。
 *
 * 输入：一次采集数据 + 全部设备 + 全部规则
 * 输出：需要落库的告警列表 + 需要下发给设备的联动指令列表
 */
public class AutomationEngine {

    /** 一条联动指令：把某台设备打开到 value（0 表示关闭） */
    public static class Command {
        public final String deviceId;
        public final int value;

        public Command(String deviceId, int value) {
            this.deviceId = deviceId;
            this.value = value;
        }

        public boolean isOn() {
            return value > 0;
        }
    }

    /** 一次评估的结果 */
    public static class Evaluation {
        private final List<AlarmRecord> alarms = new ArrayList<>();
        private final List<Command> commands = new ArrayList<>();

        public List<AlarmRecord> getAlarms() {
            return alarms;
        }

        public List<Command> getCommands() {
            return commands;
        }
    }

    /**
     * 评估规则并计算联动指令（无状态调用：把全部受管设备视为自动联动接管，兼容单元测试）。
     */
    public Evaluation evaluate(Reading reading, List<Device> devices, List<AlarmRule> rules) {
        return evaluate(reading, devices, rules, null);
    }

    /**
     * 评估规则并计算联动指令。
     *
     * 联动策略：
     * 1. 只处理 enabled && autoLink 且配置了 linkDeviceId 的规则；
     * 2. 方向为 low 的规则在 value &lt; low 时要求联动，方向为 high 的规则在 value &gt; high 时要求联动；
     * 3. 多条规则要求同一台设备时取较大的输出值；
     * 4. 设备当前状态已满足要求时不再重复下发指令；
     * 5. 只自动关闭「由自动联动开启（记录在 autoDriven 中）」且当前不再被规则要求的设备，
     *    用户手动开启的设备不会被联动逻辑误关；autoDriven 传 null 时视为全部受管设备都由联动接管。
     *
     * @param autoDriven 由自动联动开启的设备 id 集合，由调用方（FarmRepository）维护
     */
    public Evaluation evaluate(Reading reading, List<Device> devices, List<AlarmRule> rules,
                               Set<String> autoDriven) {
        Evaluation result = new Evaluation();
        if (reading == null || rules == null) {
            return result;
        }

        Map<String, Integer> desired = new LinkedHashMap<>();
        Set<String> managedDevices = new LinkedHashSet<>();

        for (AlarmRule rule : rules) {
            if (rule == null || !rule.isEnabled()) {
                continue;
            }
            double value = reading.getValue(rule.getMetric());
            boolean low = rule.isBelow(value);
            boolean high = rule.isAbove(value);

            if (low || high) {
                AlarmRecord record = new AlarmRecord();
                record.setRuleId(rule.getId());
                record.setTime(reading.getTime());
                record.setMetric(rule.getMetric());
                record.setLevel(high ? AlarmRecord.LEVEL_HIGH : AlarmRecord.LEVEL_LOW);
                record.setValue(value);
                record.setHandled(false);
                record.setMessage(buildMessage(rule, value, high));
                result.getAlarms().add(record);
            }

            if (!rule.isAutoLink()) {
                continue;
            }
            String deviceId = rule.getLinkDeviceId();
            if (deviceId == null || deviceId.trim().isEmpty()) {
                continue;
            }
            managedDevices.add(deviceId);

            boolean needLink;
            if (AlarmRule.DIRECTION_HIGH.equals(rule.getLinkDirection())) {
                needLink = high;
            } else {
                needLink = low;
            }
            if (needLink) {
                int valueToSend = Math.max(1, Math.min(100, rule.getLinkValue()));
                Integer old = desired.get(deviceId);
                desired.put(deviceId, old == null ? valueToSend : Math.max(old, valueToSend));
            }
        }

        if (devices == null) {
            return result;
        }

        // 需要开启/调节的设备
        for (Map.Entry<String, Integer> entry : desired.entrySet()) {
            Device device = findDevice(devices, entry.getKey());
            if (device == null || !device.isControllable() || !device.isOnline()) {
                continue;
            }
            int target = entry.getValue();
            if (!isSatisfied(device, target)) {
                result.getCommands().add(new Command(entry.getKey(), target));
            }
        }

        // 由自动联动接管、但当前不再需要运行的设备，自动关闭（人工开启的设备不动）
        for (String deviceId : managedDevices) {
            if (desired.containsKey(deviceId)) {
                continue;
            }
            if (autoDriven != null && !autoDriven.contains(deviceId)) {
                continue;
            }
            Device device = findDevice(devices, deviceId);
            if (device == null || !device.isControllable() || !device.isOnline()) {
                continue;
            }
            if (device instanceof com.example.smartfarm.model.ActuatorDevice
                    && ((com.example.smartfarm.model.ActuatorDevice) device).isOn()) {
                result.getCommands().add(new Command(deviceId, 0));
            }
        }
        return result;
    }

    private static boolean isSatisfied(Device device, int target) {
        if (!(device instanceof com.example.smartfarm.model.ActuatorDevice)) {
            return true;
        }
        com.example.smartfarm.model.ActuatorDevice actuator =
                (com.example.smartfarm.model.ActuatorDevice) device;
        if (!actuator.isOn()) {
            return false;
        }
        if (actuator instanceof LightDevice) {
            return ((LightDevice) actuator).getBrightness() == target;
        }
        return true;
    }

    private static Device findDevice(List<Device> devices, String id) {
        for (Device d : devices) {
            if (d != null && id.equals(d.getId())) {
                return d;
            }
        }
        return null;
    }

    private static String buildMessage(AlarmRule rule, double value, boolean high) {
        String unit = rule.getUnit() == null ? "" : rule.getUnit();
        String dir = high ? "高于上限" : "低于下限";
        return String.format(Locale.CHINA, "%s %s，当前 %s%s（阈值 %s ~ %s%s）",
                rule.getName(), dir, MetricNames.format(rule.getMetric(), value), unit,
                AlarmRule.trim(rule.getLow()), AlarmRule.trim(rule.getHigh()), unit);
    }
}

package com.example.smartfarm.net;

import com.example.smartfarm.model.AlarmRecord;
import com.example.smartfarm.model.AlarmRule;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.Reading;
import com.example.smartfarm.model.User;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

/**
 * json-server REST 接口集合：
 * /users、/devices、/readings、/rules、/alarms。
 */
public final class FarmApi {
    /** 账号或密码错误 */
    public static final String ERR_AUTH = "__auth__";

    private FarmApi() {
    }

    private static Type listOf(Class<?> clazz) {
        return TypeToken.getParameterized(List.class, clazz).getType();
    }

    /** 登录：GET /users?username=xxx，再比对密码 */
    public static void login(String username, String password, RestClient.Callback<User> callback) {
        RestClient.get("/users?username=" + RestClient.encode(username), listOf(User.class),
                new RestClient.Callback<List<User>>() {
                    @Override
                    public void onSuccess(List<User> data) {
                        User user = data == null || data.isEmpty() ? null : data.get(0);
                        if (user == null || !password.equals(user.getPassword())) {
                            callback.onFailure(ERR_AUTH);
                        } else {
                            callback.onSuccess(user);
                        }
                    }

                    @Override
                    public void onFailure(String message) {
                        callback.onFailure(message);
                    }
                });
    }

    // ---------------- 设备 ----------------

    public static void devices(RestClient.Callback<List<Device>> callback) {
        RestClient.get("/devices", listOf(Device.class), callback);
    }

    public static void updateDevice(String id, Map<String, Object> patch, RestClient.Callback<Device> callback) {
        RestClient.patch("/devices/" + id, patch, Device.class, callback);
    }

    // ---------------- 采集数据 ----------------

    public static void readings(RestClient.Callback<List<Reading>> callback) {
        RestClient.get("/readings?_sort=time&_order=desc&_limit=30", listOf(Reading.class), callback);
    }

    public static void addReading(Reading reading, RestClient.Callback<Reading> callback) {
        RestClient.post("/readings", reading, Reading.class, callback);
    }

    // ---------------- 预警规则 ----------------

    public static void rules(RestClient.Callback<List<AlarmRule>> callback) {
        RestClient.get("/rules", listOf(AlarmRule.class), callback);
    }

    public static void updateRule(AlarmRule rule, RestClient.Callback<AlarmRule> callback) {
        RestClient.patch("/rules/" + rule.getId(), rule, AlarmRule.class, callback);
    }

    // ---------------- 告警记录 ----------------

    public static void alarms(RestClient.Callback<List<AlarmRecord>> callback) {
        RestClient.get("/alarms?_sort=time&_order=desc", listOf(AlarmRecord.class), callback);
    }

    public static void addAlarm(AlarmRecord alarm, RestClient.Callback<AlarmRecord> callback) {
        RestClient.post("/alarms", alarm, AlarmRecord.class, callback);
    }

    public static void updateAlarm(AlarmRecord alarm, RestClient.Callback<AlarmRecord> callback) {
        RestClient.patch("/alarms/" + alarm.getId(), alarm, AlarmRecord.class, callback);
    }
}

package com.example.smartfarm.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.lang.reflect.Type;

/**
 * 设备多态反序列化器：根据 json-server 返回的 type 字段，
 * 把一条 JSON 记录还原成 GatewayDevice / SensorDevice / LightDevice / ActuatorDevice。
 */
public class DeviceDeserializer implements JsonDeserializer<Device> {
    @Override
    public Device deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
            throws JsonParseException {
        JsonObject obj = json.getAsJsonObject();
        String type = obj.has("type") && !obj.get("type").isJsonNull()
                ? obj.get("type").getAsString() : Device.TYPE_SENSOR;
        Class<? extends Device> clazz;
        if (Device.TYPE_GATEWAY.equals(type)) {
            clazz = GatewayDevice.class;
        } else if (Device.TYPE_LED.equals(type)) {
            clazz = LightDevice.class;
        } else if (Device.TYPE_PUMP.equals(type) || Device.TYPE_VALVE.equals(type) || Device.TYPE_FAN.equals(type)) {
            clazz = ActuatorDevice.class;
        } else {
            clazz = SensorDevice.class;
        }
        return context.deserialize(obj, clazz);
    }
}

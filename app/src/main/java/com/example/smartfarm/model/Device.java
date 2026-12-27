package com.example.smartfarm.model;

/**
 * 设备抽象基类：传感器、执行器、补光灯、网关都继承自它。
 * 对应 json-server 的 /devices 资源，具体子类由 {@link DeviceDeserializer} 按 type 字段创建。
 */
public abstract class Device {
    public static final String TYPE_GATEWAY = "gateway";
    public static final String TYPE_SENSOR = "sensor";
    public static final String TYPE_PUMP = "pump";
    public static final String TYPE_VALVE = "valve";
    public static final String TYPE_LED = "led";
    public static final String TYPE_FAN = "fan";

    private String id;
    private String name;
    private String type;
    private String location;
    private boolean online;

    protected Device() {
    }

    protected Device(String id, String name, String type, String location) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.location = location;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    /** 设备类型的中文名称，由子类实现（面向对象的多态） */
    public abstract String getTypeName();

    /** 是否可以下发控制指令 */
    public boolean isControllable() {
        return false;
    }

    /** 列表项副标题：位置 + 当前状态 */
    public String getSummary() {
        return location == null ? "" : location;
    }
}

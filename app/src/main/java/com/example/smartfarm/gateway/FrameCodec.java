package com.example.smartfarm.gateway;

import com.example.smartfarm.model.Reading;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 网关通信帧编解码（纯 Java，可单独测试）。
 *
 * 数据帧：$DATA,T=26.4,H=61,L=520,C=480,ST=21.3,SH=36*7A
 * 指令帧：$CMD,pump,1*3F
 * 应答帧：$ACK,pump,1*3F
 * 校验：$ 与 * 之间所有字符的逐字节异或，表示为两位大写十六进制。
 */
public final class FrameCodec {
    private static final String TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    private FrameCodec() {
    }

    /** 计算校验和 */
    public static String checksum(String content) {
        int x = 0;
        for (int i = 0; i < content.length(); i++) {
            x ^= content.charAt(i);
        }
        return String.format(Locale.US, "%02X", x & 0xFF);
    }

    /** 组装控制指令帧：value 为 0 表示关闭，1~100 表示开启强度 */
    public static String buildCommand(String channel, int value) {
        String content = "CMD," + channel + "," + value;
        return "$" + content + "*" + checksum(content);
    }

    /** 把采集数据组装成数据帧 */
    public static String buildData(Reading r) {
        String content = String.format(Locale.US, "DATA,T=%.1f,H=%.0f,L=%.0f,C=%.0f,ST=%.1f,SH=%.0f",
                r.getTemperature(), r.getHumidity(), r.getLight(), r.getCo2(),
                r.getSoilTemperature(), r.getSoilHumidity());
        return "$" + content + "*" + checksum(content);
    }

    /** 校验帧格式与校验和 */
    public static boolean verify(String frame) {
        if (frame == null) {
            return false;
        }
        String f = frame.trim();
        if (!f.startsWith("$")) {
            return false;
        }
        int star = f.lastIndexOf('*');
        if (star <= 1 || star != f.length() - 3) {
            return false;
        }
        String content = f.substring(1, star);
        String cs = f.substring(star + 1);
        return checksum(content).equalsIgnoreCase(cs);
    }

    /** 解析数据帧，格式或校验不通过时返回 null */
    public static Reading parseData(String frame) {
        if (!verify(frame)) {
            return null;
        }
        String f = frame.trim();
        String content = f.substring(1, f.lastIndexOf('*'));
        String[] parts = content.split(",");
        if (parts.length < 2 || !"DATA".equals(parts[0])) {
            return null;
        }
        Reading r = new Reading();
        try {
            for (int i = 1; i < parts.length; i++) {
                String[] kv = parts[i].split("=");
                if (kv.length != 2) {
                    continue;
                }
                double v = Double.parseDouble(kv[1]);
                switch (kv[0]) {
                    case "T":
                        r.setTemperature(v);
                        break;
                    case "H":
                        r.setHumidity(v);
                        break;
                    case "L":
                        r.setLight(v);
                        break;
                    case "C":
                        r.setCo2(v);
                        break;
                    case "ST":
                        r.setSoilTemperature(v);
                        break;
                    case "SH":
                        r.setSoilHumidity(v);
                        break;
                    default:
                        break;
                }
            }
        } catch (NumberFormatException e) {
            return null;
        }
        r.setTime(new SimpleDateFormat(TIME_PATTERN, Locale.CHINA).format(new Date()));
        return r;
    }

    /** 解析应答帧，返回 [channel, value]，非法帧返回 null */
    public static String[] parseAck(String frame) {
        if (!verify(frame)) {
            return null;
        }
        String f = frame.trim();
        String content = f.substring(1, f.lastIndexOf('*'));
        String[] parts = content.split(",");
        if (parts.length != 3 || !"ACK".equals(parts[0])) {
            return null;
        }
        return new String[]{parts[1], parts[2]};
    }

    /** 应答帧 */
    public static String buildAck(String channel, int value) {
        String content = "ACK," + channel + "," + value;
        return "$" + content + "*" + checksum(content);
    }
}

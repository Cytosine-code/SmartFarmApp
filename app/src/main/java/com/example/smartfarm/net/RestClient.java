package com.example.smartfarm.net;

import android.os.Handler;
import android.os.Looper;

import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.DeviceDeserializer;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URLEncoder;

import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * OkHttp3 网络层封装：统一处理 BASE_URL、JSON 序列化、线程切换与错误回调。
 * 真机调试：USB 连接后执行 adb reverse tcp:3000 tcp:3000，把手机的
 * 127.0.0.1:3000 转发到电脑上的 json-server；若改用 Android 官方模拟器，
 * 把地址改为 http://10.0.2.2:3000 即可（模拟器用该地址指向宿主机）。
 */
public final class RestClient {
    public static final String BASE_URL = "http://127.0.0.1:3000";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    public static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(Device.class, new DeviceDeserializer())
            .create();

    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            .build();

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private RestClient() {
    }

    public interface Callback<T> {
        void onSuccess(T data);

        void onFailure(String message);
    }

    public static <T> void get(String path, Type type, Callback<T> callback) {
        enqueue("GET", path, null, type, callback);
    }

    public static <T> void post(String path, Object body, Type type, Callback<T> callback) {
        enqueue("POST", path, body, type, callback);
    }

    public static <T> void patch(String path, Object body, Type type, Callback<T> callback) {
        enqueue("PATCH", path, body, type, callback);
    }

    @SuppressWarnings("unchecked")
    private static <T> void enqueue(String method, final String path, Object body, final Type type,
                                    final Callback<T> callback) {
        RequestBody requestBody = body == null ? null : RequestBody.create(JSON, GSON.toJson(body));
        Request.Builder builder = new Request.Builder().url(BASE_URL + path);
        if ("POST".equals(method)) {
            builder.post(requestBody);
        } else if ("PATCH".equals(method)) {
            builder.patch(requestBody);
        } else {
            builder.get();
        }

        CLIENT.newCall(builder.build()).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                final String message = e.getMessage() == null ? "网络异常" : e.getMessage();
                MAIN.post(() -> callback.onFailure(message));
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (ResponseBody responseBody = response.body()) {
                    String text = responseBody == null ? "" : responseBody.string();
                    if (!response.isSuccessful()) {
                        final int code = response.code();
                        MAIN.post(() -> callback.onFailure("HTTP " + code));
                        return;
                    }
                    final T data;
                    if (type == null || type == Void.class) {
                        data = null;
                    } else if (type == String.class) {
                        data = (T) text;
                    } else {
                        data = GSON.fromJson(text, type);
                    }
                    MAIN.post(() -> callback.onSuccess(data));
                } catch (Exception e) {
                    final String message = e.getMessage() == null ? "数据解析失败" : e.getMessage();
                    MAIN.post(() -> callback.onFailure(message));
                }
            }
        });
    }

    /** URL 参数编码（中文用户名等） */
    public static String encode(String text) {
        try {
            return URLEncoder.encode(text == null ? "" : text, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}

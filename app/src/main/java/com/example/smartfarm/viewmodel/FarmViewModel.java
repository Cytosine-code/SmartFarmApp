package com.example.smartfarm.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.smartfarm.model.AlarmRecord;
import com.example.smartfarm.model.AlarmRule;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.GatewayInfo;
import com.example.smartfarm.model.Reading;
import com.example.smartfarm.model.User;
import com.example.smartfarm.repository.FarmRepository;

import java.util.List;

/**
 * 主界面共享的 ViewModel：Activity 与 5 个 Fragment 通过它读取同一份实时状态。
 */
public class FarmViewModel extends AndroidViewModel {
    private final FarmRepository repository;

    public FarmViewModel(@NonNull Application application) {
        super(application);
        repository = FarmRepository.get(application);
    }

    public LiveData<User> getUser() {
        return repository.getUser();
    }

    public LiveData<List<Device>> getDevices() {
        return repository.getDevices();
    }

    public LiveData<List<Reading>> getHistory() {
        return repository.getHistory();
    }

    public LiveData<Reading> getLatestReading() {
        return repository.getLatestReading();
    }

    public LiveData<List<AlarmRule>> getRules() {
        return repository.getRules();
    }

    public LiveData<List<AlarmRecord>> getAlarms() {
        return repository.getAlarms();
    }

    public LiveData<GatewayInfo> getGatewayInfo() {
        return repository.getGatewayInfo();
    }

    public LiveData<String> getEvent() {
        return repository.getEvent();
    }

    public void clearEvent() {
        repository.clearEvent();
    }

    public void refresh() {
        repository.refreshAll();
    }

    public void startGateway() {
        repository.startGateway();
    }

    public void useSimulator() {
        repository.useSimulator();
    }

    public void connectBluetooth(String mac, String name) {
        repository.connectBluetooth(mac, name);
    }

    public void setDeviceOn(String deviceId, boolean on) {
        repository.setDeviceOn(deviceId, on);
    }

    public void setLightBrightness(String deviceId, int brightness) {
        repository.setLightBrightness(deviceId, brightness);
    }

    public void saveRule(AlarmRule rule) {
        repository.saveRule(rule);
    }

    public void markAlarmHandled(long alarmId) {
        repository.markAlarmHandled(alarmId);
    }
}

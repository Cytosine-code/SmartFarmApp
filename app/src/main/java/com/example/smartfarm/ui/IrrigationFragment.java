package com.example.smartfarm.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.smartfarm.R;
import com.example.smartfarm.model.AlarmRule;
import com.example.smartfarm.model.ActuatorDevice;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.Reading;
import com.example.smartfarm.viewmodel.FarmViewModel;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.List;

/**
 * 智能灌溉页：展示土壤温湿度，控制水泵与水阀，并可开启“自动灌溉”联动。
 */
public class IrrigationFragment extends Fragment {
    private FarmViewModel viewModel;
    private TextView tvSoilMoisture;
    private ProgressBar pbSoil;
    private TextView tvSoilLevel;
    private TextView tvSoilTemp;
    private SwitchMaterial swAuto;
    private TextView tvAutoTip;
    private TextView tvStatus;
    private SwitchMaterial swPump;
    private SwitchMaterial swValve;
    private TextView tvPumpState;
    private TextView tvValveState;

    private final List<Device> devices = new ArrayList<>();
    private ActuatorDevice pump;
    private ActuatorDevice valve;
    private AlarmRule soilRule;
    private boolean binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_irrigation, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(FarmViewModel.class);

        tvSoilMoisture = view.findViewById(R.id.tv_soil_moisture);
        pbSoil = view.findViewById(R.id.pb_soil);
        tvSoilLevel = view.findViewById(R.id.tv_soil_level);
        tvSoilTemp = view.findViewById(R.id.tv_soil_temp);
        swAuto = view.findViewById(R.id.sw_auto_irrigation);
        tvAutoTip = view.findViewById(R.id.tv_auto_irrigation_tip);
        tvStatus = view.findViewById(R.id.tv_irrigation_status);
        swPump = view.findViewById(R.id.sw_pump);
        swValve = view.findViewById(R.id.sw_valve);
        tvPumpState = view.findViewById(R.id.tv_pump_state);
        tvValveState = view.findViewById(R.id.tv_valve_state);

        swPump.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding || pump == null) {
                return;
            }
            viewModel.setDeviceOn(pump.getId(), isChecked);
            Toast.makeText(requireContext(), getString(isChecked
                    ? R.string.irrigation_switch_on : R.string.irrigation_switch_off,
                    getString(R.string.device_pump)), Toast.LENGTH_SHORT).show();
        });

        swValve.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding || valve == null) {
                return;
            }
            viewModel.setDeviceOn(valve.getId(), isChecked);
            Toast.makeText(requireContext(), getString(isChecked
                    ? R.string.irrigation_switch_on : R.string.irrigation_switch_off,
                    getString(R.string.device_valve)), Toast.LENGTH_SHORT).show();
        });

        swAuto.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding || soilRule == null) {
                return;
            }
            soilRule.setAutoLink(isChecked);
            viewModel.saveRule(soilRule);
        });

        viewModel.getDevices().observe(getViewLifecycleOwner(), list -> {
            devices.clear();
            pump = null;
            valve = null;
            if (list != null) {
                devices.addAll(list);
                for (Device d : list) {
                    if (d instanceof ActuatorDevice) {
                        if (Device.TYPE_PUMP.equals(d.getType())) {
                            pump = (ActuatorDevice) d;
                        } else if (Device.TYPE_VALVE.equals(d.getType())) {
                            valve = (ActuatorDevice) d;
                        }
                    }
                }
            }
            binding = true;
            if (pump != null) {
                swPump.setChecked(pump.isOn());
                swPump.setEnabled(pump.isOnline());
                bindActuatorState(pump, tvPumpState);
            }
            if (valve != null) {
                swValve.setChecked(valve.isOn());
                swValve.setEnabled(valve.isOnline());
                bindActuatorState(valve, tvValveState);
            }
            binding = false;
            bindIrrigationStatus();
        });

        viewModel.getRules().observe(getViewLifecycleOwner(), rules -> {
            soilRule = null;
            if (rules != null) {
                for (AlarmRule rule : rules) {
                    if (Reading.SOIL_HUMIDITY.equals(rule.getMetric())) {
                        soilRule = rule;
                        break;
                    }
                }
            }
            binding = true;
            swAuto.setChecked(soilRule != null && soilRule.isAutoLink());
            binding = false;
            bindAutoTip();
        });

        viewModel.getLatestReading().observe(getViewLifecycleOwner(), reading -> {
            if (reading == null) {
                return;
            }
            double moisture = reading.getSoilHumidity();
            tvSoilMoisture.setText(Reading.formatValue(Reading.SOIL_HUMIDITY, moisture));
            pbSoil.setProgress((int) Math.max(0, Math.min(100, Math.round(moisture))));
            tvSoilTemp.setText(String.format("%s ℃",
                    Reading.formatValue(Reading.SOIL_TEMPERATURE, reading.getSoilTemperature())));

            boolean low = soilRule != null && soilRule.isEnabled() && soilRule.isBelow(moisture);
            if (low) {
                tvSoilLevel.setText(R.string.state_low);
                tvSoilLevel.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning));
            } else {
                tvSoilLevel.setText(R.string.state_normal);
                tvSoilLevel.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand));
            }
        });
    }

    private void bindActuatorState(ActuatorDevice device, TextView stateView) {
        int textRes;
        int bgRes;
        int colorRes;
        if (!device.isOnline()) {
            textRes = R.string.irrigation_offline;
            bgRes = R.drawable.bg_pill_gray;
            colorRes = R.color.offline;
        } else if (device.isOn()) {
            textRes = R.string.irrigation_running;
            bgRes = R.drawable.bg_pill_green;
            colorRes = R.color.brand;
        } else {
            textRes = R.string.irrigation_idle;
            bgRes = R.drawable.bg_pill_gray;
            colorRes = R.color.textSecondary;
        }
        stateView.setText(textRes);
        stateView.setBackgroundResource(bgRes);
        stateView.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
    }

    private void bindAutoTip() {
        if (soilRule == null) {
            tvAutoTip.setText(R.string.irrigation_rule_missing);
        } else if (soilRule.isAutoLink()) {
            tvAutoTip.setText(getString(R.string.irrigation_auto_tip, AlarmRule.trim(soilRule.getLow())));
        } else {
            tvAutoTip.setText(R.string.irrigation_auto_tip_off);
        }
    }

    private void bindIrrigationStatus() {
        boolean active = (pump != null && pump.isOn()) || (valve != null && valve.isOn());
        tvStatus.setText(active ? R.string.irrigation_watering : R.string.irrigation_standby);
    }
}

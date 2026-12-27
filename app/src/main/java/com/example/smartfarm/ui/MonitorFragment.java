package com.example.smartfarm.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartfarm.R;
import com.example.smartfarm.model.AlarmRecord;
import com.example.smartfarm.model.AlarmRule;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.SensorDevice;
import com.example.smartfarm.viewmodel.FarmViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * 环境监测页：传感器列表、预警规则 / 告警记录入口、历史采集记录。
 */
public class MonitorFragment extends Fragment {
    private FarmViewModel viewModel;
    private TextView tvSensorOnline;
    private TextView tvRuleSummary;
    private TextView tvAlarmSummary;
    private TextView tvHistoryCount;

    private final SensorAdapter sensorAdapter = new SensorAdapter();
    private final ReadingAdapter readingAdapter = new ReadingAdapter();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_monitor, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(FarmViewModel.class);

        tvSensorOnline = view.findViewById(R.id.tv_sensor_online);
        tvRuleSummary = view.findViewById(R.id.tv_rule_summary);
        tvAlarmSummary = view.findViewById(R.id.tv_alarm_summary);
        tvHistoryCount = view.findViewById(R.id.tv_history_count);

        RecyclerView rvSensors = view.findViewById(R.id.rv_sensors);
        rvSensors.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvSensors.setAdapter(sensorAdapter);

        RecyclerView rvReadings = view.findViewById(R.id.rv_readings);
        rvReadings.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReadings.setAdapter(readingAdapter);

        view.findViewById(R.id.card_rules).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ThresholdActivity.class)));
        view.findViewById(R.id.card_alarms).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AlarmActivity.class)));

        observe();
    }

    private void observe() {
        viewModel.getDevices().observe(getViewLifecycleOwner(), devices -> {
            List<SensorDevice> sensors = new ArrayList<>();
            int online = 0;
            int total = 0;
            if (devices != null) {
                for (Device d : devices) {
                    if (d instanceof SensorDevice) {
                        SensorDevice sensor = (SensorDevice) d;
                        sensors.add(sensor);
                        total++;
                        if (sensor.isOnline()) {
                            online++;
                        }
                    }
                }
            }
            sensorAdapter.submitList(sensors);
            tvSensorOnline.setText(getString(R.string.monitor_online_count, online, total));
        });

        viewModel.getHistory().observe(getViewLifecycleOwner(), list -> {
            List<com.example.smartfarm.model.Reading> readings =
                    list == null ? new ArrayList<>() : list;
            readingAdapter.submitList(readings);
            tvHistoryCount.setText(getString(R.string.monitor_history_count, readings.size()));
        });

        viewModel.getRules().observe(getViewLifecycleOwner(), rules -> {
            int enabled = 0;
            if (rules != null) {
                for (AlarmRule rule : rules) {
                    if (rule.isEnabled()) {
                        enabled++;
                    }
                }
            }
            tvRuleSummary.setText(getString(R.string.monitor_rule_badge, enabled));
        });

        viewModel.getAlarms().observe(getViewLifecycleOwner(), alarms -> {
            int pending = 0;
            if (alarms != null) {
                for (AlarmRecord record : alarms) {
                    if (!record.isHandled()) {
                        pending++;
                    }
                }
            }
            if (pending > 0) {
                tvAlarmSummary.setText(getString(R.string.monitor_alarm_badge, pending));
            } else {
                tvAlarmSummary.setText(R.string.monitor_alarm_none);
            }
        });
    }
}

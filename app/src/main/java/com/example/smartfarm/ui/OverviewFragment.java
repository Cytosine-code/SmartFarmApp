package com.example.smartfarm.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartfarm.R;
import com.example.smartfarm.model.AlarmRecord;
import com.example.smartfarm.model.AlarmRule;
import com.example.smartfarm.model.GatewayInfo;
import com.example.smartfarm.model.Reading;
import com.example.smartfarm.model.User;
import com.example.smartfarm.viewmodel.FarmViewModel;
import com.example.smartfarm.widget.TrendView;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * 总览页：问候栏、网关状态、四个关键参数卡片、实时趋势图与最新告警。
 */
public class OverviewFragment extends Fragment {
    private FarmViewModel viewModel;
    private TrendView trendView;
    private TextView tvHello;
    private TextView tvFarm;
    private TextView tvGatewayState;
    private TextView tvGatewayInfo;
    private TextView tvTrendUpdated;
    private TextView tvAlarmEmpty;
    private TextView tvTempValue;
    private TextView tvTempState;
    private TextView tvHumValue;
    private TextView tvHumState;
    private TextView tvLightValue;
    private TextView tvLightState;
    private TextView tvCo2Value;
    private TextView tvCo2State;

    private final AlarmAdapter alarmAdapter = new AlarmAdapter(null);
    private final List<Reading> historyList = new ArrayList<>();
    private final List<AlarmRule> ruleList = new ArrayList<>();
    private Reading latest;
    private String currentMetric = Reading.TEMPERATURE;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_overview, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(FarmViewModel.class);

        tvHello = view.findViewById(R.id.tv_overview_hello);
        tvFarm = view.findViewById(R.id.tv_overview_farm);
        tvGatewayState = view.findViewById(R.id.tv_gateway_state);
        tvGatewayInfo = view.findViewById(R.id.tv_gateway_info);
        tvTrendUpdated = view.findViewById(R.id.tv_trend_updated);
        tvAlarmEmpty = view.findViewById(R.id.tv_alarm_empty);
        tvTempValue = view.findViewById(R.id.tv_temp_value);
        tvTempState = view.findViewById(R.id.tv_temp_state);
        tvHumValue = view.findViewById(R.id.tv_hum_value);
        tvHumState = view.findViewById(R.id.tv_hum_state);
        tvLightValue = view.findViewById(R.id.tv_light_value);
        tvLightState = view.findViewById(R.id.tv_light_state);
        tvCo2Value = view.findViewById(R.id.tv_co2_value);
        tvCo2State = view.findViewById(R.id.tv_co2_state);
        trendView = view.findViewById(R.id.trend_view);

        RecyclerView rvAlarms = view.findViewById(R.id.rv_overview_alarms);
        rvAlarms.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvAlarms.setAdapter(alarmAdapter);

        view.findViewById(R.id.iv_profile).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ProfileActivity.class)));
        view.findViewById(R.id.tv_view_alarms).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AlarmActivity.class)));

        ChipGroup chipGroup = view.findViewById(R.id.chip_group_metric);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chip_temp) {
                currentMetric = Reading.TEMPERATURE;
            } else if (id == R.id.chip_humidity) {
                currentMetric = Reading.HUMIDITY;
            } else if (id == R.id.chip_light) {
                currentMetric = Reading.LIGHT;
            } else if (id == R.id.chip_co2) {
                currentMetric = Reading.CO2;
            }
            updateTrend();
        });

        observe();
    }

    private void observe() {
        viewModel.getUser().observe(getViewLifecycleOwner(), user -> {
            if (user == null) {
                return;
            }
            bindUser(user);
        });

        viewModel.getLatestReading().observe(getViewLifecycleOwner(), reading -> {
            if (reading == null) {
                return;
            }
            latest = reading;
            bindMetricValues(reading);
            tvTrendUpdated.setText(getString(R.string.overview_updated, MetricMeta.clock(reading.getTime())));
            bindMetricStates();
        });

        viewModel.getHistory().observe(getViewLifecycleOwner(), list -> {
            historyList.clear();
            if (list != null) {
                historyList.addAll(list);
            }
            updateTrend();
        });

        viewModel.getRules().observe(getViewLifecycleOwner(), rules -> {
            ruleList.clear();
            if (rules != null) {
                ruleList.addAll(rules);
            }
            bindMetricStates();
        });

        viewModel.getGatewayInfo().observe(getViewLifecycleOwner(), info -> {
            if (info == null) {
                return;
            }
            bindGateway(info);
        });

        viewModel.getAlarms().observe(getViewLifecycleOwner(), alarms -> {
            List<AlarmRecord> top = new ArrayList<>();
            if (alarms != null) {
                top.addAll(alarms.subList(0, Math.min(3, alarms.size())));
            }
            alarmAdapter.submitList(top);
            tvAlarmEmpty.setVisibility(top.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void bindUser(User user) {
        tvHello.setText(getString(R.string.overview_hello, user.getDisplayName()));
        String farm = user.getFarmName() == null ? "" : user.getFarmName();
        tvFarm.setText(String.format("%s · %s", farm, getString(R.string.overview_title)));
    }

    private void bindGateway(GatewayInfo info) {
        tvGatewayState.setText(info.isConnected()
                ? R.string.overview_gateway_online : R.string.overview_gateway_offline);
        if (info.getMode() == GatewayInfo.MODE_BT) {
            tvGatewayInfo.setText(String.format("%s · %s", info.getName(), info.getDetail()));
        } else {
            tvGatewayInfo.setText(info.getDetail());
        }
    }

    private void bindMetricValues(Reading r) {
        tvTempValue.setText(Reading.formatValue(Reading.TEMPERATURE, r.getTemperature()));
        tvHumValue.setText(Reading.formatValue(Reading.HUMIDITY, r.getHumidity()));
        tvLightValue.setText(Reading.formatValue(Reading.LIGHT, r.getLight()));
        tvCo2Value.setText(Reading.formatValue(Reading.CO2, r.getCo2()));
    }

    private void bindMetricStates() {
        applyState(tvTempState, Reading.TEMPERATURE);
        applyState(tvHumState, Reading.HUMIDITY);
        applyState(tvLightState, Reading.LIGHT);
        applyState(tvCo2State, Reading.CO2);
    }

    private void applyState(TextView target, String metric) {
        int stateRes = R.string.state_normal;
        int bgRes = R.drawable.bg_pill_green;
        int colorRes = R.color.brand;
        for (AlarmRule rule : ruleList) {
            if (rule.isEnabled() && metric.equals(rule.getMetric()) && latest != null) {
                double value = latest.getValue(metric);
                if (rule.isAbove(value)) {
                    stateRes = R.string.state_high;
                    bgRes = R.drawable.bg_pill_red;
                    colorRes = R.color.danger;
                } else if (rule.isBelow(value)) {
                    stateRes = R.string.state_low;
                    bgRes = R.drawable.bg_pill_amber;
                    colorRes = R.color.warning;
                }
                break;
            }
        }
        target.setText(stateRes);
        target.setBackgroundResource(bgRes);
        target.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
    }

    private void updateTrend() {
        List<Float> values = new ArrayList<>();
        int limit = Math.min(12, historyList.size());
        for (int i = limit - 1; i >= 0; i--) {
            values.add((float) historyList.get(i).getValue(currentMetric));
        }
        int color = ContextCompat.getColor(requireContext(), MetricMeta.chartColorRes(currentMetric));
        int decimals = (Reading.TEMPERATURE.equals(currentMetric)
                || Reading.SOIL_TEMPERATURE.equals(currentMetric)) ? 1 : 0;
        trendView.setData(values, color, decimals);
    }
}

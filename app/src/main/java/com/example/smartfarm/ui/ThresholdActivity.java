package com.example.smartfarm.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartfarm.R;
import com.example.smartfarm.model.AlarmRule;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.net.RestClient;
import com.example.smartfarm.viewmodel.FarmViewModel;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 阈值预警配置页：列出全部规则，开关直接启停，点击某条规则弹出对话框编辑上下限与联动设备。
 */
public class ThresholdActivity extends AppCompatActivity {
    private FarmViewModel viewModel;
    private RuleAdapter adapter;
    private final List<Device> currentDevices = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_threshold);
        Edge.apply(this);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(FarmViewModel.class);

        adapter = new RuleAdapter(new RuleAdapter.Listener() {
            @Override
            public void onToggle(AlarmRule rule, boolean enabled) {
                rule.setEnabled(enabled);
                viewModel.saveRule(rule);
                Toast.makeText(ThresholdActivity.this,
                        enabled ? R.string.rule_toggle_on : R.string.rule_toggle_off,
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onEdit(AlarmRule rule) {
                showEditDialog(rule);
            }
        });

        RecyclerView recyclerView = findViewById(R.id.rv_rules);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        viewModel.getDevices().observe(this, devices -> {
            currentDevices.clear();
            Map<String, String> names = new HashMap<>();
            if (devices != null) {
                currentDevices.addAll(devices);
                for (Device d : devices) {
                    if (d.isControllable()) {
                        names.put(d.getId(), d.getName());
                    }
                }
            }
            adapter.setDeviceNames(names);
        });

        viewModel.getRules().observe(this, rules -> adapter.submitList(rules));
    }

    private void showEditDialog(final AlarmRule rule) {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_rule, null);
        TextView tvName = content.findViewById(R.id.tv_dialog_rule_name);
        EditText etLow = content.findViewById(R.id.et_rule_low);
        EditText etHigh = content.findViewById(R.id.et_rule_high);
        SwitchMaterial swEnable = content.findViewById(R.id.sw_rule_enable);
        SwitchMaterial swLink = content.findViewById(R.id.sw_rule_link);
        Spinner spDevice = content.findViewById(R.id.sp_link_device);
        final EditText etValue = content.findViewById(R.id.et_link_value);
        final TextView tvValueLabel = content.findViewById(R.id.tv_link_value_label);

        tvName.setText(rule.getName() + " · " + MetricMeta.label(this, rule.getMetric()));
        etLow.setText(AlarmRule.trim(rule.getLow()));
        etHigh.setText(AlarmRule.trim(rule.getHigh()));
        swEnable.setChecked(rule.isEnabled());
        swLink.setChecked(rule.isAutoLink());
        etValue.setText(String.valueOf(rule.getLinkValue()));

        final List<Device> candidates = new ArrayList<>();
        final List<String> names = new ArrayList<>();
        int selected = 0;
        for (Device d : currentDevices) {
            if (d.isControllable() && d.isOnline()) {
                if (d.getId().equals(rule.getLinkDeviceId())) {
                    selected = candidates.size();
                }
                candidates.add(d);
                names.add(d.getName());
            }
        }
        if (names.isEmpty()) {
            names.add(getString(R.string.rule_none_device));
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, names);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDevice.setAdapter(spinnerAdapter);
        if (!candidates.isEmpty()) {
            spDevice.setSelection(Math.max(0, Math.min(selected, candidates.size() - 1)));
        }

        final Runnable refreshLinkState = () -> {
            boolean link = swLink.isChecked();
            spDevice.setEnabled(link);
            etValue.setEnabled(link);
            spDevice.setAlpha(link ? 1f : 0.45f);
            etValue.setAlpha(link ? 1f : 0.45f);
            tvValueLabel.setAlpha(link ? 1f : 0.45f);
        };
        swLink.setOnCheckedChangeListener((buttonView, isChecked) -> refreshLinkState.run());
        refreshLinkState.run();

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.rule_edit_title)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    double low;
                    double high;
                    try {
                        low = Double.parseDouble(etLow.getText().toString().trim());
                        high = Double.parseDouble(etHigh.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, R.string.rule_invalid, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (low >= high) {
                        Toast.makeText(this, R.string.rule_invalid, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    AlarmRule updated = RestClient.GSON.fromJson(
                            RestClient.GSON.toJson(rule), AlarmRule.class);
                    updated.setLow(low);
                    updated.setHigh(high);
                    updated.setEnabled(swEnable.isChecked());
                    updated.setAutoLink(swLink.isChecked());

                    int position = spDevice.getSelectedItemPosition();
                    if (!candidates.isEmpty() && position >= 0 && position < candidates.size()) {
                        updated.setLinkDeviceId(candidates.get(position).getId());
                    }

                    int linkValue;
                    try {
                        linkValue = Integer.parseInt(etValue.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        linkValue = rule.getLinkValue();
                    }
                    updated.setLinkValue(Math.max(1, Math.min(100, linkValue)));

                    viewModel.saveRule(updated);
                    Toast.makeText(this, R.string.rule_saved, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                }));
        dialog.show();
    }
}

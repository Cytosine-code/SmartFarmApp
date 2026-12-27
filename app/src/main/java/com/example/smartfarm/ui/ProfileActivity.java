package com.example.smartfarm.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.smartfarm.R;
import com.example.smartfarm.model.AlarmRecord;
import com.example.smartfarm.model.AlarmRule;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.User;
import com.example.smartfarm.viewmodel.FarmViewModel;

import java.util.List;

/**
 * 个人中心：展示用户与农场信息、统计卡片，提供预警设置 / 告警记录 / 关于 / 退出登录入口。
 */
public class ProfileActivity extends AppCompatActivity {
    private TextView tvName;
    private TextView tvSub;
    private TextView tvStatDevices;
    private TextView tvStatOnline;
    private TextView tvStatAlarms;
    private TextView tvStatRules;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        Edge.apply(this);

        tvName = findViewById(R.id.tv_profile_name);
        tvSub = findViewById(R.id.tv_profile_sub);
        tvStatDevices = findViewById(R.id.tv_stat_devices);
        tvStatOnline = findViewById(R.id.tv_stat_online);
        tvStatAlarms = findViewById(R.id.tv_stat_alarms);
        tvStatRules = findViewById(R.id.tv_stat_rules);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        FarmViewModel viewModel = new ViewModelProvider(this).get(FarmViewModel.class);

        viewModel.getUser().observe(this, user -> {
            if (user == null) {
                return;
            }
            tvName.setText(user.getDisplayName());
            String role = user.getRole() == null ? getString(R.string.profile_role_admin) : user.getRole();
            String farm = user.getFarmName() == null ? "" : user.getFarmName();
            tvSub.setText(String.format("%s · %s", role, farm));
        });

        viewModel.getDevices().observe(this, devices -> {
            if (devices == null) {
                return;
            }
            int online = 0;
            for (Device d : devices) {
                if (d.isOnline()) {
                    online++;
                }
            }
            tvStatDevices.setText(String.valueOf(devices.size()));
            tvStatOnline.setText(String.valueOf(online));
        });

        viewModel.getAlarms().observe(this, alarms -> {
            if (alarms == null) {
                return;
            }
            int pending = 0;
            for (AlarmRecord a : alarms) {
                if (!a.isHandled()) {
                    pending++;
                }
            }
            tvStatAlarms.setText(String.valueOf(pending));
        });

        viewModel.getRules().observe(this, rules -> {
            if (rules == null) {
                return;
            }
            int enabled = 0;
            for (AlarmRule r : rules) {
                if (r.isEnabled()) {
                    enabled++;
                }
            }
            tvStatRules.setText(String.valueOf(enabled));
        });

        findViewById(R.id.row_threshold).setOnClickListener(v ->
                startActivity(new Intent(this, ThresholdActivity.class)));
        findViewById(R.id.row_alarms).setOnClickListener(v ->
                startActivity(new Intent(this, AlarmActivity.class)));
        findViewById(R.id.row_about).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle(R.string.profile_about)
                        .setMessage(R.string.profile_about_text)
                        .setPositiveButton(R.string.confirm, null)
                        .show());
        findViewById(R.id.btn_logout).setOnClickListener(v -> confirmLogout());
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.profile_logout)
                .setMessage(R.string.profile_logout_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, (dialog, which) -> logout())
                .show();
    }

    private void logout() {
        SharedPreferences prefs = getSharedPreferences("farm_prefs", MODE_PRIVATE);
        prefs.edit().remove("user").apply();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}

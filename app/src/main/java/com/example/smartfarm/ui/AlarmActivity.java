package com.example.smartfarm.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartfarm.R;
import com.example.smartfarm.model.AlarmRecord;
import com.example.smartfarm.viewmodel.FarmViewModel;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * 告警记录页：支持按 全部 / 未处理 / 已处理 筛选，点击未处理的卡片可标记为已处理。
 */
public class AlarmActivity extends AppCompatActivity {
    private static final int FILTER_ALL = 0;
    private static final int FILTER_PENDING = 1;
    private static final int FILTER_DONE = 2;

    private FarmViewModel viewModel;
    private AlarmAdapter adapter;
    private TextView tvEmpty;
    private List<AlarmRecord> allAlarms = new ArrayList<>();
    private int filter = FILTER_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm);
        Edge.apply(this);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        tvEmpty = findViewById(R.id.tv_alarm_empty);

        viewModel = new ViewModelProvider(this).get(FarmViewModel.class);

        adapter = new AlarmAdapter(record -> {
            viewModel.markAlarmHandled(record.getId());
            Toast.makeText(this, R.string.alarm_marked, Toast.LENGTH_SHORT).show();
        });

        RecyclerView recyclerView = findViewById(R.id.rv_alarms);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        ChipGroup chipGroup = findViewById(R.id.chip_group_alarm);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chip_pending) {
                filter = FILTER_PENDING;
            } else if (id == R.id.chip_done) {
                filter = FILTER_DONE;
            } else {
                filter = FILTER_ALL;
            }
            applyFilter();
        });

        viewModel.getAlarms().observe(this, alarms -> {
            allAlarms = alarms == null ? new ArrayList<>() : alarms;
            applyFilter();
        });
    }

    private void applyFilter() {
        List<AlarmRecord> filtered = new ArrayList<>();
        for (AlarmRecord record : allAlarms) {
            if (filter == FILTER_ALL
                    || (filter == FILTER_PENDING && !record.isHandled())
                    || (filter == FILTER_DONE && record.isHandled())) {
                filtered.add(record);
            }
        }
        adapter.submitList(filtered);
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }
}

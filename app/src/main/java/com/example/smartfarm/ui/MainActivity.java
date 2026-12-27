package com.example.smartfarm.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.smartfarm.R;
import com.example.smartfarm.viewmodel.FarmViewModel;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * 主界面：TabLayout + ViewPager2 组织 5 个 Fragment（总览 / 灌溉 / 光照 / 监测 / 设备）。
 */
public class MainActivity extends AppCompatActivity {
    private static final int[] TAB_TITLES = {
            R.string.tab_overview, R.string.tab_irrigation, R.string.tab_light,
            R.string.tab_monitor, R.string.tab_device
    };
    private static final int[] TAB_ICONS = {
            R.drawable.ic_leaf, R.drawable.ic_humidity, R.drawable.ic_light,
            R.drawable.ic_chart, R.drawable.ic_device
    };

    private FarmViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Edge.apply(this);

        viewModel = new ViewModelProvider(this).get(FarmViewModel.class);

        TabLayout tabLayout = findViewById(R.id.tab_layout);
        ViewPager2 viewPager = findViewById(R.id.view_pager);
        viewPager.setAdapter(new MainPagerAdapter(this));
        viewPager.setOffscreenPageLimit(2);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            tab.setText(TAB_TITLES[position]);
            tab.setIcon(TAB_ICONS[position]);
        }).attach();

        viewModel.getEvent().observe(this, message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                viewModel.clearEvent();
            }
        });

        viewModel.getUser().observe(this, user -> {
            if (user == null) {
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }
        });

        viewModel.refresh();
        viewModel.startGateway();
    }

    static class MainPagerAdapter extends FragmentStateAdapter {
        MainPagerAdapter(@NonNull FragmentActivity activity) {
            super(activity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    return new OverviewFragment();
                case 1:
                    return new IrrigationFragment();
                case 2:
                    return new LightFragment();
                case 3:
                    return new MonitorFragment();
                default:
                    return new DeviceFragment();
            }
        }

        @Override
        public int getItemCount() {
            return 5;
        }
    }
}

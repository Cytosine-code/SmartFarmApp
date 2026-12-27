package com.example.smartfarm.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.smartfarm.R;
import com.example.smartfarm.model.AlarmRule;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.LightDevice;
import com.example.smartfarm.model.Reading;
import com.example.smartfarm.viewmodel.FarmViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.Slider;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.List;

/**
 * 智能光照页：光照强度展示、LED 开关与无级亮度调节（步进 5%）、快捷预设与自动补光联动。
 */
public class LightFragment extends Fragment {
    private FarmViewModel viewModel;
    private TextView tvLightValue;
    private TextView tvLightRange;
    private SwitchMaterial swLed;
    private TextView tvLedState;
    private TextView tvLedBrightness;
    private Slider sliderBrightness;
    private MaterialButton btnPresetSoft;
    private MaterialButton btnPresetNormal;
    private MaterialButton btnPresetBright;
    private SwitchMaterial swAuto;
    private TextView tvAutoTip;

    private LightDevice led;
    private AlarmRule lightRule;
    private boolean binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_light, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(FarmViewModel.class);

        tvLightValue = view.findViewById(R.id.tv_light_value);
        tvLightRange = view.findViewById(R.id.tv_light_range);
        swLed = view.findViewById(R.id.sw_led);
        tvLedState = view.findViewById(R.id.tv_led_state);
        tvLedBrightness = view.findViewById(R.id.tv_led_brightness);
        sliderBrightness = view.findViewById(R.id.slider_brightness);
        btnPresetSoft = view.findViewById(R.id.btn_preset_soft);
        btnPresetNormal = view.findViewById(R.id.btn_preset_normal);
        btnPresetBright = view.findViewById(R.id.btn_preset_bright);
        swAuto = view.findViewById(R.id.sw_auto_light);
        tvAutoTip = view.findViewById(R.id.tv_light_auto_tip);

        swLed.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding || led == null) {
                return;
            }
            viewModel.setDeviceOn(led.getId(), isChecked);
        });

        sliderBrightness.addOnChangeListener((slider, value, fromUser) -> {
            tvLedBrightness.setText(getString(R.string.light_brightness_value, (int) value));
        });
        sliderBrightness.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) {
            }

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                if (binding || led == null) {
                    return;
                }
                viewModel.setLightBrightness(led.getId(), (int) slider.getValue());
            }
        });

        btnPresetSoft.setOnClickListener(v -> applyPreset(30));
        btnPresetNormal.setOnClickListener(v -> applyPreset(60));
        btnPresetBright.setOnClickListener(v -> applyPreset(100));

        swAuto.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding || lightRule == null) {
                return;
            }
            lightRule.setAutoLink(isChecked);
            viewModel.saveRule(lightRule);
        });

        observe();
    }

    private void applyPreset(int brightness) {
        if (led == null) {
            return;
        }
        viewModel.setLightBrightness(led.getId(), brightness);
    }

    private void observe() {
        viewModel.getDevices().observe(getViewLifecycleOwner(), devices -> {
            led = null;
            if (devices != null) {
                for (Device d : devices) {
                    if (d instanceof LightDevice) {
                        led = (LightDevice) d;
                        break;
                    }
                }
            }
            bindLed();
        });

        viewModel.getRules().observe(getViewLifecycleOwner(), rules -> {
            lightRule = null;
            if (rules != null) {
                for (AlarmRule rule : rules) {
                    if (Reading.LIGHT.equals(rule.getMetric())) {
                        lightRule = rule;
                        break;
                    }
                }
            }
            binding = true;
            swAuto.setChecked(lightRule != null && lightRule.isAutoLink());
            binding = false;
            bindAutoTip();
            bindRange();
        });

        viewModel.getLatestReading().observe(getViewLifecycleOwner(), reading -> {
            if (reading == null) {
                return;
            }
            tvLightValue.setText(Reading.formatValue(Reading.LIGHT, reading.getLight()));
        });
    }

    private void bindLed() {
        if (led == null) {
            return;
        }
        binding = true;
        swLed.setChecked(led.isOn());
        swLed.setEnabled(led.isOnline());
        int rounded = Math.max(0, Math.min(100, Math.round(led.getBrightness() / 5f) * 5));
        if ((int) sliderBrightness.getValue() != rounded) {
            sliderBrightness.setValue(rounded);
        }
        binding = false;

        boolean enabled = led.isOnline() && led.isOn();
        sliderBrightness.setEnabled(enabled);
        sliderBrightness.setAlpha(enabled ? 1f : 0.45f);
        btnPresetSoft.setEnabled(led.isOnline());
        btnPresetNormal.setEnabled(led.isOnline());
        btnPresetBright.setEnabled(led.isOnline());

        if (!led.isOnline()) {
            tvLedState.setText(R.string.device_offline);
            tvLedBrightness.setText(R.string.device_off);
        } else if (led.isOn()) {
            tvLedState.setText(getString(R.string.light_led_on, led.getBrightness()));
            tvLedBrightness.setText(getString(R.string.light_brightness_value, led.getBrightness()));
        } else {
            tvLedState.setText(R.string.light_led_off);
            tvLedBrightness.setText(R.string.device_off);
        }
    }

    private void bindAutoTip() {
        if (lightRule == null) {
            tvAutoTip.setText(R.string.light_rule_missing);
        } else if (lightRule.isAutoLink()) {
            tvAutoTip.setText(getString(R.string.light_auto_on_tip, AlarmRule.trim(lightRule.getLow())));
        } else {
            tvAutoTip.setText(R.string.light_auto_off_tip);
        }
    }

    private void bindRange() {
        if (lightRule != null) {
            tvLightRange.setText(getString(R.string.light_range,
                    AlarmRule.trim(lightRule.getLow()), AlarmRule.trim(lightRule.getHigh())));
        }
    }
}

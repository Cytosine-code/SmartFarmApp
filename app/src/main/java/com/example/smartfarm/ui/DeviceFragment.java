package com.example.smartfarm.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartfarm.R;
import com.example.smartfarm.model.ActuatorDevice;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.GatewayDevice;
import com.example.smartfarm.model.GatewayInfo;
import com.example.smartfarm.model.LightDevice;
import com.example.smartfarm.model.SensorDevice;
import com.example.smartfarm.viewmodel.FarmViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 智能控制中心页：网关连接管理（模拟网关 / 蓝牙网关）、设备列表与指令下发。
 */
public class DeviceFragment extends Fragment {
    private static final int REQUEST_BT_PERMISSION = 100;

    private FarmViewModel viewModel;
    private TextView tvGatewayInfo;
    private TextView tvGatewayMode;
    private TextView tvDeviceCount;
    private DeviceAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_device, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(FarmViewModel.class);

        tvGatewayInfo = view.findViewById(R.id.tv_device_gateway_info);
        tvGatewayMode = view.findViewById(R.id.tv_device_gateway_mode);
        tvDeviceCount = view.findViewById(R.id.tv_device_count);

        adapter = new DeviceAdapter(new DeviceAdapter.Listener() {
            @Override
            public void onToggle(Device device, boolean on) {
                viewModel.setDeviceOn(device.getId(), on);
            }

            @Override
            public void onClick(Device device) {
                showDeviceDetail(device);
            }
        });

        RecyclerView recyclerView = view.findViewById(R.id.rv_devices);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        view.findViewById(R.id.btn_connect_sim).setOnClickListener(v -> viewModel.useSimulator());
        view.findViewById(R.id.btn_connect_bt).setOnClickListener(v -> tryConnectBluetooth());

        observe();
    }

    private void observe() {
        viewModel.getDevices().observe(getViewLifecycleOwner(), devices -> {
            List<Device> list = devices == null ? new ArrayList<>() : devices;
            adapter.submitList(list);
            int online = 0;
            for (Device d : list) {
                if (d.isOnline()) {
                    online++;
                }
            }
            tvDeviceCount.setText(getString(R.string.device_count, list.size(), online));
        });

        viewModel.getGatewayInfo().observe(getViewLifecycleOwner(), info -> {
            if (info == null) {
                return;
            }
            tvGatewayMode.setText(info.getMode() == GatewayInfo.MODE_BT
                    ? R.string.device_mode_bt : R.string.device_mode_sim);
            if (info.getMode() == GatewayInfo.MODE_SIM) {
                tvGatewayInfo.setText(info.isConnected()
                        ? getString(R.string.device_mode_sim) + " · 2 秒/帧 · 数据已模拟"
                        : info.getDetail());
            } else {
                tvGatewayInfo.setText(String.format("%s · %s", info.getName(), info.getDetail()));
            }
        });
    }

    private void tryConnectBluetooth() {
        BluetoothManager manager = (BluetoothManager) requireContext()
                .getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter bluetoothAdapter = manager == null ? null : manager.getAdapter();
        if (bluetoothAdapter == null) {
            Toast.makeText(requireContext(), R.string.device_bt_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
            }, REQUEST_BT_PERMISSION);
            return;
        }
        showBondedDevices(bluetoothAdapter);
    }

    @SuppressLint("MissingPermission")
    private void showBondedDevices(BluetoothAdapter bluetoothAdapter) {
        Set<BluetoothDevice> bonded;
        try {
            bonded = bluetoothAdapter.getBondedDevices();
        } catch (SecurityException e) {
            Toast.makeText(requireContext(), R.string.device_bt_permission_denied, Toast.LENGTH_SHORT).show();
            return;
        }
        if (bonded == null || bonded.isEmpty()) {
            Toast.makeText(requireContext(), R.string.device_bt_no_bond, Toast.LENGTH_SHORT).show();
            return;
        }
        final List<BluetoothDevice> devices = new ArrayList<>(bonded);
        final String[] names = new String[devices.size()];
        for (int i = 0; i < devices.size(); i++) {
            BluetoothDevice device = devices.get(i);
            String name = device.getName() == null ? getString(R.string.unknown) : device.getName();
            names[i] = name + "\n" + device.getAddress();
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.device_bt_dialog_title)
                .setItems(names, (dialog, which) -> {
                    BluetoothDevice device = devices.get(which);
                    String name = device.getName() == null ? getString(R.string.unknown) : device.getName();
                    viewModel.connectBluetooth(device.getAddress(), name);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_BT_PERMISSION) {
            return;
        }
        boolean granted = grantResults.length > 0;
        for (int result : grantResults) {
            if (result != PackageManager.PERMISSION_GRANTED) {
                granted = false;
                break;
            }
        }
        if (granted) {
            tryConnectBluetooth();
        } else {
            Toast.makeText(requireContext(), R.string.device_bt_permission_denied, Toast.LENGTH_SHORT).show();
        }
    }

    private void showDeviceDetail(Device device) {
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.device_type)).append("：").append(device.getTypeName()).append("\n");
        sb.append(getString(R.string.device_location)).append("：")
                .append(device.getLocation() == null ? "-" : device.getLocation()).append("\n");
        sb.append("状态：").append(getString(device.isOnline() ? R.string.device_online : R.string.device_offline));

        if (device instanceof GatewayDevice) {
            GatewayDevice gateway = (GatewayDevice) device;
            sb.append("\n").append(getString(R.string.device_mac)).append("：").append(gateway.getMac());
            sb.append("\n").append(getString(R.string.device_firmware)).append("：").append(gateway.getFirmware());
            sb.append("\n").append(getString(R.string.device_signal)).append("：").append(gateway.getSignal()).append("%");
        } else if (device instanceof SensorDevice) {
            SensorDevice sensor = (SensorDevice) device;
            sb.append("\n").append(getString(R.string.device_channel)).append("：").append(sensor.getMetric());
            sb.append("\n当前读数：").append(MetricMeta.format(sensor.getMetric(), sensor.getValue()))
                    .append(" ").append(MetricMeta.unit(sensor.getMetric()));
        } else if (device instanceof ActuatorDevice) {
            ActuatorDevice actuator = (ActuatorDevice) device;
            sb.append("\n").append(getString(R.string.device_channel)).append("：").append(actuator.getChannel());
            sb.append("\n运行状态：").append(getString(actuator.isOn() ? R.string.device_on : R.string.device_off));
            sb.append("\n输出功率：").append(actuator.getPower()).append("%");
            if (device instanceof LightDevice) {
                sb.append("\n").append(getString(R.string.device_brightness,
                        ((LightDevice) device).getBrightness()));
            }
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.device_detail) + " · " + device.getName())
                .setMessage(sb.toString())
                .setPositiveButton(R.string.device_close, null)
                .show();
    }
}

package com.example.smartfarm.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartfarm.R;
import com.example.smartfarm.model.ActuatorDevice;
import com.example.smartfarm.model.Device;
import com.example.smartfarm.model.GatewayDevice;
import com.example.smartfarm.model.LightDevice;
import com.example.smartfarm.model.SensorDevice;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.Objects;

/**
 * 智能控制中心的设备列表适配器：
 * 根据设备类型显示不同图标，执行器显示开关，点击整行查看设备详情。
 */
public class DeviceAdapter extends ListAdapter<Device, DeviceAdapter.Holder> {

    public interface Listener {
        void onToggle(Device device, boolean on);

        void onClick(Device device);
    }

    private final Listener listener;

    private static final DiffUtil.ItemCallback<Device> DIFF =
            new DiffUtil.ItemCallback<Device>() {
                @Override
                public boolean areItemsTheSame(@NonNull Device a, @NonNull Device b) {
                    return Objects.equals(a.getId(), b.getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull Device a, @NonNull Device b) {
                    if (a.isOnline() != b.isOnline()
                            || !Objects.equals(a.getName(), b.getName())
                            || !Objects.equals(a.getSummary(), b.getSummary())) {
                        return false;
                    }
                    if (a instanceof SensorDevice && b instanceof SensorDevice) {
                        return ((SensorDevice) a).getValue() == ((SensorDevice) b).getValue();
                    }
                    if (a instanceof ActuatorDevice && b instanceof ActuatorDevice) {
                        ActuatorDevice x = (ActuatorDevice) a;
                        ActuatorDevice y = (ActuatorDevice) b;
                        if (x.isOn() != y.isOn() || x.getPower() != y.getPower()) {
                            return false;
                        }
                        if (x instanceof LightDevice && y instanceof LightDevice) {
                            return ((LightDevice) x).getBrightness() == ((LightDevice) y).getBrightness();
                        }
                    }
                    return true;
                }
            };

    public DeviceAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_device, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Device item = getItem(position);
        Context ctx = holder.itemView.getContext();

        holder.ivIcon.setBackgroundResource(iconBg(item));
        holder.ivIcon.setImageResource(iconRes(item));
        holder.ivIcon.setImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(ctx, tintRes(item))));

        holder.tvName.setText(item.getName());
        holder.tvStatus.setText(item.isOnline() ? R.string.device_online : R.string.device_offline);
        holder.tvStatus.setTextColor(ContextCompat.getColor(ctx,
                item.isOnline() ? R.color.success : R.color.offline));

        String desc = item.getSummary();
        if (item instanceof SensorDevice) {
            SensorDevice sensor = (SensorDevice) item;
            desc = desc + " · " + MetricMeta.format(sensor.getMetric(), sensor.getValue())
                    + MetricMeta.unit(sensor.getMetric());
        }
        holder.tvDesc.setText(desc);

        if (item instanceof ActuatorDevice) {
            final ActuatorDevice actuator = (ActuatorDevice) item;
            holder.switchView.setVisibility(View.VISIBLE);
            holder.switchView.setEnabled(item.isOnline());
            holder.switchView.setOnCheckedChangeListener(null);
            holder.switchView.setChecked(actuator.isOn());
            holder.switchView.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (listener != null) {
                    listener.onToggle(item, isChecked);
                }
            });
        } else {
            holder.switchView.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClick(item);
            }
        });
    }

    private int iconRes(Device d) {
        if (d instanceof SensorDevice) {
            return MetricMeta.iconRes(((SensorDevice) d).getMetric());
        }
        if (d instanceof GatewayDevice) {
            return R.drawable.ic_gateway;
        }
        if (d instanceof LightDevice) {
            return R.drawable.ic_led;
        }
        if (Device.TYPE_VALVE.equals(d.getType())) {
            return R.drawable.ic_valve;
        }
        if (Device.TYPE_FAN.equals(d.getType())) {
            return R.drawable.ic_fan;
        }
        return R.drawable.ic_pump;
    }

    private int iconBg(Device d) {
        if (d instanceof SensorDevice) {
            return MetricMeta.iconBgRes(((SensorDevice) d).getMetric());
        }
        if (d instanceof GatewayDevice || Device.TYPE_FAN.equals(d.getType())) {
            return R.drawable.bg_icon_green;
        }
        if (d instanceof LightDevice) {
            return R.drawable.bg_icon_amber;
        }
        if (Device.TYPE_VALVE.equals(d.getType())) {
            return R.drawable.bg_icon_blue;
        }
        return R.drawable.bg_icon_teal;
    }

    private int tintRes(Device d) {
        if (d instanceof SensorDevice) {
            return MetricMeta.tintRes(((SensorDevice) d).getMetric());
        }
        if (d instanceof GatewayDevice || Device.TYPE_FAN.equals(d.getType())) {
            return R.color.brand;
        }
        if (d instanceof LightDevice) {
            return R.color.accentDark;
        }
        if (Device.TYPE_VALVE.equals(d.getType())) {
            return R.color.sky;
        }
        return R.color.teal;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvName;
        final TextView tvStatus;
        final TextView tvDesc;
        final SwitchMaterial switchView;

        Holder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_device_icon);
            tvName = itemView.findViewById(R.id.tv_device_name);
            tvStatus = itemView.findViewById(R.id.tv_device_status);
            tvDesc = itemView.findViewById(R.id.tv_device_desc);
            switchView = itemView.findViewById(R.id.sw_device_switch);
        }
    }
}

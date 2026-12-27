package com.example.smartfarm.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartfarm.R;
import com.example.smartfarm.model.Reading;

import java.util.Objects;

/**
 * 历史采集记录列表适配器。
 */
public class ReadingAdapter extends ListAdapter<Reading, ReadingAdapter.Holder> {

    private static final DiffUtil.ItemCallback<Reading> DIFF =
            new DiffUtil.ItemCallback<Reading>() {
                @Override
                public boolean areItemsTheSame(@NonNull Reading a, @NonNull Reading b) {
                    return a == b || (a.getId() != 0 && a.getId() == b.getId())
                            || Objects.equals(a.getTime(), b.getTime());
                }

                @Override
                public boolean areContentsTheSame(@NonNull Reading a, @NonNull Reading b) {
                    return Objects.equals(a.getTime(), b.getTime())
                            && a.getTemperature() == b.getTemperature()
                            && a.getHumidity() == b.getHumidity()
                            && a.getLight() == b.getLight()
                            && a.getCo2() == b.getCo2()
                            && a.getSoilTemperature() == b.getSoilTemperature()
                            && a.getSoilHumidity() == b.getSoilHumidity();
                }
            };

    public ReadingAdapter() {
        super(DIFF);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reading, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Reading r = getItem(position);
        holder.tvTime.setText(MetricMeta.shortTime(r.getTime()));
        holder.tvSoil.setText(String.format("土温 %s℃ · 土湿 %s%%",
                Reading.formatValue(Reading.SOIL_TEMPERATURE, r.getSoilTemperature()),
                Reading.formatValue(Reading.SOIL_HUMIDITY, r.getSoilHumidity())));
        holder.tvTemp.setText(String.format("温 %s℃", Reading.formatValue(Reading.TEMPERATURE, r.getTemperature())));
        holder.tvHum.setText(String.format("湿 %s%%", Reading.formatValue(Reading.HUMIDITY, r.getHumidity())));
        holder.tvLight.setText(String.format("光 %s lx", Reading.formatValue(Reading.LIGHT, r.getLight())));
        holder.tvCo2.setText(String.format("CO₂ %s ppm", Reading.formatValue(Reading.CO2, r.getCo2())));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView tvTime;
        final TextView tvSoil;
        final TextView tvTemp;
        final TextView tvHum;
        final TextView tvLight;
        final TextView tvCo2;

        Holder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tv_reading_time);
            tvSoil = itemView.findViewById(R.id.tv_reading_soil);
            tvTemp = itemView.findViewById(R.id.tv_reading_temp);
            tvHum = itemView.findViewById(R.id.tv_reading_hum);
            tvLight = itemView.findViewById(R.id.tv_reading_light);
            tvCo2 = itemView.findViewById(R.id.tv_reading_co2);
        }
    }
}

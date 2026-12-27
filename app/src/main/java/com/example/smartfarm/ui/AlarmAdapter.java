package com.example.smartfarm.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartfarm.R;
import com.example.smartfarm.model.AlarmRecord;

import java.util.Objects;

/**
 * 告警列表适配器：首页只展示最近 3 条（不响应点击），告警记录页可点击标记已处理。
 */
public class AlarmAdapter extends ListAdapter<AlarmRecord, AlarmAdapter.Holder> {

    public interface OnAlarmClick {
        void onAlarmClick(AlarmRecord record);
    }

    private final OnAlarmClick clickListener;

    private static final DiffUtil.ItemCallback<AlarmRecord> DIFF =
            new DiffUtil.ItemCallback<AlarmRecord>() {
                @Override
                public boolean areItemsTheSame(@NonNull AlarmRecord a, @NonNull AlarmRecord b) {
                    return a == b || (a.getId() != 0 && a.getId() == b.getId())
                            || (Objects.equals(a.getTime(), b.getTime())
                            && Objects.equals(a.getMetric(), b.getMetric()));
                }

                @Override
                public boolean areContentsTheSame(@NonNull AlarmRecord a, @NonNull AlarmRecord b) {
                    return a.isHandled() == b.isHandled()
                            && Objects.equals(a.getMessage(), b.getMessage())
                            && Objects.equals(a.getLevel(), b.getLevel());
                }
            };

    public AlarmAdapter(@Nullable OnAlarmClick clickListener) {
        super(DIFF);
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_alarm, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        AlarmRecord item = getItem(position);
        Context ctx = holder.itemView.getContext();

        String level = AlarmRecord.LEVEL_HIGH.equals(item.getLevel())
                ? ctx.getString(R.string.alarm_level_high)
                : ctx.getString(R.string.alarm_level_low);
        holder.tvTitle.setText(String.format("%s · %s", MetricMeta.label(ctx, item.getMetric()), level));
        holder.tvMessage.setText(item.getMessage());
        holder.tvTime.setText(MetricMeta.shortTime(item.getTime()));
        holder.tvLevel.setText(level);

        boolean handled = item.isHandled();
        holder.tvStatus.setText(handled ? R.string.alarm_handled : R.string.alarm_pending);
        holder.tvStatus.setTextColor(ContextCompat.getColor(ctx,
                handled ? R.color.textHint : R.color.warning));
        holder.ivIcon.setBackgroundResource(handled ? R.drawable.bg_icon_gray : R.drawable.bg_icon_amber);
        holder.ivIcon.setImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(ctx, handled ? R.color.textSecondary : R.color.warning)));

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null && !item.isHandled()) {
                clickListener.onAlarmClick(item);
            }
        });
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvTitle;
        final TextView tvMessage;
        final TextView tvTime;
        final TextView tvLevel;
        final TextView tvStatus;

        Holder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_alarm_icon);
            tvTitle = itemView.findViewById(R.id.tv_alarm_title);
            tvMessage = itemView.findViewById(R.id.tv_alarm_message);
            tvTime = itemView.findViewById(R.id.tv_alarm_time);
            tvLevel = itemView.findViewById(R.id.tv_alarm_level);
            tvStatus = itemView.findViewById(R.id.tv_alarm_status);
        }
    }
}

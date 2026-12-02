package com.blockmobileads.col.adapter.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.blockmobileads.col.R;
import com.blockmobileads.col.domain.model.CustomRule;

import java.util.function.Consumer;

final class RuleAdapter extends ListAdapter<CustomRule, RuleAdapter.Holder> {

    private static final DiffUtil.ItemCallback<CustomRule> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull CustomRule a, @NonNull CustomRule b) {
            return a.domain.equals(b.domain);
        }

        @Override
        public boolean areContentsTheSame(@NonNull CustomRule a, @NonNull CustomRule b) {
            return a.type == b.type && a.createdAt.equals(b.createdAt);
        }
    };

    private final Consumer<CustomRule> onRemove;

    RuleAdapter(Consumer<CustomRule> onRemove) {
        super(DIFF);
        this.onRemove = onRemove;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_rule, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        CustomRule rule = getItem(position);
        h.domain.setText(rule.domain);
        h.date.setText(h.itemView.getContext().getString(R.string.rules_added_on,
                Formats.date(h.itemView.getContext(), rule.createdAt)));
        h.remove.setOnClickListener(v -> onRemove.accept(rule));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView domain;
        final TextView date;
        final View remove;

        Holder(View v) {
            super(v);
            domain = v.findViewById(R.id.rule_domain);
            date = v.findViewById(R.id.rule_date);
            remove = v.findViewById(R.id.rule_remove);
        }
    }
}

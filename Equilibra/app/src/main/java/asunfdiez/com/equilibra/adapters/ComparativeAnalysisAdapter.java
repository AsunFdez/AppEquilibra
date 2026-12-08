package asunfdiez.com.equilibra.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;

import java.util.ArrayList;
import java.util.List;

import asunfdiez.com.equilibra.databinding.ItemComparativeAnalysisBinding;
import asunfdiez.com.equilibra.models.CategoryAnalysis;
import asunfdiez.com.equilibra.models.ComparativeAnalysisState;

public class ComparativeAnalysisAdapter extends RecyclerView.Adapter<ComparativeAnalysisAdapter.ViewHolder> {

    private List<ComparativeAnalysisState> items = new ArrayList<>();
    private OnPieChartValueSelectedListener listener;

    public interface OnPieChartValueSelectedListener {
        void onValueSelected(ComparativeAnalysisState state, CategoryAnalysis category);
    }

    public void setOnPieChartValueSelectedListener(OnPieChartValueSelectedListener listener) {
        this.listener = listener;
    }

    public void setItems(List<ComparativeAnalysisState> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ItemComparativeAnalysisBinding binding = ItemComparativeAnalysisBinding.inflate(inflater, parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemComparativeAnalysisBinding binding;

        ViewHolder(ItemComparativeAnalysisBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ComparativeAnalysisState state, OnPieChartValueSelectedListener listener) {
            binding.setState(state);
            binding.executePendingBindings();

            if (binding.componentPieChart != null && binding.componentPieChart.pieChart != null) {
                binding.componentPieChart.pieChart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
                    @Override
                    public void onValueSelected(Entry entry, Highlight highlight) {
                        if (entry.getData() instanceof CategoryAnalysis && listener != null) {
                            CategoryAnalysis category = (CategoryAnalysis) entry.getData();
                            listener.onValueSelected(state, category);
                        }
                    }

                    @Override
                    public void onNothingSelected() {}
                });
            }
        }
    }
}

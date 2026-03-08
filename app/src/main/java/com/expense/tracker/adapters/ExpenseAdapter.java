package com.expense.tracker.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.expense.tracker.R;
import com.expense.tracker.models.Expense;
import java.util.ArrayList;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder> {

    private Context context;
    private ArrayList<Expense> expenseList;
    private OnExpenseClickListener listener;

    public interface OnExpenseClickListener {
        void onExpenseClick(Expense expense);
        void onExpenseLongClick(Expense expense);
    }

    public ExpenseAdapter(Context context, ArrayList<Expense> expenseList,
                          OnExpenseClickListener listener) {
        this.context = context;
        this.expenseList = expenseList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = expenseList.get(position);

        holder.tvAmount.setText("₹" + String.format("%.2f", expense.getAmount()));
        holder.tvDescription.setText(expense.getDescription());
        holder.tvCategory.setText(expense.getCategory());

        // Show day of week + date + time
        holder.tvDateTime.setText(expense.getFormattedDate() + " • " + expense.getTime());

        // Category color
        int color = getCategoryColor(expense.getCategory());
        holder.tvCategory.setBackgroundColor(color);

        // Click listeners
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onExpenseClick(expense);
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onExpenseLongClick(expense);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return expenseList.size();
    }

    private int getCategoryColor(String category) {
        switch (category) {
            case "Food": return 0xFFFF9800;
            case "Travel": return 0xFF2196F3;
            case "Shopping": return 0xFFE91E63;
            case "Bills": return 0xFFF44336;
            case "Others": return 0xFF9E9E9E;
            default: return 0xFF757575;
        }
    }

    public void updateList(ArrayList<Expense> newList) {
        this.expenseList = newList;
        notifyDataSetChanged();
    }

    public static class ExpenseViewHolder extends RecyclerView.ViewHolder {
        TextView tvAmount, tvDescription, tvCategory, tvDateTime;

        public ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvDateTime = itemView.findViewById(R.id.tvDateTime);
        }
    }
}
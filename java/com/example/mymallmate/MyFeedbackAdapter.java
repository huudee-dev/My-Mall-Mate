package com.example.mymallmate;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MyFeedbackAdapter extends RecyclerView.Adapter<MyFeedbackAdapter.FeedbackViewHolder> {

    private final List<FeedbackItem> feedbackList;

    public MyFeedbackAdapter(List<FeedbackItem> feedbackList) {
        this.feedbackList = feedbackList;
    }

    @NonNull
    @Override
    public FeedbackViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_my_feedback, parent, false);
        return new FeedbackViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FeedbackViewHolder holder, int position) {
        FeedbackItem item = feedbackList.get(position);
        String store = item.getStoreName();
        holder.tvFeedbackLabel.setText(
                (store != null && !store.isEmpty()) ? store : Tr.t(holder.itemView.getContext(), "General Feedback")
        );
        holder.tvFeedbackId.setText("#" + item.getId());
        holder.itemRatingBar.setRating(item.getRating());
        holder.tvFeedbackMessage.setText(item.getMessage());
    }

    @Override
    public int getItemCount() {
        return feedbackList.size();
    }

    public static class FeedbackViewHolder extends RecyclerView.ViewHolder {
        TextView tvFeedbackLabel;
        TextView tvFeedbackId;
        RatingBar itemRatingBar;
        TextView tvFeedbackMessage;

        public FeedbackViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFeedbackLabel = itemView.findViewById(R.id.tvFeedbackLabel);
            tvFeedbackId = itemView.findViewById(R.id.tvFeedbackId);
            itemRatingBar = itemView.findViewById(R.id.itemRatingBar);
            tvFeedbackMessage = itemView.findViewById(R.id.tvFeedbackMessage);
        }
    }
}
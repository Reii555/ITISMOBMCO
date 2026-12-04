package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Locale;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder> {

    public interface OnReviewClickListener {
        void onReviewClick(Review review);
    }

    private final List<Review> reviews;
    private final OnReviewClickListener listener;

    public ReviewAdapter(List<Review> reviews) {
        this(reviews, null);
    }

    public ReviewAdapter(List<Review> reviews, OnReviewClickListener listener) {
        this.reviews = reviews;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ReviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_review, parent, false);

        return new ReviewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReviewViewHolder holder, int position) {
        Review review = reviews.get(position);

        if (holder.reviewDateTv != null) holder.reviewDateTv.setText(review.getDate());
        if (holder.reviewBookTV != null) holder.reviewBookTV.setText(review.getBookTitle());

        if (holder.reviewRatingTV != null) {
            float r = review.getRating();
            if (r > 0) {
                holder.reviewRatingTV.setText(String.format(Locale.US, "%.1f", r));
            } /*else {
                holder.reviewRatingTV.setText("5.0");
            }*/
        }

        if (holder.reviewContentTV != null) holder.reviewContentTV.setText(review.getContent());
        if (holder.reviewLikesTV != null) holder.reviewLikesTV.setText(String.format(Locale.US, "%,d Likes", review.getLikes()));

        if (holder.reviewBookIV != null) {
            if (review.getCoverUrl() != null && !review.getCoverUrl().isEmpty()) {
                Glide.with(holder.itemView.getContext())
                        .load(review.getCoverUrl())
                        .placeholder(R.drawable.the_maze_runner)
                        .into(holder.reviewBookIV);
            } else if (review.getBookImage() != 0) {
                holder.reviewBookIV.setImageResource(review.getBookImage());
            } else {
                holder.reviewBookIV.setImageResource(R.drawable.the_maze_runner);
            }
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onReviewClick(review);
            }
        });
    }

    @Override
    public int getItemCount() {
        return reviews != null ? reviews.size() : 0;
    }

    public static class ReviewViewHolder extends RecyclerView.ViewHolder {

        TextView reviewDateTv;
        TextView reviewBookTV;
        TextView reviewRatingTV;
        TextView reviewContentTV;
        TextView reviewLikesTV;

        ImageView reviewBookIV;

        public ReviewViewHolder(@NonNull View itemView) {
            super(itemView);

            reviewDateTv = itemView.findViewById(R.id.reviewDateTv);
            reviewBookTV = itemView.findViewById(R.id.reviewBookTV);
            reviewRatingTV = itemView.findViewById(R.id.reviewRatingTV);
            reviewContentTV = itemView.findViewById(R.id.reviewContentTV);
            reviewLikesTV = itemView.findViewById(R.id.reviewLikesTV);
            reviewBookIV = itemView.findViewById(R.id.reviewBookIV);
        }
    }
}

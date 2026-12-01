package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

public class LikedReview {
    public String likeId;    // Format: "{userId}_{reviewId}"
    public String userId;
    public String reviewId;

    // Required empty constructor for Firestore
    public LikedReview() {}

    public LikedReview(String likeId, String userId, String reviewId) {
        this.likeId = likeId;
        this.userId = userId;
        this.reviewId = reviewId;
    }
}
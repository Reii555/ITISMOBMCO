package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import com.google.firebase.Timestamp;

public class CommentReview {
    public String commentId;
    public String reviewId;
    public String userId;
    public String username;
    public String commentTxt;
    public int noLikes;
    public Timestamp dateCommented;

    // Required empty constructor for Firestore
    public CommentReview() {}

    public CommentReview(
            String commentId,
            String reviewId,
            String userId,
            String username,
            String commentTxt
    ) {
        this.reviewId = reviewId;
        this.userId = userId;
        this.username = username;
        this.commentTxt = commentTxt;
        this.noLikes = 0;
        this.dateCommented = Timestamp.now();
    }
}
package com.itismob.s02.salazar.allenaedelweiss.myapplication.models;

import java.io.Serializable;
import java.util.Date;

public class CommentReview implements Serializable {

    private int commentId, reviewId, userId, noLikes;
    private Date dateCommented;

    public CommentReview() {
    }

    // Constructor
    public CommentReview(int commentId, int reviewId,
                         int userId, int noLikes,
                         Date dateCommented) {

        this.commentId = commentId;
        this.reviewId = reviewId;
        this.userId = userId;
        this.noLikes = noLikes;
        this.dateCommented = dateCommented;
    }

    // Getters and Setters
    public int getCommentId() {
        return commentId;
    }

    public void setCommentId(int commentId) {
        this.commentId = commentId;
    }

    public int getReviewId() {
        return reviewId;
    }

    public void setReviewId(int reviewId) {
        this.reviewId = reviewId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getNoLikes() {
        return noLikes;
    }

    public void setNoLikes(int noLikes) {
        this.noLikes = noLikes;
    }

    public Date getDateCommented() {
        return dateCommented;
    }

    public void setDateCommented(Date dateCommented) {
        this.dateCommented = dateCommented;
    }
}
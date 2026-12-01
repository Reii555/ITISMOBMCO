
package com.itismob.s02.salazar.allenaedelweiss.myapplication.models;

import java.io.Serializable;
import java.util.Date;

public class Review implements Serializable {

    private int reviewId, userId, bookId, stars, noLikes;
    private String reviewTxt;
    private Date dateReviewed;

    public Review() {
    }

    // Constructor
    public Review(int reviewId, int userId, int bookId,
                  int stars, String reviewTxt,
                  int noLikes, Date dateReviewed) {

        this.reviewId = reviewId;
        this.userId = userId;
        this.bookId = bookId;
        this.stars = stars;
        this.reviewTxt = reviewTxt;
        this.noLikes = noLikes;
        this.dateReviewed = dateReviewed;
    }

    // Getters and Setters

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

    public int getBookId() {
        return bookId;
    }

    public void setBookId(int bookId) {
        this.bookId = bookId;
    }

    public int getStars() {
        return stars;
    }

    public void setStars(int stars) {
        this.stars = stars;
    }

    public String getReviewTxt() {
        return reviewTxt;
    }

    public void setReviewTxt(String reviewTxt) {
        this.reviewTxt = reviewTxt;
    }

    public int getNoLikes() {
        return noLikes;
    }

    public void setNoLikes(int noLikes) {
        this.noLikes = noLikes;
    }

    public Date getDateReviewed() {
        return dateReviewed;
    }

    public void setDateReviewed(Date dateReviewed) {
        this.dateReviewed = dateReviewed;
    }
}
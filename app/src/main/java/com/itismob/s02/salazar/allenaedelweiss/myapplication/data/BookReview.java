package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import com.google.firebase.Timestamp;

public class BookReview {
    public String reviewId;
    public String userId;
    public String bookId;
    public int stars;
    public String reviewTxt;
    public int noLikes;
    public Timestamp dateReviewed;

    // Denormalized preview fields so Dashboard renders with 0 extra reads
    public String username;
    public String bookTitle;
    public String bookAuthor;
    public String coverImage;

    // Required empty constructor for Firestore
    public BookReview() {}

    public BookReview(
            String userId,
            String username,
            String bookId,
            String bookTitle,
            String bookAuthor,
            String coverImage,
            int stars,
            String reviewTxt
    ) {
        this.userId = userId;
        this.username = username;
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.bookAuthor = bookAuthor;
        this.coverImage = coverImage;
        this.stars = stars;
        this.reviewTxt = reviewTxt;
        this.noLikes = 0;
        this.dateReviewed = Timestamp.now();
    }
}
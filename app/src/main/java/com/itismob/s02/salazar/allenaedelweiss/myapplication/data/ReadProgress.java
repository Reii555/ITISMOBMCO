package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import com.google.firebase.Timestamp;

public class ReadProgress {
    public static final String STATUS_CONTINUE_READING = "continue reading";
    public static final String STATUS_REVIEWED = "reviewed";

    public String readingId;   // Format: "{userId}_{bookId}"
    public String userId;
    public String bookId;
    public String status;
    public Timestamp updatedAt;

    // Denormalized book fields so shelves render with 0 extra reads
    public String bookTitle;
    public String bookAuthor;
    public String coverImage;

    // Required empty constructor for Firestore
    public ReadProgress() {}

    public ReadProgress(
            String readingId,
            String userId,
            String bookId,
            String status,
            String bookTitle,
            String bookAuthor,
            String coverImage
    ) {
        this.readingId = readingId;
        this.userId = userId;
        this.bookId = bookId;
        this.status = status;
        this.bookTitle = bookTitle;
        this.bookAuthor = bookAuthor;
        this.coverImage = coverImage;
        this.updatedAt = Timestamp.now();
    }
}
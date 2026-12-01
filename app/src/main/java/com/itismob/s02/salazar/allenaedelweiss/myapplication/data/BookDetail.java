package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import java.util.Collections;
import java.util.List;

public class BookDetail {
    public String bookId;        // Open Library Work ID, e.g. "OL893415W"
    public String title;
    public String author;
    public List<String> genre;
    public String description;
    public String publishDate;   // Open Library returns year/date strings like "1965"
    public String coverImage;    // Full cover URL from Open Library
    public float rating;         // Shared average rating across all users
    public int reviewCount;      // Helper counter to compute new average ratings

    // Required empty constructor for Firestore
    public BookDetail() {}

    public BookDetail(
            String bookId,
            String title,
            String author,
            List<String> genre,
            String description,
            String publishDate,
            String coverImage
    ) {
        this.bookId = bookId;
        this.title = title;
        this.author = author;
        this.genre = genre != null ? genre : Collections.emptyList();
        this.description = description;
        this.publishDate = publishDate;
        this.coverImage = coverImage;
        this.rating = 0f;
        this.reviewCount = 0;
    }
}
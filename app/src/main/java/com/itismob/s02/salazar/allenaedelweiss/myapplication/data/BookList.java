package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import com.google.firebase.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class BookList {
    public String listId;
    public String userId;
    public String title;
    public String description;
    public List<String> genre;
    public int noLikes;
    public List<BookSummary> books;
    public Timestamp createdAt;

    // Required empty constructor for Firestore
    public BookList() {
        this.genre = new ArrayList<>();
        this.books = new ArrayList<>();
    }

    public BookList(
            String userId,
            String title,
            String description,
            List<String> genre,
            List<BookSummary> books
    ) {
        this.userId = userId;
        this.title = title;
        this.description = description;
        this.genre = genre != null ? new ArrayList<>(genre) : new ArrayList<>();
        this.books = books != null ? new ArrayList<>(books) : new ArrayList<>();
        this.noLikes = 0;
        this.createdAt = Timestamp.now();
    }

    public static class BookSummary {
        public String bookId;
        public String title;
        public String author;
        public String coverImage;

        // Required empty constructor for Firestore
        public BookSummary() {}

        public BookSummary(String bookId, String title, String author, String coverImage) {
            this.bookId = bookId;
            this.title = title;
            this.author = author;
            this.coverImage = coverImage;
        }
    }
}

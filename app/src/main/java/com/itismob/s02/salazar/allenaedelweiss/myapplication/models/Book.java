package com.itismob.s02.salazar.allenaedelweiss.myapplication.models;

import java.io.Serializable;

public class Book implements Serializable {
    private String bookId, title, author, description, genre, coverUrl;
    private int imageResId, releaseYear, popularity;
    private float rating;

    public Book() {
    }

    public Book(String title, String author, String description, float rating, int imageResId) {
        this(title, author, description, "General", 2020, 1000, rating, imageResId);
    }

    public Book(String title, String author, String description, String genre,
                int releaseYear, int popularity, float rating, int imageResId) {
        this(null, title, author, description, genre, releaseYear, popularity, rating, imageResId, null);
    }

    public Book(String bookId, String title, String author, String description, String genre,
                int releaseYear, int popularity, float rating, int imageResId, String coverUrl) {
        this.bookId = bookId;
        this.title = title;
        this.author = author;
        this.description = description;
        this.genre = genre;
        this.releaseYear = releaseYear;
        this.popularity = popularity;
        this.rating = rating;
        this.imageResId = imageResId;
        this.coverUrl = coverUrl;
    }

    // Getters and Setters

    public String getBookId() { return bookId; }
    public void setBookId(String bookId) { this.bookId = bookId; }


    public String getTitle() {
        return title;
    }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() {
        return author;
    }
    public void setAuthor(String author) { this.author = author; }

    public String getDescription() {
        return description;
    }
    public void setDescription(String description) { this.description = description; }

    public String getGenre() {
        return genre;
    }
    public void setGenre(String genre) { this.genre = genre; }

    public int getReleaseYear(){
        return releaseYear;
    }
    public void setReleaseYear(int releaseYear) { this.releaseYear = releaseYear; }

    public int getPopularity(){
        return popularity;
    }
    public void setPopularity(int popularity) { this.popularity = popularity; }

    public float getRating() {
        return rating;
    }
    public void setRating(float rating) { this.rating = rating; }

    public int getImageResId() {
        return imageResId;
    }

    public String getCoverUrl() {
        return coverUrl;
    }
    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }
}

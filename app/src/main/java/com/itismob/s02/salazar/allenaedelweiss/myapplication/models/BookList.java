package com.itismob.s02.salazar.allenaedelweiss.myapplication.models;

import java.io.Serializable;
import java.util.ArrayList;

public class BookList implements Serializable {

    private int listId, userId, noLikes;
    private String title, description;
    private ArrayList<String> genre;
    private ArrayList<Book> books;

    public BookList() {
    }

    // Constructor
    public BookList(int listId, int userId, String title,
                    String description, ArrayList<String> genre,
                    int noLikes, ArrayList<Book> books) {

        this.listId = listId;
        this.userId = userId;
        this.title = title;
        this.description = description;
        this.genre = genre;
        this.noLikes = noLikes;
        this.books = books;
    }

    // Getters and Setters
    public int getListId() {
        return listId;
    }

    public void setListId(int listId) {
        this.listId = listId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ArrayList<String> getGenre() {
        return genre;
    }

    public void setGenre(ArrayList<String> genre) {
        this.genre = genre;
    }

    public int getNoLikes() {
        return noLikes;
    }

    public void setNoLikes(int noLikes) {
        this.noLikes = noLikes;
    }

    public ArrayList<Book> getBooks() {
        return books;
    }

    public void setBooks(ArrayList<Book> books) {
        this.books = books;
    }
}
package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class UserList implements Serializable {
    private String listId;
    private String userId;
    private String title;
    private String username;
    private int avatarResId;
    private String description;
    private String credit;
    private List<Book> books;
    private int likes;
    private List<String> tags;

    public UserList(String title, String username, int avatarResId, String description, String credit, List<Book> books) {
        this(null, null, title, username, avatarResId, description, credit, books, 0, new ArrayList<>());
    }

    public UserList(String title, String username, int avatarResId, String description, String credit, List<Book> books, int likes, List<String> tags) {
        this(null, null, title, username, avatarResId, description, credit, books, likes, tags);
    }

    public UserList(String listId, String userId, String title, String username, int avatarResId, String description, String credit, List<Book> books, int likes, List<String> tags) {
        this.listId = listId;
        this.userId = userId;
        this.title = title;
        this.username = username;
        this.avatarResId = avatarResId;
        this.description = description;
        this.credit = credit;
        this.books = books;
        this.likes = likes;
        this.tags = tags != null ? tags : new ArrayList<>();
    }

    public String getListId() {
        return listId;
    }

    public String getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public String getUsername() {
        return username;
    }

    public int getAvatarResId() {
        return avatarResId;
    }

    public String getDescription() {
        return description;
    }

    public String getCredit() {
        return credit;
    }

    public List<Book> getBooks() {
        return books;
    }

    public int getLikes() {
        return likes;
    }

    public List<String> getTags() {
        return tags;
    }
}

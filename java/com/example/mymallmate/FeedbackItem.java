package com.example.mymallmate;

public class FeedbackItem {
    private int id;
    private int userId;
    private String message;
    private int rating;
    private String storeName; // null / empty = general feedback

    public FeedbackItem(int id, int userId, String message, int rating) {
        this(id, userId, message, rating, null);
    }

    public FeedbackItem(int id, int userId, String message, int rating, String storeName) {
        this.id = id;
        this.userId = userId;
        this.message = message;
        this.rating = rating;
        this.storeName = storeName;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getMessage() {
        return message;
    }

    public int getRating() {
        return rating;
    }

    public String getStoreName() {
        return storeName;
    }
}
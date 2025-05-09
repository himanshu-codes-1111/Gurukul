package com.example.gurukul;

public class StudentModel {
    private String name;
    private String email;
    private String userId;

    // Constructor with all fields
    public StudentModel(String name, String email, String userId) {
        this.name = name;
        this.email = email;
        this.userId = userId;
    }

    // Constructor without userId (for testing/demo purposes)
    public StudentModel(String name, String email) {
        this.name = name;
        this.email = email;
        this.userId = ""; // Empty string as default
    }

    // Getters
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getUserId() { return userId; }
}
package com.example.civicconnect.models;

public class User {
    private String userId;
    private String name;
    private String email;
    private String role; // User, Municipal Officer, Commissioner
    private String area;

    public User() {
        // Required for Firestore
    }

    public User(String userId, String name, String email, String role, String area) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.role = role;
        this.area = area;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }
}

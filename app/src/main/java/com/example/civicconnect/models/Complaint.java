package com.example.civicconnect.models;

public class Complaint {
    private String complaintId;
    private String userId;
    private String userName;
    private String imageUrl;
    private String completedImageUrl;
    private String description;
    private double latitude;
    private double longitude;
    private String address;
    private String status; // Not Started, Work in Progress, Completed
    private long timestamp;
    private String assignedOfficerId;
    private String area;

    public Complaint() {
        // Required for Firestore
    }

    public Complaint(String complaintId, String userId, String userName, String imageUrl, String description, double latitude, double longitude, String address, String status, long timestamp, String area) {
        this.complaintId = complaintId;
        this.userId = userId;
        this.userName = userName;
        this.imageUrl = imageUrl;
        this.description = description;
        this.latitude = latitude;
        this.longitude = longitude;
        this.address = address;
        this.status = status;
        this.timestamp = timestamp;
        this.area = area;
    }

    // Getters and Setters
    public String getComplaintId() { return complaintId; }
    public void setComplaintId(String complaintId) { this.complaintId = complaintId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getCompletedImageUrl() { return completedImageUrl; }
    public void setCompletedImageUrl(String completedImageUrl) { this.completedImageUrl = completedImageUrl; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getAssignedOfficerId() { return assignedOfficerId; }
    public void setAssignedOfficerId(String assignedOfficerId) { this.assignedOfficerId = assignedOfficerId; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }
}

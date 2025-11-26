package org.acme.model;

public class TokenValidationResponse {
    private boolean valid;
    private String message;
    private String userEmail;

    // Default constructor required for JSON serialization
    public TokenValidationResponse() {}

    public TokenValidationResponse(boolean valid, String message, String userEmail) {
        this.valid = valid;
        this.message = message;
        this.userEmail = userEmail;
    }

    // Getters and setters
    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }
}
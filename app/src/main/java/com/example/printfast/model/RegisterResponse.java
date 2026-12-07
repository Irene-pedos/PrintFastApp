package com.example.printfast.model;

import com.google.gson.annotations.SerializedName;

public class RegisterResponse extends ApiResponse {
    @SerializedName("user")
    private User user;

    public User getUser() {
        return user;
    }
}

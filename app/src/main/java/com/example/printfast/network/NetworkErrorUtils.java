package com.example.printfast.network;

import com.example.printfast.model.ApiResponse;
import com.google.gson.Gson;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import okhttp3.ResponseBody;
import retrofit2.Response;

public final class NetworkErrorUtils {
    private static final Gson GSON = new Gson();

    private NetworkErrorUtils() {
    }

    public static String parseHttpError(Response<?> response) {
        if (response == null) {
            return "Unexpected empty server response.";
        }
        try {
            ResponseBody errorBody = response.errorBody();
            if (errorBody != null) {
                String raw = errorBody.string();
                ApiResponse parsed = GSON.fromJson(raw, ApiResponse.class);
                if (parsed != null && parsed.getMessage() != null && !parsed.getMessage().trim().isEmpty()) {
                    return parsed.getMessage();
                }
            }
        } catch (Exception ignored) {
        }
        return "Request failed (HTTP " + response.code() + ").";
    }

    public static String parseFailure(Throwable t) {
        if (t instanceof UnknownHostException) {
            return "Cannot reach server. Check your internet connection and hosted API domain.";
        }
        if (t instanceof SocketTimeoutException) {
            return "Server connection timed out. Please try again.";
        }
        if (t instanceof ConnectException) {
            return "Could not connect to the PrintFast server.";
        }
        if (t instanceof IOException) {
            return "Network error while contacting server: " + t.getMessage();
        }
        return "Unexpected error: " + (t != null ? t.getMessage() : "unknown");
    }
}

package com.example.printfast.session;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.printfast.model.User;

public class SessionManager {
    public static final String ROLE_STAFF_REQUESTER = "staff_requester";
    public static final String ROLE_PRINT_OPERATOR = "print_operator";

    private static final String PREF_NAME = "printfast_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_ROLE = "role";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(String token, User user) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putInt(KEY_USER_ID, user.getUserId())
                .putString(KEY_FULL_NAME, user.getFullName())
                .putString(KEY_USERNAME, user.getUsername())
                .putString(KEY_ROLE, user.getRole())
                .apply();
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public int getUserId() {
        return prefs.getInt(KEY_USER_ID, -1);
    }

    public String getFullName() {
        return prefs.getString(KEY_FULL_NAME, "");
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, "");
    }

    public String getRole() {
        return prefs.getString(KEY_ROLE, "");
    }

    public boolean isPrintOperator() {
        return ROLE_PRINT_OPERATOR.equals(getRole());
    }

    public boolean isStaffRequester() {
        return ROLE_STAFF_REQUESTER.equals(getRole());
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }
}

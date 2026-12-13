package com.xuanchung007.agentbridge;

import android.content.Context;
import android.content.SharedPreferences;
import java.security.SecureRandom;

public class TokenManager {
    private static final String PREFS_NAME = "agent_bridge_prefs";
    private static final String KEY_TOKEN = "bearer_token";
    private static final int TOKEN_LENGTH = 32;

    public static String getToken(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String token = prefs.getString(KEY_TOKEN, null);
        if (token == null) {
            token = generateToken();
            prefs.edit().putString(KEY_TOKEN, token).apply();
        }
        return token;
    }

    private static String generateToken() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[TOKEN_LENGTH];
        random.nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}

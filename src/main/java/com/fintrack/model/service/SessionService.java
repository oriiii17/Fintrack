package com.fintrack.model.service;

import com.fintrack.model.entity.User;

public final class SessionService {
    private static User currentUser;

    private SessionService() {
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static User getCurrentUser() {
        if (currentUser == null) {
            throw new IllegalStateException("Belum ada user login.");
        }
        return currentUser;
    }

    public static int getCurrentUserId() {
        return getCurrentUser().getId();
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static void clear() {
        currentUser = null;
    }
}

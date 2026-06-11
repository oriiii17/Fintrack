package com.fintrack.model.service;

import java.util.LinkedList;

public final class NavigationHistoryService {
    private static final LinkedList<String> history = new LinkedList<>();

    private NavigationHistoryService() {
    }

    public static void push(String page) {
        if (page != null && (history.isEmpty() || !history.peekLast().equals(page))) {
            history.addLast(page);
        }
    }

    public static String back() {
        if (history.size() <= 1) return history.peekLast();
        history.removeLast();
        return history.peekLast();
    }

    public static void clear() {
        history.clear();
    }
}

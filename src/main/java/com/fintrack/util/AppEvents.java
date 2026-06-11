package com.fintrack.util;

import javafx.application.Platform;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class AppEvents {
    private static final Logger LOG = Logger.getLogger(AppEvents.class.getName());

    public enum Type {
        TRANSACTION_CHANGED,
        BUDGET_CHANGED,
        CATEGORY_CHANGED,
        GOAL_CHANGED,
        INSIGHT_CHANGED,
        THEME_CHANGED,
        PROFILE_CHANGED
    }

    public record Event(Type type, int userId) {
    }

    private static final List<Consumer<Event>> LISTENERS = new CopyOnWriteArrayList<>();

    private AppEvents() {
    }

    public static Runnable subscribe(Consumer<Event> listener) {
        LISTENERS.add(listener);
        return () -> LISTENERS.remove(listener);
    }

    public static void publish(Event event) {
        for (Consumer<Event> listener : LISTENERS) {
            Runnable delivery = () -> {
                try {
                    listener.accept(event);
                } catch (RuntimeException e) {
                    LOG.log(Level.WARNING, "FINTRACK_EVENT listener gagal untuk event " + event.type(), e);
                }
            };
            if (Platform.isFxApplicationThread()) {
                delivery.run();
            } else {
                Platform.runLater(delivery);
            }
        }
    }
}

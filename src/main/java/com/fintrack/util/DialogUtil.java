package com.fintrack.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

public final class DialogUtil {
    private DialogUtil() {
    }

    public static void info(String title, String message) {
        alert(Alert.AlertType.INFORMATION, title, message).showAndWait();
    }

    public static void error(String title, String message) {
        alert(Alert.AlertType.ERROR, title, message).showAndWait();
    }

    public static boolean confirm(String title, String message) {
        return alert(Alert.AlertType.CONFIRMATION, title, message).showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    private static Alert alert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        return alert;
    }
}

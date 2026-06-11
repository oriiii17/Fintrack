package com.fintrack.controller;

import com.fintrack.app.SceneManager;
import com.fintrack.model.service.AuthService;
import com.fintrack.model.entity.User;
import com.fintrack.util.ThemeManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField pinField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    private final AuthService authService = new AuthService();

    @FXML
    private void initialize() {
        errorLabel.setText("");
        loginButton.disableProperty().bind(usernameField.textProperty().isEmpty().or(pinField.textProperty().length().lessThan(4)));
    }

    @FXML
    private void handleLogin() {
        try {
            User user = authService.login(usernameField.getText(), pinField.getText());
            ThemeManager.loadTheme(user.getTema());
            errorLabel.setText("");
            SceneManager.showMainApp();
        } catch (RuntimeException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void goRegister() {
        SceneManager.showRegister();
    }
}

package com.fintrack.controller;

import com.fintrack.app.SceneManager;
import com.fintrack.model.service.AuthService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class RegisterController {
    @FXML private TextField fullNameField;
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private PasswordField pinField;
    @FXML private PasswordField confirmPinField;
    @FXML private Label errorLabel;
    @FXML private Button registerButton;

    private final AuthService authService = new AuthService();

    @FXML
    private void initialize() {
        errorLabel.setText("");
        registerButton.disableProperty().bind(fullNameField.textProperty().isEmpty()
                .or(usernameField.textProperty().isEmpty())
                .or(pinField.textProperty().length().lessThan(4))
                .or(confirmPinField.textProperty().length().lessThan(4)));
    }

    @FXML
    private void handleRegister() {
        try {
            authService.register(fullNameField.getText(), usernameField.getText(), emailField.getText(), pinField.getText(), confirmPinField.getText());
            errorLabel.setText("Akun berhasil dibuat. Silakan login.");
            SceneManager.showLogin();
        } catch (RuntimeException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void goLogin() {
        SceneManager.showLogin();
    }
}

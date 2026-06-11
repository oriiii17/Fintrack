package com.fintrack.controller;

import com.fintrack.model.entity.User;
import com.fintrack.model.service.AuthService;
import com.fintrack.model.service.SessionService;
import com.fintrack.util.DialogUtil;
import com.fintrack.util.ProfileImageUtil;
import com.fintrack.util.ThemeManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;

public class SettingsController implements Refreshable {
    @FXML private VBox root;
    @FXML private TextField fullNameField;
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private PasswordField oldPinField;
    @FXML private PasswordField newPinField;
    @FXML private PasswordField confirmNewPinField;
    @FXML private ComboBox<String> themeComboBox;
    @FXML private Label feedbackLabel;
    @FXML private ImageView profileImageView;
    @FXML private Label profileImageInitialsLabel;

    private final AuthService authService = new AuthService();

    @FXML
    private void initialize() {
        themeComboBox.setItems(FXCollections.observableArrayList("light", "aurora", "dark"));
        refresh();
    }

    @Override
    public void refresh() {
        User user = SessionService.getCurrentUser();
        if (user == null) return;
        fullNameField.setText(user.getNama());
        usernameField.setText(user.getUsername());
        emailField.setText(user.getEmail());
        oldPinField.clear();
        newPinField.clear();
        confirmNewPinField.clear();
        oldPinField.setPromptText("PIN lama");
        newPinField.setPromptText("PIN baru 4 digit");
        confirmNewPinField.setPromptText("Konfirmasi PIN baru");
        themeComboBox.setValue(ThemeManager.normalize(user.getTema()));
        refreshProfilePreview(user);
        feedbackLabel.setText("");
    }

    @FXML
    private void saveProfile() {
        try {
            User user = SessionService.getCurrentUser();
            authService.updateProfile(
                    user,
                    fullNameField.getText(),
                    usernameField.getText(),
                    emailField.getText(),
                    oldPinField.getText(),
                    newPinField.getText(),
                    confirmNewPinField.getText()
            );
            oldPinField.clear();
            newPinField.clear();
            confirmNewPinField.clear();
            refreshProfilePreview(SessionService.getCurrentUser());
            feedbackLabel.setText("Profil berhasil disimpan.");
        } catch (RuntimeException e) {
            DialogUtil.error("Profil gagal disimpan", e.getMessage());
        }
    }

    @FXML
    private void chooseProfilePhoto() {
        try {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Pilih Foto Profil");
            chooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Gambar", "*.png", "*.jpg", "*.jpeg", "*.gif"),
                    new FileChooser.ExtensionFilter("PNG", "*.png"),
                    new FileChooser.ExtensionFilter("JPG/JPEG", "*.jpg", "*.jpeg")
            );
            File selected = chooser.showOpenDialog(root.getScene() == null ? null : root.getScene().getWindow());
            if (selected == null) {
                return;
            }
            User user = SessionService.getCurrentUser();
            String storedPath = ProfileImageUtil.copyToProfileStorage(selected.toPath(), user.getId());
            authService.updateProfilePhoto(user, storedPath);
            refreshProfilePreview(SessionService.getCurrentUser());
            feedbackLabel.setText("Foto profil berhasil diperbarui.");
        } catch (RuntimeException e) {
            DialogUtil.error("Foto profil gagal disimpan", e.getMessage());
        }
    }

    @FXML
    private void removeProfilePhoto() {
        try {
            User user = SessionService.getCurrentUser();
            authService.updateProfilePhoto(user, null);
            refreshProfilePreview(SessionService.getCurrentUser());
            feedbackLabel.setText("Foto profil dihapus. Aplikasi kembali menampilkan inisial.");
        } catch (RuntimeException e) {
            DialogUtil.error("Foto profil gagal dihapus", e.getMessage());
        }
    }

    @FXML
    private void saveTheme() {
        try {
            String normalizedTheme = ThemeManager.normalize(themeComboBox.getValue());
            authService.updateTheme(SessionService.getCurrentUser(), normalizedTheme);
            if (root.getScene() != null) {
                ThemeManager.applyTheme(root.getScene());
            } else {
                ThemeManager.applyTheme(root);
            }
            themeComboBox.setValue(normalizedTheme);
            feedbackLabel.setText("Tema berhasil disimpan dan diterapkan.");
        } catch (RuntimeException e) {
            DialogUtil.error("Tema gagal disimpan", e.getMessage());
        }
    }

    private void refreshProfilePreview(User user) {
        profileImageInitialsLabel.setText(user.getInitials());
        boolean hasImage = ProfileImageUtil.applyCircularImage(profileImageView, user.getFotoProfil(), 96);
        profileImageView.setVisible(hasImage);
        profileImageView.setManaged(hasImage);
        profileImageInitialsLabel.setVisible(!hasImage);
        profileImageInitialsLabel.setManaged(!hasImage);
    }
}

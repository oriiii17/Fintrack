package com.fintrack.util;

import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Circle;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public final class ProfileImageUtil {
    private static final Path PROFILE_DIR = Path.of(System.getProperty("user.home"), ".fintrack-premium-v3", "profile-images");

    private ProfileImageUtil() {
    }

    public static String copyToProfileStorage(Path source, int userId) {
        if (source == null) {
            return null;
        }
        try {
            Files.createDirectories(PROFILE_DIR);
            String fileName = source.getFileName() == null ? "profile.png" : source.getFileName().toString();
            String ext = extension(fileName);
            Path target = PROFILE_DIR.resolve("user-" + userId + ext);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return target.toAbsolutePath().toString();
        } catch (IOException e) {
            throw new IllegalStateException("Gagal menyimpan foto profil: " + e.getMessage(), e);
        }
    }

    public static boolean exists(String path) {
        return path != null && !path.isBlank() && Files.exists(Path.of(path));
    }

    public static String imageUri(String path) {
        if (!exists(path)) {
            return null;
        }
        return Path.of(path).toUri().toString();
    }

    public static boolean applyCircularImage(ImageView imageView, String path, double size) {
        String uri = imageUri(path);
        if (uri == null || imageView == null) {
            clearImage(imageView);
            return false;
        }

        Image image = new Image(uri, false);
        imageView.setImage(image);
        imageView.setFitWidth(size);
        imageView.setFitHeight(size);
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);
        imageView.setClip(new Circle(size / 2.0, size / 2.0, size / 2.0));

        double width = image.getWidth();
        double height = image.getHeight();
        if (width > 0 && height > 0) {
            double side = Math.min(width, height);
            double x = (width - side) / 2.0;
            double y = (height - side) / 2.0;
            imageView.setViewport(new Rectangle2D(x, y, side, side));
        } else {
            imageView.setViewport(null);
        }
        return true;
    }

    public static void clearImage(ImageView imageView) {
        if (imageView == null) {
            return;
        }
        imageView.setImage(null);
        imageView.setViewport(null);
    }

    private static String extension(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        int idx = lower.lastIndexOf('.');
        if (idx >= 0 && idx < lower.length() - 1) {
            String ext = lower.substring(idx);
            if (ext.equals(".png") || ext.equals(".jpg") || ext.equals(".jpeg") || ext.equals(".gif")) {
                return ext;
            }
        }
        return ".png";
    }
}

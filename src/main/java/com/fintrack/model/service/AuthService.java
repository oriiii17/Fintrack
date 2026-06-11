package com.fintrack.model.service;

import com.fintrack.model.dao.KategoriDAO;
import com.fintrack.model.dao.UserDAO;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.entity.User;
import com.fintrack.util.AppEvents;
import com.fintrack.util.IconUtil;
import com.fintrack.util.ThemeManager;
import com.fintrack.util.ValidationUtil;

import java.util.Locale;

public class AuthService {
    private final UserDAO userDAO = new UserDAO();
    private final KategoriDAO kategoriDAO = new KategoriDAO();

    public User login(String username, String pin) {
        ValidationUtil.require(!ValidationUtil.isBlank(username), "Username wajib diisi.");
        ValidationUtil.require(ValidationUtil.isPin(pin), "PIN harus 4 digit angka.");
        User user = userDAO.findByUsername(username.trim());
        ValidationUtil.require(user != null && user.login(username.trim(), pin), "Username atau PIN salah.");
        user.setTema(ThemeManager.normalize(user.getTema()));
        SessionService.setCurrentUser(user);
        return user;
    }

    public User register(String nama, String username, String email, String pin, String confirmPin) {
        ValidationUtil.require(!ValidationUtil.isBlank(nama), "Nama lengkap wajib diisi.");
        ValidationUtil.require(!ValidationUtil.isBlank(username), "Username wajib diisi.");
        ValidationUtil.require(ValidationUtil.isPin(pin), "PIN harus 4 digit angka.");
        ValidationUtil.require(pin.equals(confirmPin), "Konfirmasi PIN tidak sama.");
        ValidationUtil.require(!userDAO.usernameExists(username.trim()), "Username sudah digunakan.");

        User user = new User();
        user.setNama(nama.trim());
        user.setUsername(username.trim());
        user.setPin(pin);
        user.setEmail(ValidationUtil.isBlank(email) ? null : email.trim());
        user.setInitials(makeInitials(nama));
        user.setTema("light");
        user.setTourSeen(false);
        userDAO.tambah(user);
        seedDefaultCategories(user.getId());
        return user;
    }

    public void updateProfile(User user, String nama, String username, String email, String oldPin, String newPin, String confirmNewPin) {
        ValidationUtil.require(user != null, "Session user tidak ditemukan.");
        ValidationUtil.require(!ValidationUtil.isBlank(nama), "Nama lengkap wajib diisi.");
        ValidationUtil.require(!ValidationUtil.isBlank(username), "Username wajib diisi.");

        User existing = userDAO.findByUsername(username.trim());
        ValidationUtil.require(existing == null || existing.getId() == user.getId(), "Username sudah digunakan user lain.");

        boolean changePin = !ValidationUtil.isBlank(oldPin)
                || !ValidationUtil.isBlank(newPin)
                || !ValidationUtil.isBlank(confirmNewPin);

        if (changePin) {
            ValidationUtil.require(!ValidationUtil.isBlank(oldPin), "PIN lama wajib diisi untuk mengganti PIN.");
            ValidationUtil.require(user.getPin() != null && user.getPin().equals(oldPin), "PIN lama tidak sesuai.");

            ValidationUtil.require(!ValidationUtil.isBlank(newPin), "PIN baru wajib diisi.");
            ValidationUtil.require(ValidationUtil.isPin(newPin), "PIN baru harus 4 digit angka.");

            ValidationUtil.require(!ValidationUtil.isBlank(confirmNewPin), "Konfirmasi PIN baru wajib diisi.");
            ValidationUtil.require(ValidationUtil.isPin(confirmNewPin), "Konfirmasi PIN baru harus 4 digit angka.");
            ValidationUtil.require(newPin.equals(confirmNewPin), "Konfirmasi PIN baru tidak sama.");

            ValidationUtil.require(!newPin.equals(oldPin), "PIN baru tidak boleh sama dengan PIN lama.");
            user.setPin(newPin);
        }

        user.setNama(nama.trim());
        user.setUsername(username.trim());
        user.setEmail(ValidationUtil.isBlank(email) ? null : email.trim());
        user.setInitials(makeInitials(nama));
        userDAO.edit(user);
        SessionService.setCurrentUser(user);
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.PROFILE_CHANGED, user.getId()));
    }

    // Backward-compatible overload untuk kode lama.
    public void updateProfile(User user, String nama, String username, String email, String newPin, String confirmPin) {
        updateProfile(user, nama, username, email, null, newPin, confirmPin);
    }

    public void updateProfile(User user, String nama, String username, String email, String pin) {
        updateProfile(user, nama, username, email, null, pin, pin);
    }

    public void updateProfilePhoto(User user, String fotoProfilPath) {
        ValidationUtil.require(user != null, "Session user tidak ditemukan.");
        user.setFotoProfil(ValidationUtil.isBlank(fotoProfilPath) ? null : fotoProfilPath);
        userDAO.updateProfilePhoto(user.getId(), user.getFotoProfil());
        SessionService.setCurrentUser(user);
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.PROFILE_CHANGED, user.getId()));
    }

    public void markTourSeen(User user) {
        ValidationUtil.require(user != null, "Session user tidak ditemukan.");
        if (user.isTourSeen()) {
            return;
        }
        user.setTourSeen(true);
        userDAO.updateTourSeen(user.getId(), true);
        SessionService.setCurrentUser(user);
    }

    public void updateTheme(User user, String theme) {
        String normalized = ThemeManager.normalize(theme);
        user.setTema(normalized);
        userDAO.updateTheme(user.getId(), normalized);
        SessionService.setCurrentUser(user);
        ThemeManager.loadTheme(normalized);
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.THEME_CHANGED, user.getId()));
    }

    private void seedDefaultCategories(int userId) {
        addDefault(userId, "Gaji", JenisTransaksi.PEMASUKAN, "salary", "#2BB673");
        addDefault(userId, "Hadiah", JenisTransaksi.PEMASUKAN, "gift", "#7C6CFF");
        addDefault(userId, "Tabungan", JenisTransaksi.PEMASUKAN, "savings", "#4F7CFF");
        addDefault(userId, "Makan", JenisTransaksi.PENGELUARAN, "food", "#EF6AA5");
        addDefault(userId, "Transportasi", JenisTransaksi.PENGELUARAN, "transport", "#4C7CF0");
        addDefault(userId, "Belanja", JenisTransaksi.PENGELUARAN, "shopping", "#F4A62A");
        addDefault(userId, "Tagihan", JenisTransaksi.PENGELUARAN, "utilities", "#E85D75");
    }

    private void addDefault(int userId, String name, JenisTransaksi type, String icon, String color) {
        kategoriDAO.tambah(new Kategori(0, userId, name, type, IconUtil.defaultIcon(icon), IconUtil.defaultColor(color), null));
    }

    public static String makeInitials(String name) {
        if (name == null || name.isBlank()) return "FT";
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String second = parts.length > 1 ? parts[1].substring(0, 1) : "";
        return (first + second).toUpperCase(Locale.ROOT);
    }
}

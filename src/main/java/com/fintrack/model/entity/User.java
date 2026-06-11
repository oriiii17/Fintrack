package com.fintrack.model.entity;

import java.time.LocalDateTime;

public class User extends BaseEntity {
    private String username;
    private String pin;
    private String nama;
    private String email;
    private String initials;
    private String fotoProfil;
    private String tema;
    private boolean tourSeen;

    public User() {
        this.tema = "light";
        this.tourSeen = false;
    }

    public User(int id, String username, String pin, String nama, String email, String initials, String fotoProfil, String tema, boolean tourSeen, LocalDateTime createdAt) {
        super(id, createdAt);
        this.username = username;
        this.pin = pin;
        this.nama = nama;
        this.email = email;
        this.initials = initials;
        this.fotoProfil = fotoProfil;
        this.tema = tema == null || tema.isBlank() ? "light" : tema;
        this.tourSeen = tourSeen;
    }

    public boolean login(String username, String pin) {
        return this.username != null && this.username.equalsIgnoreCase(username) && this.pin != null && this.pin.equals(pin);
    }

    @Override
    public String getInfo() {
        return nama + " (@" + username + ")";
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPin() { return pin; }
    public void setPin(String pin) { this.pin = pin; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getInitials() { return initials; }
    public void setInitials(String initials) { this.initials = initials; }
    public String getFotoProfil() { return fotoProfil; }
    public void setFotoProfil(String fotoProfil) { this.fotoProfil = fotoProfil; }
    public String getTema() { return tema == null || tema.isBlank() ? "light" : tema; }
    public void setTema(String tema) { this.tema = tema; }
    public boolean isTourSeen() { return tourSeen; }
    public void setTourSeen(boolean tourSeen) { this.tourSeen = tourSeen; }
}

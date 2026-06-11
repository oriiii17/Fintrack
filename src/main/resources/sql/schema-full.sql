CREATE DATABASE IF NOT EXISTS fintrack CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fintrack;

CREATE TABLE IF NOT EXISTS users (
    id_user INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    pin CHAR(4) NOT NULL,
    nama VARCHAR(100) NOT NULL,
    email VARCHAR(100),
    initials VARCHAR(8),
    foto_profil VARCHAR(255),
    tema VARCHAR(30) NOT NULL DEFAULT 'light',
    tour_seen BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS kategori (
    id_kategori INT AUTO_INCREMENT PRIMARY KEY,
    id_user INT NOT NULL,
    nama_kategori VARCHAR(50) NOT NULL,
    jenis ENUM('pemasukan','pengeluaran') NOT NULL,
    ikon VARCHAR(50),
    warna VARCHAR(20),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_kategori_user FOREIGN KEY (id_user) REFERENCES users(id_user) ON DELETE CASCADE,
    CONSTRAINT uq_kategori_user_name_type UNIQUE (id_user, nama_kategori, jenis)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS transaksi (
    id_transaksi INT AUTO_INCREMENT PRIMARY KEY,
    id_user INT NOT NULL,
    id_kategori INT NOT NULL,
    jenis ENUM('pemasukan','pengeluaran') NOT NULL,
    nominal DECIMAL(15,2) NOT NULL,
    tanggal DATE NOT NULL,
    catatan TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_transaksi_user FOREIGN KEY (id_user) REFERENCES users(id_user) ON DELETE CASCADE,
    CONSTRAINT fk_transaksi_kategori FOREIGN KEY (id_kategori) REFERENCES kategori(id_kategori) ON DELETE RESTRICT,
    INDEX idx_transaksi_user_tanggal (id_user, tanggal),
    INDEX idx_transaksi_user_jenis (id_user, jenis)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS anggaran (
    id_anggaran INT AUTO_INCREMENT PRIMARY KEY,
    id_user INT NOT NULL,
    id_kategori INT NOT NULL,
    bulan TINYINT NOT NULL,
    tahun YEAR NOT NULL,
    batas_nominal DECIMAL(15,2) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_anggaran_user FOREIGN KEY (id_user) REFERENCES users(id_user) ON DELETE CASCADE,
    CONSTRAINT fk_anggaran_kategori FOREIGN KEY (id_kategori) REFERENCES kategori(id_kategori) ON DELETE RESTRICT,
    CONSTRAINT ck_anggaran_bulan CHECK (bulan BETWEEN 1 AND 12),
    CONSTRAINT uq_anggaran_user_kategori_periode UNIQUE (id_user, id_kategori, bulan, tahun)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS goals (
    id_goals INT AUTO_INCREMENT PRIMARY KEY,
    id_user INT NOT NULL,
    id_kategori INT NULL,
    judul_target VARCHAR(100) NOT NULL,
    target_nominal DECIMAL(15,2) NOT NULL,
    nominal_saat_ini DECIMAL(15,2) NOT NULL DEFAULT 0,
    tanggal_target DATE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_goals_user FOREIGN KEY (id_user) REFERENCES users(id_user) ON DELETE CASCADE,
    CONSTRAINT fk_goals_kategori FOREIGN KEY (id_kategori) REFERENCES kategori(id_kategori) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS insight (
    id_insight INT AUTO_INCREMENT PRIMARY KEY,
    id_user INT NOT NULL,
    judul VARCHAR(100) NOT NULL,
    deskripsi VARCHAR(225) NOT NULL,
    kategori_insight VARCHAR(50) NOT NULL,
    prioritas ENUM('RENDAH','SEDANG','TINGGI') NOT NULL DEFAULT 'RENDAH',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_insight_user FOREIGN KEY (id_user) REFERENCES users(id_user) ON DELETE CASCADE,
    INDEX idx_insight_user_prioritas (id_user, prioritas)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

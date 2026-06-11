package com.fintrack.controller;

/**
 * Dipakai oleh MainLayoutController untuk me-refresh data halaman
 * ketika halaman diambil dari cache navigasi.
 */
public interface Refreshable {
    void refresh();
}

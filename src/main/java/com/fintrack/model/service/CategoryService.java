package com.fintrack.model.service;

import com.fintrack.model.dao.KategoriDAO;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;
import com.fintrack.util.AppEvents;
import com.fintrack.util.IconUtil;
import com.fintrack.util.ValidationUtil;

import java.util.ArrayList;
import java.util.List;

public class CategoryService {
    private final KategoriDAO dao = new KategoriDAO();

    public ArrayList<Kategori> getCurrentUserCategories() {
        return new ArrayList<>(dao.getByUserId(SessionService.getCurrentUserId()));
    }

    public ArrayList<Kategori> getCurrentUserCategories(JenisTransaksi jenis) {
        return new ArrayList<>(dao.getByUserAndJenis(SessionService.getCurrentUserId(), jenis));
    }

    public Kategori add(String name, JenisTransaksi jenis, String icon, String color) {
        ValidationUtil.require(!ValidationUtil.isBlank(name), "Nama kategori wajib diisi.");
        ValidationUtil.require(jenis != null, "Jenis kategori wajib dipilih.");
        Kategori kategori = new Kategori(0, SessionService.getCurrentUserId(), name.trim(), jenis, IconUtil.defaultIcon(icon), IconUtil.defaultColor(color), null);
        dao.tambah(kategori);
        publishCategoryRelatedEvents();
        return kategori;
    }

    public void edit(Kategori kategori, String name, JenisTransaksi jenis, String icon, String color) {
        ValidationUtil.require(kategori != null, "Pilih kategori yang akan diedit.");
        ValidationUtil.require(!ValidationUtil.isBlank(name), "Nama kategori wajib diisi.");
        ValidationUtil.require(jenis != null, "Jenis kategori wajib dipilih.");
        kategori.setNamaKategori(name.trim());
        kategori.setJenis(jenis);
        kategori.setIkon(IconUtil.defaultIcon(icon));
        kategori.setWarna(IconUtil.defaultColor(color));
        dao.edit(kategori);
        publishCategoryRelatedEvents();
    }

    public void delete(Kategori kategori) {
        ValidationUtil.require(kategori != null, "Pilih kategori yang akan dihapus.");
        dao.hapus(kategori.getId());
        publishCategoryRelatedEvents();
    }

    public KategoriDAO.CategoryUsage usage(Kategori kategori) {
        ValidationUtil.require(kategori != null, "Pilih kategori yang akan dihapus.");
        return dao.usage(SessionService.getCurrentUserId(), kategori.getId());
    }

    public KategoriDAO.DeleteCascadeResult deleteWithAdjustment(Kategori kategori) {
        ValidationUtil.require(kategori != null, "Pilih kategori yang akan dihapus.");
        KategoriDAO.DeleteCascadeResult result = dao.hapusDenganPenyesuaian(kategori);
        publishCategoryRelatedEvents();
        return result;
    }

    public List<Kategori> getAll() {
        return dao.getByUserId(SessionService.getCurrentUserId());
    }

    private void publishCategoryRelatedEvents() {
        int userId = SessionService.getCurrentUserId();
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.CATEGORY_CHANGED, userId));
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.BUDGET_CHANGED, userId));
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.TRANSACTION_CHANGED, userId));
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.GOAL_CHANGED, userId));
    }
}

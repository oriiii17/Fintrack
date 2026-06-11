package com.fintrack.model.dao;

import java.util.List;

public interface Manageable<T> {
    void tambah(T entity);
    T cariById(int id);
    List<T> getAll();
    void edit(T entity);
    void hapus(int id);
}

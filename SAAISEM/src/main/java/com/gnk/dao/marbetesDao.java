/*
 * Document   : marbetesDao
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package com.gnk.dao;

/**
 *
 * @author sistemas_cedis
 */
public interface marbetesDao {

    public String nombreUnidad(int folio, int Proyecto);

    public boolean insertar(String unidad, int folio, int marbetes, int Proyecto, String rutaParam, String RutaN);
}

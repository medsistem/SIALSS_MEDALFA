/*
 * Document   : ProcesarRequerimientoDao
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package com.gnk.dao;

/**
 *
 * @author sistemas_cedis
 */
public interface ProcesarRequerimientoDao {

    public boolean ConfirmarRequerimiento(String Usuario, String Folio, String Unidad, String ClaCli);
    
    public boolean actualizaRequerimiento(int id, int cantidad);
    
    public boolean agregaFecha(int folio, String unidad, String fecha);
}

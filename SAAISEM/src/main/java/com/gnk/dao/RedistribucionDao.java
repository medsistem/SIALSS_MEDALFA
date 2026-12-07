/*
 * Document   : RedistribucionDao
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package com.gnk.dao;

/**
 * Interface redistribución ubicaciones transaccional
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public interface RedistribucionDao {

    public boolean RedistribucionUbica(String Ubicacion, String IdLote, int CantMov, String Usuario);
}

/*
 * Document   : FacturacionEnseresDao
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package com.gnk.dao;

import org.json.simple.JSONArray;

/**
 *
 * @author sistemas_cedis
 */
public interface FacturacionEnseresDao {

    public boolean RegistrarEnseres(String Usuario, String Unidad, String ClaProE, String FechaEntE, int CantidadE, int Folio);

    public JSONArray MostrarRegistros(String Usuario, String Unidad, int Folio);

    public boolean EliminarCapEnseres(String Usuario, String Unidad, int Folio);

    public boolean EliminaRegistroEnseres(String IdReg);

    public boolean ConfirmarFactTempEnseres(String Usuario, String Observaciones);

    public JSONArray MostrarEnseres();

    public JSONArray Registro(String OrdenCompra, String Proveedor);

    public JSONArray ActualizaReq(String OrdenCompra, String Proveedor, String Cantidad, String IdRegistro);

    public boolean AutorizarEnseres(String ordenCompra, String Proveedor, String Usuario);
}

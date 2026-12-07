/*
 * Document   : ReporteadorDao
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
public interface ReporteadorDao {

    public JSONArray ObtenerJurisdicciones();

    public JSONArray ObtenerMunicipio(String Jurisdicciones);

    public JSONArray ObtenerUnidad(String Jurisdicciones, String Municipio);

    public JSONArray ObtenerUnidades();

    public JSONArray ObtenerTipoUnidad();
}

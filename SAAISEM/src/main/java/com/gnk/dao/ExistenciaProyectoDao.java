/*
 * Document   : ExistenciaProyectoDao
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
public interface ExistenciaProyectoDao {

    public JSONArray ObtenerProyectos();

    public JSONArray ObtenerProyectosClientes(String ProyectoCL);

    public JSONArray ObtenerProyectosConsulta(String Proyecto);

    public JSONArray MostrarRegistros(String Proyecto, String Tipo);

    public JSONArray MostrarRegistrosCompra(String Proyecto, String Tipo);
    
    public JSONArray MostrarRegistrosCompraFonsabi(String Proyecto, String Tipo);

    public JSONArray MostrarRegistrosCompraPrograma(String Proyecto, String Tipo);

    public JSONArray MostrarRegistrosCompraDis(String Proyecto, String Tipo);

    public JSONArray MostrarTodos(String Tipo);

    public JSONArray MostrarTodosClientes(String ProyectoCL);

    public JSONArray MostrarTodosCompra(String Tipo);
    
    public JSONArray MostrarAuditoria(String Tipo);

    public JSONArray MostrarTodosConsulta(String Proyecto);

    public JSONArray ObtenerTipoUnidad();

    public JSONArray MostrarRegistrosFact(String TipoUnidad, String Fecha);

    public JSONArray MostrarTodosFact(String Fecha);
}

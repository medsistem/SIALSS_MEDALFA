/*
 * Document   : CatalogosDao
 * Created on : 12/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package Catalogos;

import org.json.simple.JSONArray;

/**
 *
 * @author sistemas_cedis
 */
public interface CatalogosDao {

    public String GenerarMarbete(String Clave, String Lote, int Proyecto);

    public JSONArray ObtenerProyectos();
    
    public JSONArray ObtenerLotes();
    
    public JSONArray ObtenerProductos();
    
}

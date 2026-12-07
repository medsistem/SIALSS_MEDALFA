/*
 * Document   : ConsultaModificafolioDao
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package ModificarFolio;

import org.json.simple.JSONArray;

/**
 *
 * @author sistemas_cedis
 */
public interface ConsultaModificafolioDao {

    public JSONArray getRegistro(String Folio);

    public JSONArray getEliminaRegistro(String Folio, String IdReg);

    public JSONArray getValidaDevolucion(String Folio, String Obs, String Usuario);
}

/*
 * Document   : ConsultaDevoDao
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package Develuciones;

import org.json.simple.JSONArray;

/**
 * Interface class ConsultaDevoDao devoluciones
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public interface ConsultaDevoDao {

    public JSONArray getRegistro(String Folio);

    public JSONArray getEliminaRegistro(String Folio, String IdReg);

    public JSONArray getValidaDevolucion(String Folio, String Obs, String Usuario, String Proyectos);

    public boolean validaDevolucionTran(String Folio, String Obs, String Usuario, String Proyectos, String ubicaDevFact);
}

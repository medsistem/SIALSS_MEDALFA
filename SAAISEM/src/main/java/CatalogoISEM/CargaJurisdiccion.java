/*
 * Document   : CargaJurisdiccion
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package CatalogoISEM;

import java.sql.ResultSet;
import conn.*;

/**
 * Proceso para registrar Jurisdicciones
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class CargaJurisdiccion {

    ConectionDB con = new ConectionDB();

    public String cargaJuris(String id_usu, String fol_abasto) {
        String mensaje;
        try {
            con.conectar();
            try {
                ResultSet rset = con.consulta("select * from tb_juriistemp");
                while (rset.next()) {

                    con.actualizar("insert into tb_juriis values('" + rset.getString(1) + "','" + rset.getString(2) + "','" + rset.getInt(3) + "')");
                }

                mensaje = "Datos Cargados Correctamente";
            } catch (Exception e) {
                mensaje = e.getMessage();
            }
            con.cierraConexion();
        } catch (Exception e) {
            mensaje = e.getMessage();
        }
        return mensaje;
    }
}

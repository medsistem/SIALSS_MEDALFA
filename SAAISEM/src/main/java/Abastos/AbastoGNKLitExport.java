/*
 * Document   : AbastoGNKLitExport
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package Abastos;

import conn.ConectionDBTrans;
import java.sql.ResultSet;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.text.DecimalFormat;

import java.io.File;

/**
 * Proceso para generar abasto .SGW
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class AbastoGNKLitExport {

    public String Exportar(String id_usu, String Folio) {

        String mensaje = "Se Genero Correctamente";
        DecimalFormat f = new DecimalFormat("##0.00");
        try {
               ConectionDBTrans conn = new ConectionDBTrans();
               // Connection conn = new Connection();
            double F_CosUni = 0.0, CosServSub = 0.0;
            int F_Cansur = 0;
            String F_CosVensIVA = "", F_IVAP = "", F_CosSersIVA = "", F_IVAS = "", F_Cveuni = "", Tipo = "";
            File archivo;

            archivo = new File("C:\\TXT\\T_" + Folio + ".SGW");
            Class.forName("org.mariadb.jdbc.Driver").newInstance();
   
            
                BufferedWriter fw = new BufferedWriter(new FileWriter(archivo));
                
                String query = "SELECT F_ClaDoc, F_FecApl, M.F_ClaPro, F_CantSur, F_Costo, F_Lote, F_DesArtIS, F_ClaLot, F_Monto, F_FecCad "
                        + "FROM tb_transferencias M INNER JOIN tb_artiis A ON M.F_ClaPro = LTRIM(RTRIM(A.F_ClaInt)) INNER JOIN TB_Lote L ON M.F_Lote = L.F_FolLot "
                        + "WHERE F_ClaDoc = '76' "
                        + "ORDER BY F_FecApl, F_ClaDoc";
               // Statement stmt = conn.createStatement();
                ResultSet rs = conn.consulta(query);
                
                while (rs.next()) {
                    
                    fw.append(rs.getString(1) + ",");
                    
                    fw.newLine();
                }
                fw.flush();
                fw.close();
            conn.cierraConexion();
            System.out.println("Se creo correctamente");
        } catch (Exception e) {
            System.err.println("No se pudo generar el archivo" + e);
        }
        return mensaje;
    }

}

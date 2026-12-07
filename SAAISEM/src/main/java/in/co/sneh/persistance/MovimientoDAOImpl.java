/*
 * Document   : MovimientoDAOImpl
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package in.co.sneh.persistance;

import in.co.sneh.model.Movimiento;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author sistemas_cedis
 */
public class MovimientoDAOImpl {

    private Connection con;

    public MovimientoDAOImpl(Connection con) {
        this.con = con;
    }
    
    public void addMovimiento(Movimiento m){
        try {
            String qry = "INSERT INTO tb_movinv VALUES (?,curdate(),?,?,?,?,?,?,?,?,?,?,curtime(),?,?);";
            PreparedStatement psInsert = this.con.prepareStatement(qry);
            psInsert.setInt(1, 0);
            
            psInsert.setString(2, m.getDocMov());
            psInsert.setInt(3, m.getConMov());
            psInsert.setString(4, m.getProMov());
            psInsert.setInt(5, m.getCantMov());
            psInsert.setDouble(6, m.getCostMov());
            psInsert.setDouble(7, m.getTotalMov());
            psInsert.setInt(8, m.getSigMov());
            psInsert.setInt(9, m.getLotMov());
            psInsert.setString(10, m.getUbiMov());
            psInsert.setInt(11, m.getClaProve());
            
            psInsert.setString(12, m.getUser());
            psInsert.setString(13, m.getComentarios()== null ? "": m.getComentarios());
            System.out.println(psInsert);
            psInsert.executeUpdate();
            
        } catch (SQLException ex) {
            Logger.getLogger(MovimientoDAOImpl.class.getName()).log(Level.SEVERE, null, ex);
        }
        
    }
}

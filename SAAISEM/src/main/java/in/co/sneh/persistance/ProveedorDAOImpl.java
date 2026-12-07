/*
 * Document   : ProveedorDAOImpl
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package in.co.sneh.persistance;

import in.co.sneh.model.Proveedor;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 *
 * @author sistemas_cedis
 */
public class ProveedorDAOImpl {
    private Connection con;
    
    public ProveedorDAOImpl(Connection con){
        this.con=con;
    }
    
    public Proveedor findByName(String name){
        try{
        String sql = "SELECT F_ClaProve, F_NomPro from tb_proveedor where F_NomPro= ?";
        PreparedStatement ps= this.con.prepareStatement(sql);
        ps.setString(1, name);
        ResultSet rs = ps.executeQuery();
        while(rs.next()){
            Proveedor p = new Proveedor();
            p.setClaProvee(rs.getInt("F_ClaProve"));
            p.setNombre(rs.getString("F_NomPro"));
            return p;
        }
        
        }catch(SQLException e){
            e.printStackTrace();
        }
        return null;
    }
}

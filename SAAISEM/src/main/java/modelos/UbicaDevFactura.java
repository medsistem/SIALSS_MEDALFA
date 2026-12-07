/*
 * Document   : UbicaDevFactura
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package modelos;

/**
 *
 * @author sistemas_cedis
 */
public class UbicaDevFactura {
    int id;
    String f_claUbi, estatus;


    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getF_claUbi() {
        return f_claUbi;
    }

    public void setF_claUbi(String f_claUbi) {
        this.f_claUbi = f_claUbi;
    }

    public String getEstatus() {
        return estatus;
    }

    public void setEstatus(String estatus) {
        this.estatus = estatus;
    }

    @Override
    public String toString() {
        return "UbicaDevFactura{" + "id=" + id + ", f_claUbi=" + f_claUbi + ", estatus=" + estatus + '}';
    }
    
    
    
}

/*
 * Document   : ConectionDB_SQLServer
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package conn;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Conexión a la Base de Datos SQL Modulas
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class ConectionDB_SQLServer {

//variables miembro
    private String usuario;
    private String clave;
    private String url;
    private String driverClassName;
    private Connection conn = null;
    private Statement estancia;
    public Object objeto;

    private ResultSet rset;
    public String id_medico;

//CONSTRUCTORES
    //Constructor que toma los datos de conexion por medio de parametros
    public ConectionDB_SQLServer(String usuario, String clave, String url, String driverClassName) {
        this.usuario = usuario;
        this.clave = clave;
        this.url = url;
        this.driverClassName = driverClassName;
    }

    //Constructor que crea la conexion sin parametros con unos definidos en la clase
    //(meter los datos correspondientes)
    public ConectionDB_SQLServer() {
        // Modula (SQL Server): datos en el .env; sin SQLSERVER_URL la conexión queda deshabilitada como antes.
        this.usuario = mx.medalfa.sialss.config.Entorno.get("SQLSERVER_USUARIO");
        this.clave = mx.medalfa.sialss.config.Entorno.get("SQLSERVER_CONTRASENA");
        this.url = mx.medalfa.sialss.config.Entorno.get("SQLSERVER_URL");
        //this.url = "jdbc:sqlserver://192.168.2.160\\BUSINESS\\SQLEXPRESS:49457;databaseName=HOST_IMPEXP_GNK";
//        this.url = "jdbc:sqlserver://192.168.8.160\\DESKTOP-EELHNCP\\SQLEXPRESS:1433;databaseName=HOST_IMPEXP_GNK";
//             this.url = "jdbc:sqlserver://192.168.8.160\\MDF-MODULA\\SQLEXPRESS:1433;databaseName=HOST_IMPEXPA";
        this.driverClassName = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
    }

    //metodos para recuperar los datos de conexion
    public String getClave() {
        return clave;
    }

    public String getUrl() {
        return url;
    }

    public String getUsuario() {
        return usuario;
    }

    public Connection getConn() {
        return conn;
    }

    public String getDriverClassName() {
        return driverClassName;
    }

    //metodos para establecer los valores de conexion
    public void setClave(String clave) {
        this.clave = clave;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public void setUsuario(String usuario) throws SQLException {
        this.usuario = usuario;
    }

    public void setConn(Connection conn) {
        this.conn = conn;
    }

    public void setDriverClassName(String driverClassName) {
        this.driverClassName = driverClassName;
    }

//la conexion propiamente dicha
    public boolean conectar() throws SQLException {
        try {
            Class.forName(this.driverClassName).newInstance();
            this.conn = DriverManager.getConnection(this.url, this.usuario, this.clave);
//           System.out.println("Se conectó de FORMA EXITOSA ");
            return true;
        } catch (Exception err) {
            System.out.println("Error " + err.getMessage());
            return false;
        }
    }
    //Cerrar la conexion

    public void cierraConexion() throws SQLException {
        this.conn.close();
    }

//METODOS PARA TRABAJAR CON LA BASE DE DATOS
    public ResultSet consulta(String consulta) throws SQLException {
        this.estancia = (Statement) conn.createStatement();
        System.out.println(consulta);
        return this.estancia.executeQuery(consulta);
    }
//METODO PARA EJECUTAR

    public int ejecutar(String ejecuta) throws SQLException {
        System.out.println(ejecuta);
        Statement st = (Statement) this.conn.createStatement();
        return st.executeUpdate(ejecuta);
    }
}
/**/

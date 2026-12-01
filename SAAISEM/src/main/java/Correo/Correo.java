/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Correo;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Properties;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import conn.*;
import java.sql.ResultSet;

/**
 * Envío de correo Registro de ordenes de compras
 *
 * @author MEDALFA SOFTWARE
 * @version 1.40
 */
public class Correo extends HttpServlet {

    private String cuenta_correo;
    private String nombre;
    private String comentario;
    private String qry;
    ConectionDB obj = new ConectionDB();

    /**
     * Processes requests for both HTTP <code>GET</code> and <code>POST</code>
     * methods.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");

        PrintWriter out = response.getWriter();

    }

    public void enviaCorreo(String folio) {
        try {
            /* TODO output your page here. You may use following sample code. */
            Properties props = new Properties();
            props.setProperty("mail.smtp.host", "smtp.gmail.com");
            props.setProperty("mail.smtp.starttls.enable", "true");
            props.setProperty("mail.smtp.port", "587");
            props.setProperty("mail.smtp.user", "medalfawms2@gmail.com");
            props.setProperty("mail.smtp.auth", "true");

            // Preparamos la sesion
            Session session = Session.getDefaultInstance(props);

            // Construimos el mensaje
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress("medalfawms2@gmail.com"));
            message.addRecipient(Message.RecipientType.TO, new InternetAddress("sistemasmedalfa@outlook.com"));
//            message.addRecipient(Message.RecipientType.BCC, new InternetAddress("sistemasmedalfa@outlook.com"));
            message.setSubject("Recibimos su orden de compra / MEDALFA");
            System.out.println("Recibimos su orden de compra / MEDALFA");
            String mensaje = "Se acaba de enviar la siguiente orden de compra: " + folio + "\n";
            try {
                obj.conectar();
                ResultSet rset = obj.consulta("select p.F_FecSur, p.F_HorSur, pro.F_NomPro, u.F_Usuario from tb_pedido_sialss p, tb_proveedor pro, tb_usuariosisem u where u.F_IdUsu = p.F_IdUsu and p.F_Provee = pro.F_ClaProve and  F_NoCompra = '" + folio + "' group by pro.F_NomPro ");
                while (rset.next()) {
                    mensaje = mensaje + "Proveedor: " + rset.getString(3) + "\n"
                            + "Fecha de Entrega: " + rset.getString(1) + " " + rset.getString(2) + "\n"
                            + "Orden capurada por: " + rset.getString(4) + "\n";
                }
                obj.cierraConexion();
            } catch (Exception e) {
            }
            mensaje = mensaje + "Clave\t\t\tCantidad\n";
            try {
                obj.conectar();
                ResultSet rset = obj.consulta("select F_Clave, F_Cant, F_Obser from tb_pedidoisem where F_NoCompra = '" + folio + "' ");
                while (rset.next()) {
                    mensaje = mensaje + rset.getString(1) + "\t\t" + rset.getString(2) + "\t\t" + rset.getString(3) + "\n";
                }
                obj.cierraConexion();
            } catch (Exception e) {
            }
            System.out.println(mensaje);
            message.setText(mensaje);

            // Lo enviamos.
            Transport t = session.getTransport("smtp");
            t.connect("medalfawms2@gmail.com", "M3d&&Wms2020");
            t.sendMessage(message, message.getAllRecipients());

            // Cierre.
            t.close();
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    public void enviaCorreoSugerencia(String ObsGral, String Solicitante) {
        try {
            ConectionDB con = new ConectionDB();
            con.conectar();
            /* TODO output your page here. You may use following sample code. */

            String F_NomCli = "", Medico = "", CorreoNotifica = "", CorreoUnidad = "", CorreoSol = "", Justificacion = "";
            int Pzas = 0, Clave = 0;
            ResultSet rset = con.consulta("SELECT CONCAT( u.F_Usu, ' ', u.F_Apellido, ' ', u.F_ApellidoM ) AS F_NomCli, F_Correo FROM tb_usuarios u WHERE F_Usu= '" + Solicitante + "' ORDER BY u.F_Acceso = 'ALMACEN' DESC LIMIT 1;");
            while (rset.next()) {
                F_NomCli = rset.getString(1);
                CorreoUnidad = rset.getString(2);
            }

            ResultSet rsetCorreo = con.consulta("SELECT F_DesCorreo FROM tb_correosrequerimiento WHERE F_Nombre='SugerenciaSaa';");
            while (rsetCorreo.next()) {
                CorreoNotifica = rsetCorreo.getString(1);
            }

            if (!(CorreoUnidad.equals(""))) {
                CorreoNotifica = CorreoNotifica + CorreoUnidad;
            }
            CorreoNotifica = CorreoNotifica;

            Properties props = new Properties();
            props.setProperty("mail.smtp.host", "smtp.gmail.com");
            props.setProperty("mail.smtp.starttls.enable", "true");
            props.setProperty("mail.smtp.port", "587");
            props.setProperty("mail.smtp.user", "medalfawms2@gmail.com");
            props.setProperty("mail.smtp.auth", "true");

            // Preparamos la sesion
            Session session = Session.getDefaultInstance(props);

            // Construimos el mensaje
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress("medalfawms2@gmail.com"));

            String[] recipientList = CorreoNotifica.split(",");
            InternetAddress[] recipientAddress = new InternetAddress[recipientList.length];
            int counter = 0;
            for (String recipient : recipientList) {
                recipientAddress[counter] = new InternetAddress(recipient.trim());
                counter++;
            }
            message.setRecipients(Message.RecipientType.TO, recipientAddress);

            message.setSubject("Sugerencia SAA: " + F_NomCli);
            String mensaje = "Se acaba de enviar la sugerencia del SAA: \n";
            mensaje = mensaje + "Generado Por: " + F_NomCli + "\n";
            mensaje = mensaje + "\n\n";
            mensaje = mensaje + "Sugerencia: " + ObsGral + "\n";

            mensaje = mensaje + "\n\n";

            message.setText(mensaje);

            // Lo enviamos.
            Transport t = session.getTransport("smtp");
            t.connect("medalfawms2@gmail.com", "M3d&&Wms2020");
            t.sendMessage(message, message.getAllRecipients());

            // Cierre.
            t.close();
            con.cierraConexion();
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    public void enviaCorreoSugerenciaCompra(String ObsGral, String Solicitante) {
        try {
            ConectionDB con = new ConectionDB();
            con.conectar();
            /* TODO output your page here. You may use following sample code. */

            String F_NomCli = "", Medico = "", CorreoNotifica = "", CorreoUnidad = "", CorreoSol = "", Justificacion = "";
            int Pzas = 0, Clave = 0;
            ResultSet rset = con.consulta("SELECT CONCAT( u.F_Usu, ' ', u.F_Apellido, ' ', u.F_ApellidoM ) AS F_NomCli, F_Correo FROM tb_usuarios u WHERE F_Usu= '" + Solicitante + "' ORDER BY u.F_Acceso = 'COMPRAS' DESC LIMIT 1;");
            while (rset.next()) {
                F_NomCli = rset.getString(1);
                CorreoUnidad = rset.getString(2);
            }

            ResultSet rsetCorreo = con.consulta("SELECT F_DesCorreo FROM tb_correosrequerimiento WHERE F_Nombre='SugerenciaSaa';");
            while (rsetCorreo.next()) {
                CorreoNotifica = rsetCorreo.getString(1);
            }

            if (!(CorreoUnidad.equals(""))) {
                CorreoNotifica = CorreoNotifica + CorreoUnidad;
            }
            CorreoNotifica = CorreoNotifica;

            Properties props = new Properties();
            props.setProperty("mail.smtp.host", "smtp.gmail.com");
            props.setProperty("mail.smtp.starttls.enable", "true");
            props.setProperty("mail.smtp.port", "587");
            props.setProperty("mail.smtp.user", "medalfawms2@gmail.com");
            props.setProperty("mail.smtp.auth", "true");

            // Preparamos la sesion
            Session session = Session.getDefaultInstance(props);

            // Construimos el mensaje
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress("medalfawms2@gmail.com"));

            String[] recipientList = CorreoNotifica.split(",");
            InternetAddress[] recipientAddress = new InternetAddress[recipientList.length];
            int counter = 0;
            for (String recipient : recipientList) {
                recipientAddress[counter] = new InternetAddress(recipient.trim());
                counter++;
            }
            message.setRecipients(Message.RecipientType.TO, recipientAddress);

            message.setSubject("Sugerencia SAA: " + F_NomCli);
            String mensaje = "Se acaba de enviar la sugerencia del SAA: \n";
            mensaje = mensaje + "Generado Por: " + F_NomCli + "\n";
            mensaje = mensaje + "\n\n";
            mensaje = mensaje + "Sugerencia: " + ObsGral + "\n";

            mensaje = mensaje + "\n\n";

            message.setText(mensaje);

            // Lo enviamos.
            Transport t = session.getTransport("smtp");
            t.connect("medalfawms2@gmail.com", "M3d&&Wms2020");
            t.sendMessage(message, message.getAllRecipients());

            // Cierre.
            t.close();
            con.cierraConexion();
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    public void enviaCorreoOC(String OC, String Solicitante) {
        try {
            ConectionDB con = new ConectionDB();
            con.conectar();
            /* TODO output your page here. You may use following sample code. */

            String F_NomCli = "", Medico = "", CorreoNotifica = "", CorreoUnidad = "", CorreoSol = "", Justificacion = "";
            int Pzas = 0, Clave = 0;
            ResultSet rset = con.consulta("SELECT CONCAT( u.F_Usu, ' ', u.F_Apellido, ' ', u.F_ApellidoM ) AS F_NomCli, F_Correo FROM tb_usuarios u WHERE F_IdUsu = '" + Solicitante + "';");
            while (rset.next()) {
                F_NomCli = rset.getString(1);
                CorreoUnidad = rset.getString(2);
            }

            ResultSet rsetCorreo = con.consulta("SELECT F_DesCorreo FROM tb_correosrequerimiento WHERE F_Nombre='NotificaOC';");
            while (rsetCorreo.next()) {
                CorreoNotifica = rsetCorreo.getString(1);
            }

            if (!(CorreoUnidad.equals(""))) {
                CorreoNotifica = CorreoNotifica +","+ CorreoUnidad;
            }
            CorreoNotifica = CorreoNotifica;

            Properties props = new Properties();
            props.setProperty("mail.smtp.host", "smtp.gmail.com");
            props.setProperty("mail.smtp.starttls.enable", "true");
            props.setProperty("mail.smtp.port", "587");
            props.setProperty("mail.smtp.user", "medalfawms2@gmail.com");
            props.setProperty("mail.smtp.auth", "true");

            // Preparamos la sesion
            Session session = Session.getDefaultInstance(props);

            // Construimos el mensaje
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress("medalfawms2@gmail.com"));

            String[] recipientList = CorreoNotifica.split(",");
            InternetAddress[] recipientAddress = new InternetAddress[recipientList.length];
            int counter = 0;
            for (String recipient : recipientList) {
                recipientAddress[counter] = new InternetAddress(recipient.trim());
                counter++;
            }
            message.setRecipients(Message.RecipientType.TO, recipientAddress);

            message.setSubject("Recibimos su ORDEN DE REPOSICIÓN DE INVENTARIO / MEDALFA OC: " + OC);
            String mensaje = "Se acaba de enviar la siguiente ORDEN DE REPOSICIÓN DE INVENTARIO: " + OC + "\n";
            mensaje = mensaje + "Generado Por: " + F_NomCli + "\n";
            mensaje = mensaje + "\n\n";
            rset = con.consulta("SELECT p.F_FecSur, p.F_HorSur, pro.F_NomPro, u.F_Usuario FROM tb_pedido_sialss p INNER JOIN tb_proveedor pro ON p.F_Provee = pro.F_ClaProve INNER JOIN tb_usuariosisem u ON u.F_IdUsu = p.F_IdUsu WHERE  F_NoCompra = '" + OC + "' group by pro.F_NomPro ");
            while (rset.next()) {
                mensaje = mensaje + "Proveedor: " + rset.getString(3) + "\n"
                        + "Fecha de Entrega: " + rset.getString(1) + " " + rset.getString(2) + "\n"
                        + "Orden capurada por: " + F_NomCli + "\n";
            }

            mensaje = mensaje + "\n\n";

            mensaje = mensaje + "Clave\t\t\tCantidad\n";
            rset = con.consulta("select F_Clave, F_Cant, F_Obser from tb_pedido_sialss where F_NoCompra = '" + OC + "' ");
            while (rset.next()) {
                mensaje = mensaje + rset.getString(1) + "\t\t" + rset.getString(2) + "\t\t" + rset.getString(3) + "\n";
            }
            message.setText(mensaje);

            // Lo enviamos.
            Transport t = session.getTransport("smtp");
//            t.connect("medalfa.sistemas.isem@gmail.com", "medalfasistemas2019");// correo anterior
            t.connect("medalfawms2@gmail.com", "M3d&&Wms2020");
            t.sendMessage(message, message.getAllRecipients());

            // Cierre.
            t.close();
            con.cierraConexion();
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    // <editor-fold defaultstate="collapsed" desc="HttpServlet methods. Click on the + sign on the left to edit the code.">
    /**
     * Handles the HTTP <code>GET</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Handles the HTTP <code>POST</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Returns a short description of the servlet.
     *
     * @return a String containing servlet description
     */
    @Override
    public String getServletInfo() {
        return "Short description";
    }// </editor-fold>

}

/*
 * Document   : CorreoModiPass
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 17/12/2026
 */
package Correo;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import conn.*;
import mx.medalfa.sialss.config.CuentaCorreo;

/**
 * Envío de correo modificación de password
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class CorreoModiPass extends HttpServlet {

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

    /** Aviso de cambio de contraseña. Nunca lleva la contraseña ni copia a otra cuenta. */
    public void enviaCorreo(String correo, String usuario) {
        if (!CuentaCorreo.disponible("cambio de contraseña")) {
            return;
        }
        try {
            /* TODO output your page here. You may use following sample code. */
            // Preparamos la sesion
            Session session = CuentaCorreo.sesion();

            // Construimos el mensaje
            MimeMessage message = new MimeMessage(session);
            //Correo de donde se enviará el mensaje
            message.setFrom(CuentaCorreo.remitente());
            //Direcciones de correo a enviar
            message.addRecipient(Message.RecipientType.TO, new InternetAddress(correo));

            // Cuerpo del mensaje
            message.setSubject("Se modificó su contraseña en el sistema SAA");
            String mensaje = "Se modificó la contraseña de su usuario en el sistema SAA.\n"
                    + "Usuario: " + usuario + "\n\n"
                    + "Por seguridad, la contraseña no se envía por correo. "
                    + "Si usted no pidió este cambio, avise al administrador del sistema.\n";

            message.setText(mensaje);

            // Lo enviamos.
            CuentaCorreo.enviar(session, message);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    /** Aviso de usuario creado. Nunca lleva la contraseña: la entrega en persona quien dio de alta al usuario. */
    public void NuevoUsuario(String correo, String usuario) {
        if (!CuentaCorreo.disponible("usuario nuevo")) {
            return;
        }
        try {
            /* TODO output your page here. You may use following sample code. */
            // Preparamos la sesion
            Session session = CuentaCorreo.sesion();

            // Construimos el mensaje
            MimeMessage message = new MimeMessage(session);
            //Correo de donde se enviará el mensaje
            message.setFrom(CuentaCorreo.remitente());
            //Direcciones de correo a enviar
            message.addRecipient(Message.RecipientType.TO, new InternetAddress(correo));

            // Cuerpo del mensaje
            message.setSubject("Usuario nuevo en el sistema SAA");
            String mensaje = "Se creó su usuario en el sistema SAA.\n"
                    + "Usuario: " + usuario + "\n\n"
                    + "Por seguridad, la contraseña no se envía por correo: se la entregará en persona el administrador "
                    + "que lo dio de alta. El sistema le pedirá cambiarla la primera vez que entre.\n";

            message.setText(mensaje);

            // Lo enviamos.
            CuentaCorreo.enviar(session, message);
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

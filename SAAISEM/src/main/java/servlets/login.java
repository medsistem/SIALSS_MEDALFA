/*
 * Document   : login
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 17/12/2026
 */
package servlets;

import in.co.sneh.model.Usuario;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import mx.medalfa.sialss.seguridad.Acceso;
import mx.medalfa.sialss.seguridad.ServicioAcceso;

/**
 * Inicio de sesión de Almacén (indexalmacen.jsp). Reglas comunes en {@link ServicioAcceso}:
 * bloqueo a los 3 intentos fallidos, sesión nueva al entrar, cierre de la sesión previa.
 * {@link LoginAuditoria} lo extiende para el acceso de Auditoría (mismos usuarios de Almacén en tb_usuarios).
 */
@WebServlet(name = "login", urlPatterns = {"/login"})
public class login extends HttpServlet {

    /** Acceso que valida este servlet; LoginAuditoria lo cambia y hereda todo lo demás. */
    protected Acceso acceso() {
        return Acceso.ALMACEN;
    }

    /** Datos extra de la sesión propios del acceso (Auditoría agrega los suyos). */
    protected void completarSesion(HttpSession sesion, Usuario usuario) {
    }

    /** Campo del usuario en el formulario. */
    protected String nombreUsuario(HttpServletRequest request) {
        return request.getParameter("nombre");
    }

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        // Código de verificación (no soy un robot): se revisa antes de la contraseña y no cuenta como intento fallido.
        if (mx.medalfa.sialss.seguridad.Captcha.activo()
                && !mx.medalfa.sialss.seguridad.Captcha.verificar(request.getSession(false), request.getParameter("captcha"))) {
            request.getSession(true).setAttribute("mensaje", "El código de verificación no coincide o ya venció. Escriba el de la imagen nueva.");
            response.sendRedirect(acceso().paginaLogin);
            return;
        }
        ServicioAcceso.Resultado r = ServicioAcceso.autenticar(request, acceso(),
                nombreUsuario(request), request.getParameter("pass"));

        if (r.estado() != ServicioAcceso.Estado.CORRECTO) {
            request.getSession(true).setAttribute("mensaje", r.mensaje());
            response.sendRedirect(acceso().paginaLogin);
            return;
        }
        HttpSession sesion = r.sesion();
        llenarSesion(sesion, r.usuario());
        completarSesion(sesion, r.usuario());
        // Recibo: el menú principal muestra una vez las citas de entrega del día (jspf/recordatorioCitas.jspf).
        if (acceso() == Acceso.ALMACEN && mx.medalfa.sialss.citas.RecordatorioCitas.aplica(r.usuario().getArea())) {
            sesion.setAttribute(mx.medalfa.sialss.citas.RecordatorioCitas.ATRIBUTO, Boolean.TRUE);
        }
        if (mx.medalfa.sialss.seguridad.PoliticaSesion.cambioPendiente(sesion)) {
            response.sendRedirect(mx.medalfa.sialss.seguridad.PoliticaSesion.paginaCambio(acceso()));
            return;
        }
        if (r.cerroOtraSesion()) {
            sesion.setAttribute("mensaje", "Se cerró otra sesión que estaba activa");
        }
        if (acceso() == Acceso.ALMACEN && "27".equals(r.usuario().getTipo())) {
            response.sendRedirect("consulta/isem.jsp?clues=&clave=&tipo=&fecha_ini=&fecha_fin=&pagina=");
        } else {
            response.sendRedirect(acceso().menu);
        }
    }

    private static void llenarSesion(HttpSession sesion, Usuario usuario) {
        sesion.setAttribute("Usuario", usuario.getUsuario());
        // "nombre" es el identificador con el que el sistema registra quién hizo cada captura (F_User de tb_compratemp,
        // tb_compra, tb_movinv, tb_transferencias... con llave a tb_usuarios.F_Usu): debe ser el usuario, no el nombre
        // de la persona (si eran distintos, las entradas y movimientos fallaban sin aviso). El nombre va en "nombreCompleto".
        sesion.setAttribute("nombre", usuario.getUsuario());
        sesion.setAttribute("nombreCompleto", usuario.getNombre());
        // Perfil real aparte; "Tipo" ve al superusuario (100) como ADMINISTRADOR (1) en las pantallas antiguas.
        sesion.setAttribute(mx.medalfa.sialss.seguridad.PoliticaSesion.PERFIL, usuario.getTipo());
        sesion.setAttribute("Tipo", mx.medalfa.sialss.seguridad.PoliticaSesion.tipoCompatible(usuario.getTipo()));
        sesion.setAttribute("IdUsu", usuario.getId() + "");
        sesion.setAttribute("Area", usuario.getArea());
        sesion.setAttribute("ProyectoCL", usuario.getProyecto());
        sesion.setAttribute("posClave", "0");
        sesion.setAttribute("tipoIngreso", "normal");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(acceso().paginaLogin);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    @Override
    public String getServletInfo() {
        return "Inicio de sesión de " + acceso();
    }
}

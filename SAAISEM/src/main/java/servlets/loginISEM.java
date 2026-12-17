/*
 * Document   : loginISEM
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 17/12/2026
 */
package servlets;

import in.co.sneh.model.Usuario;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import mx.medalfa.sialss.seguridad.Acceso;
import mx.medalfa.sialss.seguridad.ServicioAcceso;

/**
 * Inicio de sesión de Compras (indexCompras.jsp e indexMedalfa.jsp), usuarios de tb_usuarios con acceso COMPRAS.
 * Mismas reglas que antes (proyecto asignado, cambio de contraseña a los 90 días) con las reglas
 * comunes de {@link ServicioAcceso} (bloqueo a los 3 intentos, consultas parametrizadas).
 */
public class loginISEM extends HttpServlet {

    private static final String PAGINA_LOGIN = "indexCompras.jsp";

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        // Código de verificación (no soy un robot): se revisa antes de la contraseña y no cuenta como intento fallido.
        if (mx.medalfa.sialss.seguridad.Captcha.activo()
                && !mx.medalfa.sialss.seguridad.Captcha.verificar(request.getSession(false), request.getParameter("captcha"))) {
            request.getSession(true).setAttribute("mensaje", "El código de verificación no coincide o ya venció. Escriba el de la imagen nueva.");
            response.sendRedirect(PAGINA_LOGIN);
            return;
        }
        ServicioAcceso.Resultado r = ServicioAcceso.autenticar(request, Acceso.COMPRAS,
                request.getParameter("nombre"), request.getParameter("pass"));

        if (r.estado() != ServicioAcceso.Estado.CORRECTO) {
            request.getSession(true).setAttribute("mensaje", r.mensaje());
            response.sendRedirect(PAGINA_LOGIN);
            return;
        }
        Usuario u = r.usuario();
        HttpSession sesion = r.sesion();
        if (u.getProyecto() == null || u.getProyecto().isEmpty()) {
            sesion.setAttribute("mensaje", "No tienes Proyecto asignado");
            response.sendRedirect(PAGINA_LOGIN);
            return;
        }
        sesion.setAttribute("Usuario", u.getUsuario());
        // "nombre" es el identificador con el que el sistema registra quién hizo cada captura (F_User de tb_compratemp,
        // tb_compra, tb_movinv, tb_transferencias... con llave a tb_usuarios.F_Usu): debe ser el usuario, no el nombre
        // de la persona (si eran distintos, las entradas y movimientos fallaban sin aviso). El nombre va en "nombreCompleto".
        sesion.setAttribute("nombre", u.getUsuario());
        sesion.setAttribute("nombreCompleto", u.getNombre());
        sesion.setAttribute("Tipo", u.getTipo());
        sesion.setAttribute("IdUsu", u.getId() + "");
        sesion.setAttribute("ProyectoCL", u.getProyecto());
        sesion.setAttribute("posClave", "0");
        sesion.setAttribute("tipoIngreso", "compras");
        if (mx.medalfa.sialss.seguridad.PoliticaSesion.cambioPendiente(sesion)) {
            response.sendRedirect(mx.medalfa.sialss.seguridad.PoliticaSesion.paginaCambio(mx.medalfa.sialss.seguridad.Acceso.COMPRAS));
        } else {
            response.sendRedirect("main_menuCompras.jsp");
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(PAGINA_LOGIN);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    @Override
    public String getServletInfo() {
        return "Inicio de sesión de Compras";
    }
}

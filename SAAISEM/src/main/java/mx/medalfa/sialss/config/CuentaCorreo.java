/*
 * Document   : CuentaCorreo
 * Created on : 17/12/2026
 * Author     : sistemas_cedis
 * Updated on : 17/12/2026
 */
package mx.medalfa.sialss.config;

import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Cuenta SMTP con la que el sistema envía correos (clases del paquete Correo), leída del .env:
 * <ul>
 *   <li>{@code CORREO_USUARIO} y {@code CORREO_CONTRASENA}: sin ellos no se envía nada y queda un aviso en el log.</li>
 *   <li>{@code CORREO_SERVIDOR} (smtp.gmail.com) y {@code CORREO_PUERTO} (587).</li>
 * </ul>
 */
public final class CuentaCorreo {

    private static final Logger LOG = Logger.getLogger(CuentaCorreo.class.getName());

    private CuentaCorreo() {
    }

    /**
     * Se llama antes de armar un correo: si falta la cuenta avisa en el log y devuelve false.
     *
     * @param correo qué se iba a enviar, para el aviso
     */
    public static boolean disponible(String correo) {
        List<String> faltan = new ArrayList<>();
        for (String clave : new String[]{"CORREO_USUARIO", "CORREO_CONTRASENA"}) {
            if (Entorno.get(clave, "").isEmpty()) {
                faltan.add(clave);
            }
        }
        if (faltan.isEmpty()) {
            return true;
        }
        LOG.warning(() -> "Correo NO enviado (" + correo + "): falta " + String.join(" y ", faltan)
                + " en " + Entorno.descripcionArchivo());
        return false;
    }

    public static InternetAddress remitente() throws MessagingException {
        return new InternetAddress(Entorno.requerido("CORREO_USUARIO"));
    }

    public static Session sesion() {
        Properties props = new Properties();
        props.setProperty("mail.smtp.host", Entorno.get("CORREO_SERVIDOR", "smtp.gmail.com"));
        props.setProperty("mail.smtp.port", String.valueOf(Entorno.entero("CORREO_PUERTO", 587)));
        props.setProperty("mail.smtp.starttls.enable", "true");
        props.setProperty("mail.smtp.auth", "true");
        // getInstance y no getDefaultInstance: la compartida se queda con la primera configuración que se use.
        return Session.getInstance(props);
    }

    public static void enviar(Session sesion, MimeMessage mensaje) throws MessagingException {
        try (Transport t = sesion.getTransport("smtp")) {
            t.connect(Entorno.requerido("CORREO_USUARIO"), Entorno.requerido("CORREO_CONTRASENA"));
            t.sendMessage(mensaje, mensaje.getAllRecipients());
        }
    }
}

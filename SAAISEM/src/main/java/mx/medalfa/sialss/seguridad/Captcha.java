/*
 * Document   : Captcha
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 23/12/2026
 */
package mx.medalfa.sialss.seguridad;

import jakarta.servlet.http.HttpSession;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.imageio.ImageIO;

/**
 * Código de verificación con imagen para el login (no soy un robot), sin servicios externos.
 * La imagen la sirve {@link CaptchaServlet} ({@code /captcha}); el código queda en la sesión con vigencia de
 * 5 minutos y se usa una sola vez (acierte o no). Siempre está encendido: ya no se puede apagar desde el .env
 * ({@code LOGIN_CAPTCHA} se ignora).
 */
public final class Captcha {

    static final String ATRIBUTO = "sialss.captcha";
    /** Sin letras o números que se confunden (0/O, 1/I/L). */
    static final String LETRAS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    static final int LARGO = 5;
    static final long VIGENCIA_MS = 5 * 60 * 1000L;
    private static final SecureRandom AZAR = new SecureRandom();

    private Captcha() {
    }

    /** Siempre {@code true}: el código de verificación se pide en todos los logins, en cualquier ambiente. */
    public static boolean activo() {
        return true;
    }

    static String nuevoCodigo() {
        StringBuilder sb = new StringBuilder(LARGO);
        for (int i = 0; i < LARGO; i++) {
            sb.append(LETRAS.charAt(AZAR.nextInt(LETRAS.length())));
        }
        return sb.toString();
    }

    /** Genera un código nuevo, lo guarda en la sesión y devuelve la imagen PNG. */
    public static byte[] generar(HttpSession sesion) throws IOException {
        String codigo = nuevoCodigo();
        sesion.setAttribute(ATRIBUTO, codigo + "|" + (System.currentTimeMillis() + VIGENCIA_MS));
        return imagen(codigo);
    }

    /** ¿Coincide la respuesta con el código vigente? El código se borra siempre (un solo uso). */
    public static boolean verificar(HttpSession sesion, String respuesta) {
        if (sesion == null) {
            return false;
        }
        Object guardado = sesion.getAttribute(ATRIBUTO);
        sesion.removeAttribute(ATRIBUTO);
        if (!(guardado instanceof String g) || respuesta == null) {
            return false;
        }
        int i = g.indexOf('|');
        long vence;
        try {
            vence = Long.parseLong(g.substring(i + 1));
        } catch (RuntimeException e) {
            return false;
        }
        if (System.currentTimeMillis() > vence) {
            return false;
        }
        String esperado = g.substring(0, i);
        String dado = respuesta.trim().toUpperCase().replace(" ", "");
        return MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8), dado.getBytes(StandardCharsets.UTF_8));
    }

    static byte[] imagen(String codigo) throws IOException {
        int ancho = 180, alto = 56;
        BufferedImage img = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(244, 248, 247));
            g.fillRect(0, 0, ancho, alto);
            // Ruido: líneas y puntos
            for (int i = 0; i < 7; i++) {
                g.setColor(new Color(120 + AZAR.nextInt(100), 140 + AZAR.nextInt(90), 140 + AZAR.nextInt(90)));
                g.setStroke(new BasicStroke(1f + AZAR.nextFloat()));
                g.drawLine(AZAR.nextInt(ancho), AZAR.nextInt(alto), AZAR.nextInt(ancho), AZAR.nextInt(alto));
            }
            for (int i = 0; i < 120; i++) {
                g.setColor(new Color(150 + AZAR.nextInt(80), 150 + AZAR.nextInt(80), 150 + AZAR.nextInt(80)));
                g.fillRect(AZAR.nextInt(ancho), AZAR.nextInt(alto), 2, 2);
            }
            // Letras con giro y altura variables
            Font base = new Font(Font.SANS_SERIF, Font.BOLD, 30);
            int x = 14;
            for (char ch : codigo.toCharArray()) {
                AffineTransform t = new AffineTransform();
                t.rotate((AZAR.nextDouble() - 0.5) * 0.6);
                g.setFont(base.deriveFont(t));
                g.setColor(new Color(10 + AZAR.nextInt(40), 70 + AZAR.nextInt(40), 70 + AZAR.nextInt(40)));
                g.drawString(String.valueOf(ch), x, 38 + AZAR.nextInt(8) - 4);
                x += 30 + AZAR.nextInt(4);
            }
            // Línea que cruza el texto
            g.setColor(new Color(11, 84, 80));
            g.setStroke(new BasicStroke(2f));
            g.drawLine(8, 20 + AZAR.nextInt(16), ancho - 8, 20 + AZAR.nextInt(16));
        } finally {
            g.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}

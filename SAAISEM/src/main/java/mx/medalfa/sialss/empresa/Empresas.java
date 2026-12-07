/*
 * Document   : Empresas
 * Created on : 23/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.empresa;

import jakarta.servlet.ServletContext;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;

/**
 * Empresas (tb_empresa) y la empresa de cada proyecto (tb_proyectos.F_IdEmp, script 10_empresa_por_proyecto.sql).
 * Da la ruta del logo que se manda a los reportes Jasper en el parámetro {@link #PARAMETRO}:
 * <ul>
 * <li>remisión → proyecto de tb_factura (F_ClaDoc)</li>
 * <li>marbete de compra o de cajas → proyecto de tb_compra (F_ClaDoc)</li>
 * <li>marbete manual → proyecto elegido</li>
 * </ul>
 * Si el proyecto no tiene empresa, la empresa no está activa, su logo no existe o falta la columna F_IdEmp, se usa el
 * logo de siempre ({@link #LOGO_BASE}); un logo nunca hace fallar la impresión.
 */
public final class Empresas {

    /** Parámetro de los .jrxml de remisiones y marbetes con la ruta del logo. */
    public static final String PARAMETRO = "LogoEmpresa";
    /** Logo de siempre (Medalfa), dentro de la aplicación. */
    public static final String LOGO_BASE = "/reportes/image/LogoMedalfa.png";

    private static final Logger LOG = Logger.getLogger(Empresas.class.getName());

    /** logoGobierno: tb_empresa.F_logo_gobierno (script 12); "" si no tiene o falta la columna. */
    public record Empresa(int id, String clave, String nombre, String rfc, String logo, boolean activa, String logoGobierno) {
    }

    /** Carpetas de logos de gobierno: imagenes/Gobierno_* (una por estado). */
    public static final String PREFIJO_GOBIERNO = "Gobierno";

    private Empresas() {
    }

    /** ¿Ya se aplicó el script 12 (columna tb_empresa.F_logo_gobierno)? */
    public static boolean conLogoGobierno(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
                + "AND TABLE_NAME = 'tb_empresa' AND COLUMN_NAME = 'F_logo_gobierno'"); ResultSet rs = ps.executeQuery()) {
            return rs.next();
        }
    }

    public static List<Empresa> lista(Connection c) throws SQLException {
        List<Empresa> r = new ArrayList<>();
        String gob = conLogoGobierno(c) ? "F_logo_gobierno" : "NULL";
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT F_IdEmp, F_Clave, F_Empresa, F_RFC, F_logo_empresa, F_activo, " + gob + " FROM tb_empresa ORDER BY F_Empresa");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                r.add(new Empresa(rs.getInt(1), texto(rs.getString(2)), texto(rs.getString(3)), texto(rs.getString(4)),
                        texto(rs.getString(5)), rs.getInt(6) == 1, texto(rs.getString(7))));
            }
        }
        return r;
    }

    /**
     * Logos de gobierno disponibles: imágenes legibles dentro de imagenes/Gobierno_* (por ejemplo
     * imagenes/Gobierno_edomex/edomex.png). Rutas web relativas a la aplicación, ordenadas.
     */
    public static List<String> logosGobierno(ServletContext ctx) {
        List<String> r = new ArrayList<>();
        String raiz = ctx.getRealPath("/imagenes");
        File[] carpetas = raiz == null ? null : new File(raiz).listFiles(f -> f.isDirectory() && f.getName().startsWith(PREFIJO_GOBIERNO));
        if (carpetas == null) {
            return r;
        }
        java.util.Arrays.sort(carpetas);
        for (File d : carpetas) {
            File[] imgs = d.listFiles(f -> f.isFile() && f.getName().toLowerCase().matches(".*\\.(png|jpe?g|gif)$"));
            if (imgs == null) {
                continue;
            }
            java.util.Arrays.sort(imgs);
            for (File f : imgs) {
                if (legible(f)) {
                    r.add("imagenes/" + d.getName() + "/" + f.getName());
                }
            }
        }
        return r;
    }

    /**
     * Logos de empresa disponibles para elegir: imágenes legibles (PNG, JPG o GIF que Java pueda leer) dentro de cada
     * carpeta de imagenes/ que no sea de gobierno (imagenes/Gobierno_*). Rutas web relativas a la aplicación, ordenadas.
     * Una imagen con extensión .jpg pero que en realidad es AVIF o WEBP no aparece (no es legible), así se evita
     * elegir un logo que luego no saldría en remisiones ni marbetes.
     */
    public static List<String> logosEmpresa(ServletContext ctx) {
        List<String> r = new ArrayList<>();
        String raiz = ctx.getRealPath("/imagenes");
        File[] carpetas = raiz == null ? null
                : new File(raiz).listFiles(f -> f.isDirectory() && !f.getName().startsWith(PREFIJO_GOBIERNO));
        if (carpetas == null) {
            return r;
        }
        java.util.Arrays.sort(carpetas);
        for (File d : carpetas) {
            File[] imgs = d.listFiles(f -> f.isFile() && f.getName().toLowerCase().matches(".*\\.(png|jpe?g|gif)$"));
            if (imgs == null) {
                continue;
            }
            java.util.Arrays.sort(imgs);
            for (File f : imgs) {
                if (legible(f)) {
                    r.add("imagenes/" + d.getName() + "/" + f.getName());
                }
            }
        }
        return r;
    }

    /** Ruta del logo para la remisión (folio F_ClaDoc de tb_factura). */
    public static String logoRemision(ServletContext ctx, Object folio) {
        return logo(ctx, "SELECT F_Proyecto FROM tb_factura WHERE F_ClaDoc = ? LIMIT 1", folio);
    }

    /** Ruta del logo para los marbetes de una compra (folio F_ClaDoc de tb_compra). */
    public static String logoCompra(ServletContext ctx, Object folio) {
        return logo(ctx, "SELECT F_Proyecto FROM tb_compra WHERE F_ClaDoc = ? LIMIT 1", folio);
    }

    /** Ruta del logo para un proyecto. */
    public static String logoProyecto(ServletContext ctx, Object proyecto) {
        return logo(ctx, "SELECT ?", proyecto);
    }

    /**
     * Ruta absoluta (en disco) de un logo de tb_empresa.F_logo_empresa ("imagenes/..."), o null si no es una imagen de la
     * aplicación que exista. Solo se aceptan rutas dentro de /imagenes sin "..".
     */
    public static String rutaLogo(ServletContext ctx, String logo) {
        if (logo == null || logo.isBlank()) {
            return null;
        }
        String l = logo.trim().replace('\\', '/');
        if (l.startsWith("/")) {
            l = l.substring(1);
        }
        if (!l.toLowerCase().startsWith("imagenes/") || l.contains("..") || !l.toLowerCase().matches(".*\\.(png|jpe?g|gif)$")) {
            return null;
        }
        String real = ctx.getRealPath("/" + l);
        return real != null && legible(new File(real)) ? real : null;
    }

    /** Por qué un logo no se puede usar ("" si sí se puede): no existe, ruta fuera de /imagenes o formato que Java no lee. */
    public static String motivoLogo(ServletContext ctx, String logo) {
        if (logo == null || logo.isBlank()) {
            return "Sin logo.";
        }
        String l = logo.trim().replace('\\', '/').replaceFirst("^/", "");
        if (!l.toLowerCase().startsWith("imagenes/") || l.contains("..") || !l.toLowerCase().matches(".*\\.(png|jpe?g|gif)$")) {
            return "La ruta debe estar dentro de imagenes/ y ser PNG, JPG o GIF.";
        }
        String real = ctx.getRealPath("/" + l);
        if (real == null || !new File(real).isFile()) {
            return "No existe el archivo " + l + ".";
        }
        return legible(new File(real)) ? "" : "El archivo " + l + " no es una imagen PNG, JPG o GIF válida (por ejemplo, un AVIF o WEBP con extensión .jpg).";
    }

    /** Cache de imágenes legibles por ruta y fecha de modificación (ImageIO es lo que usa Jasper). */
    private static final java.util.Map<String, Boolean> LEGIBLES = new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean legible(File f) {
        if (!f.isFile()) {
            return false;
        }
        return LEGIBLES.computeIfAbsent(f.getAbsolutePath() + "|" + f.lastModified() + "|" + f.length(), k -> {
            try {
                return javax.imageio.ImageIO.read(f) != null;
            } catch (java.io.IOException | RuntimeException e) {
                return false;
            }
        });
    }

    /** Logo de Medalfa para la barra superior (ruta web, sin contexto). */
    public static final String LOGO_BARRA_BASE = "imagenes/mdf/LogoMedalfa.png";
    /** Sube cada vez que cambia la empresa de un proyecto: las sesiones vuelven a leer su logo de la barra. */
    private static final java.util.concurrent.atomic.AtomicInteger VERSION = new java.util.concurrent.atomic.AtomicInteger();
    private static final String SESION_BARRA = "sialss.empresa.barra";

    /** ruta: imagen (web); nombre: empresa ("Medalfa" si no tiene); proyecto: nombre del proyecto del usuario. */
    public record LogoBarra(String ruta, String nombre, String proyecto) implements java.io.Serializable {
    }

    private record CacheBarra(int proyecto, int version, LogoBarra logo) implements java.io.Serializable {
    }

    /** Avisar que cambió la empresa de algún proyecto (SeleccionEmpresaServlet). */
    public static void cambio() {
        VERSION.incrementAndGet();
    }

    /**
     * Logo de la barra superior para la sesión: el de la empresa del proyecto con el que trabaja el usuario
     * (Parámetro Facturación, {@link mx.medalfa.sialss.config.ProyectoUsuario}); si no tiene empresa o su logo no sirve,
     * el de Medalfa. Ruta web relativa al contexto (con %20 en los espacios). Se guarda en la sesión.
     */
    public static LogoBarra logoBarra(jakarta.servlet.http.HttpSession s) {
        LogoBarra base = new LogoBarra(LOGO_BARRA_BASE, "Medalfa", "");
        if (s == null || s.getAttribute("nombre") == null) {
            return base;
        }
        int proyecto = mx.medalfa.sialss.config.ProyectoUsuario.deSesion(s);
        Object c = s.getAttribute(SESION_BARRA);
        if (c instanceof CacheBarra cb && cb.proyecto() == proyecto && cb.version() == VERSION.get()) {
            return cb.logo();
        }
        LogoBarra r = base;
        try (Connection con = BaseDatos.GENERAL.conexion()) {
            boolean columna;
            try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
                    + "AND TABLE_NAME = 'tb_proyectos' AND COLUMN_NAME = 'F_IdEmp'"); ResultSet rs = ps.executeQuery()) {
                columna = rs.next();
            }
            String sql = columna
                    ? "SELECT P.F_DesProy, E.F_logo_empresa, E.F_Empresa FROM tb_proyectos P "
                      + "LEFT JOIN tb_empresa E ON E.F_IdEmp = P.F_IdEmp AND E.F_activo = 1 WHERE P.F_Id = ?"
                    : "SELECT F_DesProy, NULL, NULL FROM tb_proyectos WHERE F_Id = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, proyecto);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String nombreProyecto = texto(rs.getString(1));
                        r = new LogoBarra(LOGO_BARRA_BASE, "Medalfa", nombreProyecto);
                        if (rutaLogo(s.getServletContext(), rs.getString(2)) != null) {
                            String web = rs.getString(2).trim().replace('\\', '/').replaceFirst("^/", "").replace(" ", "%20");
                            r = new LogoBarra(web, texto(rs.getString(3)), nombreProyecto);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.FINE, "Logo de la barra", e);
        }
        s.setAttribute(SESION_BARRA, new CacheBarra(proyecto, VERSION.get(), r));
        return r;
    }

    private static String logo(ServletContext ctx, String sqlProyecto, Object valor) {
        String base = ctx.getRealPath(LOGO_BASE);
        if (valor == null || String.valueOf(valor).isBlank()) {
            return base;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            String proyecto = null;
            try (PreparedStatement ps = c.prepareStatement(sqlProyecto)) {
                ps.setString(1, String.valueOf(valor).trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        proyecto = rs.getString(1);
                    }
                }
            }
            if (proyecto == null) {
                return base;
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT E.F_logo_empresa FROM tb_proyectos P "
                    + "INNER JOIN tb_empresa E ON E.F_IdEmp = P.F_IdEmp AND E.F_activo = 1 WHERE P.F_Id = ?")) {
                ps.setString(1, proyecto);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String logo = rs.getString(1);
                        String ruta = rutaLogo(ctx, logo);
                        if (ruta != null) {
                            return ruta;
                        }
                        LOG.warning(() -> "Logo de empresa no encontrado en la aplicación: " + logo);
                    }
                }
            }
        } catch (SQLException e) {
            // Sin la columna F_IdEmp (script 10 sin aplicar) o sin tb_empresa: logo de siempre.
            LOG.log(Level.FINE, "Logo de empresa", e);
        }
        return base;
    }

    private static String texto(String s) {
        return s == null ? "" : s.trim();
    }
}

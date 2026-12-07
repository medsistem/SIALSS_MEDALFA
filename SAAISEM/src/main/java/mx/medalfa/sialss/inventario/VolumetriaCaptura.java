/*
 * Document   : VolumetriaCaptura
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import com.medalfa.saa.model.Volumetria;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.Set;
import java.util.function.Function;

/**
 * Volumetría opcional de la entrada manual y automática (jspf/volumetriaCaptura.jspf → tabla volumetria).
 * Solo se lee si llega {@code conVolumetria=1}; cada dato es opcional (vacío = null) y si todos vienen vacíos no se
 * registra nada. Un número negativo o que no es número se rechaza con un mensaje para el usuario.
 */
public final class VolumetriaCaptura {

    static final Set<String> UNIDADES_PESO = Set.of("kgr", "gr", "t");
    static final Set<String> UNIDADES_MEDIDA = Set.of("cm", "mm", "m");
    static final String[] NIVELES = {"Pieza", "Caja", "Concentrada", "Tarima"};

    private VolumetriaCaptura() {
    }

    /** Volumetría capturada, o null si no se marcó o no se llenó ningún dato. */
    public static Volumetria leer(Function<String, String> parametro) {
        if (!"1".equals(parametro.apply("conVolumetria"))) {
            return null;
        }
        Volumetria v = new Volumetria();
        boolean hay = false;
        for (String n : NIVELES) {
            Double peso = numero(parametro, "peso" + n);
            Double alto = numero(parametro, "alto" + n);
            Double ancho = numero(parametro, "ancho" + n);
            Double largo = numero(parametro, "largo" + n);
            String up = unidad(parametro.apply("unidadPeso" + n), UNIDADES_PESO, "kgr");
            String um = unidad(parametro.apply("unidadVol" + n), UNIDADES_MEDIDA, "cm");
            hay |= peso != null || alto != null || ancho != null || largo != null;
            switch (n) {
                case "Pieza" -> {
                    v.setPesoPieza(peso); v.setUnidadPesoPieza(peso == null ? null : up);
                    v.setAltoPieza(alto); v.setAnchoPieza(ancho); v.setLargoPieza(largo);
                    v.setUnidadVolPieza(alto == null && ancho == null && largo == null ? null : um);
                }
                case "Caja" -> {
                    v.setPesoCaja(peso); v.setUnidadPesoCaja(peso == null ? null : up);
                    v.setAltoCaja(alto); v.setAnchoCaja(ancho); v.setLargoCaja(largo);
                    v.setUnidadVolCaja(alto == null && ancho == null && largo == null ? null : um);
                }
                case "Concentrada" -> {
                    v.setPesoConcentrada(peso); v.setUnidadPesoConcentrada(peso == null ? null : up);
                    v.setAltoConcentrada(alto); v.setAnchoConcentrada(ancho); v.setLargoConcentrada(largo);
                    v.setUnidadVolConcentrada(alto == null && ancho == null && largo == null ? null : um);
                }
                default -> {
                    v.setPesoTarima(peso); v.setUnidadPesoTarima(peso == null ? null : up);
                    v.setAltoTarima(alto); v.setAnchoTarima(ancho); v.setLargoTarima(largo);
                    v.setUnidadVolTarima(alto == null && ancho == null && largo == null ? null : um);
                }
            }
        }
        return hay ? v : null;
    }

    public static Volumetria leer(HttpServletRequest req) {
        return leer(req::getParameter);
    }

    static Double numero(Function<String, String> parametro, String nombre) {
        String t = parametro.apply(nombre);
        if (t == null || t.isBlank()) {
            return null;
        }
        double d;
        try {
            d = Double.parseDouble(t.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Volumetría: \"" + t.trim() + "\" no es un número válido.");
        }
        if (d < 0 || Double.isNaN(d) || Double.isInfinite(d) || d > 1_000_000) {
            throw new IllegalArgumentException("Volumetría: los pesos y medidas deben ser de 0 a 1,000,000.");
        }
        return d;
    }

    static String unidad(String valor, Set<String> permitidas, String porDefecto) {
        return valor != null && permitidas.contains(valor) ? valor : porDefecto;
    }

    /** Guarda la volumetría de la clave y lote que entra; devuelve su id (tb_compratemp.F_IdVolumetria). */
    public static int guardar(Connection c, Volumetria v, Integer proyecto, Integer proveedor, String clave, String lote)
            throws SQLException {
        String sql = "INSERT INTO volumetria (proyecto, claProvee, claPro, claLot, pesoPieza, unidadPesoPieza, pesoCaja, "
                + "unidadPesoCaja, pesoConcentrada, unidadPesoConcentrada, pesoTarima, unidadPesoTarima, altoPieza, anchoPieza, "
                + "largoPieza, unidadVolPieza, altoCaja, anchoCaja, largoCaja, unidadVolCaja, altoConcentrada, anchoConcentrada, "
                + "largoConcentrada, unidadVolConcentrada, altoTarima, anchoTarima, largoTarima, unidadVolTarima) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            Object[] p = {proyecto, proveedor, clave, lote, v.getPesoPieza(), v.getUnidadPesoPieza(), v.getPesoCaja(),
                v.getUnidadPesoCaja(), v.getPesoConcentrada(), v.getUnidadPesoConcentrada(), v.getPesoTarima(),
                v.getUnidadPesoTarima(), v.getAltoPieza(), v.getAnchoPieza(), v.getLargoPieza(), v.getUnidadVolPieza(),
                v.getAltoCaja(), v.getAnchoCaja(), v.getLargoCaja(), v.getUnidadVolCaja(), v.getAltoConcentrada(),
                v.getAnchoConcentrada(), v.getLargoConcentrada(), v.getUnidadVolConcentrada(), v.getAltoTarima(),
                v.getAnchoTarima(), v.getLargoTarima(), v.getUnidadVolTarima()};
            for (int i = 0; i < p.length; i++) {
                if (p[i] == null) {
                    ps.setNull(i + 1, Types.NULL);
                } else {
                    ps.setObject(i + 1, p[i]);
                }
            }
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Entero o null (para proyecto y proveedor, que llegan como texto). */
    public static Integer entero(String t) {
        try {
            return t == null || t.isBlank() ? null : Integer.valueOf(t.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

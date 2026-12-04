package mx.medalfa.sialss.inventario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Registro sanitario opcional de la Entrada manual y automática (jspf/registroSanitarioCaptura.jspf →
 * tb_registro_sanitario, tb_registro_medicamento y tb_registro_sanitario_compra; despliegue/registro_sanitario.sql).
 * Solo se lee si llega {@code conRegistroSanitario=1}; cada dato es opcional y si todos vienen vacíos no se guarda nada.
 * Si el número de registro ya existe se reutiliza y solo se llenan los datos que tenía vacíos (los que ya tenía no
 * se cambian).
 */
public final class RegistroSanitarioCaptura {

    /** Parámetro del formulario → [columna, largo máximo, nombre para el usuario]. */
    static final Map<String, Object[]> CAMPOS = new LinkedHashMap<>();

    static {
        CAMPOS.put("rsNumero", new Object[]{"F_RegSanitario", 45, "Número de registro sanitario"});
        CAMPOS.put("rsDenDistintiva", new Object[]{"F_DenDistintiva", 150, "Denominación distintiva"});
        CAMPOS.put("rsDenGenerica", new Object[]{"F_DenGenerica", 150, "Denominación genérica"});
        CAMPOS.put("rsComplemento", new Object[]{"F_Complemento", 255, "Complemento"});
        CAMPOS.put("rsPrincipio", new Object[]{"F_PrincipioActivo", 45, "Principio activo"});
        CAMPOS.put("rsFabricante", new Object[]{"F_Fabricante", 150, "Fabricante del medicamento"});
        CAMPOS.put("rsTipo", new Object[]{"F_TipoMedicamento", 60, "Tipo de medicamento"});
        CAMPOS.put("rsTitular", new Object[]{"F_Titular", 150, "Titular del registro sanitario"});
    }

    private RegistroSanitarioCaptura() {
    }

    /** Datos capturados (columna → valor, sin vacíos), o null si no se marcó o no se llenó nada. */
    public static Map<String, String> leer(Function<String, String> parametro) {
        if (!"1".equals(parametro.apply("conRegistroSanitario"))) {
            return null;
        }
        Map<String, String> datos = new LinkedHashMap<>();
        for (Map.Entry<String, Object[]> e : CAMPOS.entrySet()) {
            String v = parametro.apply(e.getKey());
            if (v == null) {
                continue;
            }
            v = v.trim().replaceAll("\\s+", " ");
            if (v.isEmpty()) {
                continue;
            }
            int max = (Integer) e.getValue()[1];
            if (v.length() > max) {
                throw new IllegalArgumentException("Registro sanitario: " + e.getValue()[2] + " admite hasta " + max
                        + " caracteres.");
            }
            if (v.chars().anyMatch(ch -> ch < 32)) {
                throw new IllegalArgumentException("Registro sanitario: " + e.getValue()[2] + " tiene caracteres no válidos.");
            }
            datos.put((String) e.getValue()[0], v);
        }
        return datos.isEmpty() ? null : datos;
    }

    /**
     * Guarda el registro (o reutiliza el que tiene el mismo número, llenando solo sus datos vacíos) y lo liga con la
     * clave y marca en tb_registro_medicamento si no estaba. Devuelve F_RegId.
     */
    public static int guardar(Connection c, Map<String, String> datos, String clave, Integer marca) throws SQLException {
        Integer id = null;
        String numero = datos.get("F_RegSanitario");
        if (numero != null) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT F_RegId FROM tb_registro_sanitario WHERE F_RegSanitario = ? ORDER BY F_RegId LIMIT 1")) {
                ps.setString(1, numero);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        id = rs.getInt(1);
                    }
                }
            }
        }
        if (id == null) {
            StringBuilder col = new StringBuilder("F_Estatus");
            StringBuilder val = new StringBuilder("1");
            for (String k : datos.keySet()) {
                col.append(", ").append(k);
                val.append(", ?");
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_registro_sanitario (" + col + ") VALUES (" + val + ")",
                    Statement.RETURN_GENERATED_KEYS)) {
                int i = 1;
                for (String v : datos.values()) {
                    ps.setString(i++, v);
                }
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    rs.next();
                    id = rs.getInt(1);
                }
            }
        } else {
            // Ya existía: solo se llenan los datos que estaban vacíos; los que ya tenía se omiten.
            StringBuilder set = new StringBuilder();
            for (String k : datos.keySet()) {
                if (!k.equals("F_RegSanitario")) {
                    set.append(set.length() == 0 ? "" : ", ").append(k).append(" = IF(").append(k).append(" IS NULL OR ")
                            .append(k).append(" = '', ?, ").append(k).append(")");
                }
            }
            if (set.length() > 0) {
                try (PreparedStatement ps = c.prepareStatement("UPDATE tb_registro_sanitario SET " + set + " WHERE F_RegId = ?")) {
                    int i = 1;
                    for (Map.Entry<String, String> e : datos.entrySet()) {
                        if (!e.getKey().equals("F_RegSanitario")) {
                            ps.setString(i++, e.getValue());
                        }
                    }
                    ps.setInt(i, id);
                    ps.executeUpdate();
                }
            }
        }
        if (clave != null && !clave.isBlank()) {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_registro_medicamento (F_RegId, F_Marca, F_MedId) "
                    + "SELECT ?, ?, ? FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM tb_registro_medicamento WHERE F_RegId = ? "
                    + "AND F_MedId = ? AND F_Marca <=> ?) AND EXISTS (SELECT 1 FROM tb_medica WHERE F_ClaPro = ?) "
                    + "AND (? IS NULL OR EXISTS (SELECT 1 FROM tb_marca WHERE F_ClaMar = ?))")) {
                ps.setInt(1, id);
                entero(ps, 2, marca);
                ps.setString(3, clave);
                ps.setInt(4, id);
                ps.setString(5, clave);
                entero(ps, 6, marca);
                ps.setString(7, clave);
                entero(ps, 8, marca);
                entero(ps, 9, marca);
                ps.executeUpdate();
            }
        }
        return id;
    }

    /** Liga el registro con la entrada recién capturada (tb_compratemp.F_IdCom y OC, remisión, clave y lote). */
    public static void vincular(Connection c, int idRegistro, Integer idCom, String oc, String remision, String clave,
            String lote, Integer marca, Integer proveedor, String usuario) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_registro_sanitario_compra (F_RegId, F_IdCom, F_OrdCom, "
                + "F_FolRemi, F_ClaPro, F_Lote, F_Marca, F_Provee, F_Usuario) VALUES (?,?,?,?,?,?,?,?,?)")) {
            ps.setInt(1, idRegistro);
            entero(ps, 2, idCom);
            ps.setString(3, oc);
            ps.setString(4, remision);
            ps.setString(5, clave);
            ps.setString(6, lote);
            entero(ps, 7, marca);
            entero(ps, 8, proveedor);
            ps.setString(9, usuario);
            ps.executeUpdate();
        }
    }

    /** Último F_IdCom insertado en esta conexión (la misma que usó el INSERT de tb_compratemp). */
    public static Integer ultimoId(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT LAST_INSERT_ID()")) {
            return rs.next() && rs.getInt(1) > 0 ? rs.getInt(1) : null;
        }
    }

    private static void entero(PreparedStatement ps, int i, Integer v) throws SQLException {
        if (v == null) {
            ps.setNull(i, Types.INTEGER);
        } else {
            ps.setInt(i, v);
        }
    }
}

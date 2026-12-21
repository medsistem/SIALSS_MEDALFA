/*
 * Document   : UsuariosFijosTest
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.config;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Los permisos especiales van en tb_permiso_usuario (PermisosUsuario), no en listas de usuarios escritas en el código. */
class UsuariosFijosTest {

    /** usua.equals("oscar"), Usuario.equals("Francisco"), username.equals("carolina")... */
    private static final Pattern USUARIO_FIJO = Pattern.compile(
            "\\b(usua|usuario|Usuario|username|usu|user)\\)?\\.equals(IgnoreCase)?\\(\"[A-Za-z][A-Za-z0-9._]{2,}\"\\)");

    @Test
    void noQuedanUsuariosEscritosEnElCodigo() throws IOException {
        List<String> encontrados = new ArrayList<>();
        try (Stream<Path> archivos = Files.walk(Path.of("src/main"))) {
            for (Path p : (Iterable<Path>) archivos::iterator) {
                String nombre = p.toString();
                if (!(nombre.endsWith(".java") || nombre.endsWith(".jsp") || nombre.endsWith(".jspf"))
                        || nombre.contains("RespaldoSIALSS")) {
                    continue;
                }
                // ISO-8859-1 lee cualquier archivo (hay JSP que no están en UTF-8); el patrón solo usa ASCII.
                List<String> lineas = Files.readAllLines(p, StandardCharsets.ISO_8859_1);
                for (int i = 0; i < lineas.size(); i++) {
                    String linea = lineas.get(i).trim();
                    Matcher m = USUARIO_FIJO.matcher(linea);
                    if (m.find() && !linea.startsWith("//") && !linea.substring(0, m.start()).contains("//")) {
                        encontrados.add(nombre + ":" + (i + 1) + " " + linea);
                    }
                }
            }
        }
        assertTrue(encontrados.isEmpty(), "Usuarios escritos en el código:\n" + String.join("\n", encontrados));
    }

    @ParameterizedTest
    @ValueSource(strings = {PermisosUsuario.DEVO_CANCELACION, PermisosUsuario.MODFOLIO_CANCELACION,
        PermisosUsuario.DEVO_FACTURAS, PermisosUsuario.DEVOLUCION_GLOBAL, PermisosUsuario.OC_ABRIR_CLAVE,
        PermisosUsuario.UBICA_CONSULTA_CH})
    void cadaPermisoEstaEnElScriptYEnSuReversa(String permiso) throws IOException {
        String alta = Files.readString(Path.of("despliegue/permisos_usuarios_fijos.sql"));
        String reversa = Files.readString(Path.of("despliegue/permisos_usuarios_fijos_reversa.sql"));
        assertTrue(alta.contains("('" + permiso + "', '"), "Falta en tb_permiso: " + permiso);
        assertTrue(alta.contains("'" + permiso + "'\n") || alta.contains("'" + permiso + "' ") || alta.contains("'" + permiso + "')"),
                "Faltan usuarios: " + permiso);
        assertTrue(reversa.contains("'" + permiso + "'"), "Falta en la reversa: " + permiso);
    }
}

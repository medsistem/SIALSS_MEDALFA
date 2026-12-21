/*
 * Document   : EditaPasswordTest
 * Created on : 17/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package Password;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import mx.medalfa.sialss.seguridad.PoliticaSesion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Permisos de EditaPassword, sin base de datos: las peticiones de aquí se rechazan antes de abrir la conexión, y la
 * regla por perfil se prueba directo en {@link EditaPassword#permitido}. El recorrido completo se prueba por HTTP.
 */
@DisplayName("EditaPassword: quién puede modificar a quién")
class EditaPasswordTest {

    private static final String PROPIO = "7";

    private static HttpSession sesion(String acceso, String perfil) {
        return proxy(HttpSession.class, Map.of(PoliticaSesion.ACCESO, acceso, PoliticaSesion.PERFIL, perfil, "IdUsu", PROPIO));
    }

    /** Responde getAttribute / getParameter / getSession / getMethod con el mapa; lo demás no se espera. */
    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> tipo, Map<String, Object> datos) {
        return (T) Proxy.newProxyInstance(EditaPasswordTest.class.getClassLoader(), new Class<?>[]{tipo},
                (p, metodo, args) -> switch (metodo.getName()) {
                    case "getAttribute", "getParameter" -> datos.get((String) args[0]);
                    case "getSession" -> datos.get("sesion");
                    case "getMethod" -> datos.get("metodo");
                    default -> throw new UnsupportedOperationException(metodo.getName());
                });
    }

    /** Código con el que responde el servlet. */
    private static int estado(String metodo, String accion, HttpSession sesion, String id) throws Exception {
        Map<String, Object> datos = new HashMap<>(Map.of("metodo", metodo, "Usuarios", "otro", "Correo", "a@b.com",
                "pswd", "Nueva123", "estatus", "S", "Area", "1"));
        datos.put("sesion", sesion);
        datos.put("action", accion);
        datos.put("Id", id);
        int[] codigo = {200};
        HttpServletResponse respuesta = (HttpServletResponse) Proxy.newProxyInstance(
                EditaPasswordTest.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class}, (p, m, args) -> {
                    switch (m.getName()) {
                        case "setContentType" -> { }
                        case "sendError" -> codigo[0] = (Integer) args[0];
                        default -> throw new UnsupportedOperationException(m.getName());
                    }
                    return null;
                });
        HttpServletRequest peticion = proxy(HttpServletRequest.class, datos);
        if (metodo.equals("POST")) {
            new EditaPassword().doPost(peticion, respuesta);
        } else {
            new EditaPassword().doGet(peticion, respuesta);
        }
        return codigo[0];
    }

    @ParameterizedTest(name = "GET {0}: 405, también al superusuario y en su propio usuario")
    @ValueSource(strings = {"Actualizar", "ModificaSts", "ModificaArea"})
    void porGet(String accion) throws Exception {
        assertEquals(405, estado("GET", accion, sesion("ALMACEN", "100"), "9"));
        assertEquals(405, estado("GET", accion, sesion("ALMACEN", "2"), PROPIO));
        assertEquals(405, estado("HEAD", accion, sesion("ALMACEN", "100"), "9"));
    }

    @ParameterizedTest(name = "{0} con perfil {2} de {1} sobre el usuario {3}: 403")
    @CsvSource({"Actualizar, ALMACEN, 2, 9", "ModificaSts, ALMACEN, 2, 9", "ModificaArea, ALMACEN, 2, 9",
        "ModificaSts, ALMACEN, 2, 7", "ModificaArea, ALMACEN, 2, 7", "Actualizar, COMPRAS, 1, 9",
        "Actualizar, AUDITORIA, 100, 9", "Actualizar, ALMACEN, 2, 7abc", "Actualizar, ALMACEN, 2, "})
    void usuarioComun(String accion, String acceso, String perfil, String id) throws Exception {
        assertEquals(403, estado("POST", accion, sesion(acceso, perfil), id));
    }

    @Test
    void sinSesion() throws Exception {
        assertEquals(403, estado("POST", "Actualizar", null, "9"));
    }

    @ParameterizedTest(name = "Id «{0}»: 400")
    @ValueSource(strings = {"9abc", "", "-1", "1 OR 1=1", "99999999999"})
    void idNoNumerico(String id) throws Exception {
        assertEquals(400, estado("POST", "Actualizar", sesion("ALMACEN", "5"), id));
        assertEquals(400, estado("POST", "ModificaSts", sesion("ALMACEN", "5"), id));
    }

    @ParameterizedTest(name = "{0}: perfil {2} de {1} al usuario {3} con perfil {4} = {5}")
    @CsvSource({
        "Actualizar, ALMACEN, 5, 9, 100, false", "Actualizar, ALMACEN, 5, 9, 1, false", "Actualizar, ALMACEN, 5, 9, 2, true",
        "ModificaSts, ALMACEN, 5, 9, 100, false", "ModificaSts, ALMACEN, 5, 9, 1, false", "ModificaSts, ALMACEN, 5, 9, 2, true",
        "ModificaArea, ALMACEN, 5, 9, 100, false", "ModificaArea, ALMACEN, 5, 9, 1, false", "ModificaArea, ALMACEN, 5, 9, 2, true",
        "Actualizar, ALMACEN, 1, 9, 1, false", "Actualizar, ALMACEN, 1, 9, 100, false", "Actualizar, ALMACEN, 1, 9, 5, true",
        "Actualizar, ALMACEN, 100, 9, 100, true", "ModificaSts, ALMACEN, 100, 9, 1, true",
        // La propia contraseña siempre; el propio estatus o área, no.
        "Actualizar, ALMACEN, 1, 7, 1, true", "Actualizar, ALMACEN, 2, 7, 2, true", "Actualizar, COMPRAS, 13, 7, 13, true",
        "ModificaSts, ALMACEN, 1, 7, 1, false", "ModificaArea, ALMACEN, 2, 7, 2, false",
        "Actualizar, ALMACEN, 2, 9, 2, false", "Actualizar, ALMACEN, 5, 9, , false"})
    void permitido(String accion, String acceso, String perfil, String id, String perfilDestino, boolean esperado) {
        assertEquals(esperado, EditaPassword.permitido(sesion(acceso, perfil), accion, id, perfilDestino));
    }

    @ParameterizedTest(name = "{0} solo por POST = {1}")
    @CsvSource({"ActualizarPass, true", "ActualizarPassCompras, true", "Actualizar, true", "ModificaSts, true",
        "ModificaArea, true", "Modifica, false", "'', false"})
    void accionesQueGuardanSoloPorPost(String accion, boolean esperado) {
        assertEquals(esperado, EditaPassword.soloPost(accion));
    }

    @Test
    @DisplayName("Fecha de cambio: hoy si es la propia, nula si la puso un administrador")
    void fechaDeCambio() {
        assertEquals("IF(?, CURDATE(), NULL)", PoliticaSesion.FEC_MOD_SQL);
        assertEquals(true, PoliticaSesion.contrasenaCaducada(null));
    }
}

/*
 * Document   : ModificacionPassTest
 * Created on : 17/12/2026
 * Author     : sistemas_cedis
 * Updated on : 17/12/2026
 */
package servlets;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import mx.medalfa.sialss.seguridad.Acceso;
import mx.medalfa.sialss.seguridad.PoliticaSesion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Permisos de ModificacionPass. No usa la base: todo se rechaza antes de abrir la conexión (si el servlet llegara a
 * pedirla, la prueba falla porque aquí no hay configuración).
 */
@DisplayName("ModificacionPass: solo administradores y solo por POST")
class ModificacionPassTest {

    private static HttpSession sesion(String acceso, String perfil) {
        Map<String, Object> atributos = new HashMap<>();
        atributos.put(PoliticaSesion.ACCESO, acceso);
        atributos.put(PoliticaSesion.PERFIL, perfil);
        return proxy(HttpSession.class, atributos);
    }

    /** Responde getAttribute / getParameter / getSession con el mapa; lo demás no se espera. */
    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> tipo, Map<String, Object> datos) {
        return (T) Proxy.newProxyInstance(ModificacionPassTest.class.getClassLoader(), new Class<?>[]{tipo},
                (p, metodo, args) -> switch (metodo.getName()) {
                    case "getAttribute", "getParameter" -> datos.get((String) args[0]);
                    case "getParameterValues" -> new String[]{(String) datos.get((String) args[0])};
                    case "getParameterNames" -> Collections.enumeration(datos.keySet().stream().filter(k -> !k.equals("sesion")).toList());
                    case "getSession" -> datos.get("sesion");
                    case "setCharacterEncoding" -> null;
                    default -> throw new UnsupportedOperationException(metodo.getName());
                });
    }

    /** Código con el que responde el servlet. */
    private static int estado(String metodo, String accion, HttpSession sesion, String... extra) throws Exception {
        Map<String, Object> datos = new HashMap<>();
        datos.put("sesion", sesion);
        if (accion != null) {
            datos.put("action", accion);
        }
        for (int i = 0; i < extra.length; i += 2) {
            datos.put(extra[i], extra[i + 1]);
        }
        int[] codigo = {200};
        HttpServletResponse respuesta = (HttpServletResponse) Proxy.newProxyInstance(
                ModificacionPassTest.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class}, (p, m, args) -> {
                    if (m.getName().equals("sendError")) {
                        codigo[0] = (Integer) args[0];
                        return null;
                    }
                    throw new UnsupportedOperationException(m.getName());
                });
        HttpServletRequest peticion = proxy(HttpServletRequest.class, datos);
        if (metodo.equals("GET")) {
            new ModificacionPass().doGet(peticion, respuesta);
        } else {
            new ModificacionPass().doPost(peticion, respuesta);
        }
        return codigo[0];
    }

    @ParameterizedTest(name = "{0} con perfil {2} de {1}: 403")
    @CsvSource({"Actualizar, ALMACEN, 2", "Buscar, ALMACEN, 2", "AltaUsuario, ALMACEN, 2", "Actualizar, ALMACEN, 17",
        "Actualizar, COMPRAS, 1", "Buscar, COMPRAS, 13", "Actualizar, AUDITORIA, 100", "Otra, ALMACEN, 2"})
    void sinPermiso(String accion, String acceso, String perfil) throws Exception {
        assertEquals(403, estado("POST", accion, sesion(acceso, perfil), "Id", "1", "Usu", "sistemas", "usuario", "1",
                "Correo", "a@b.com", "pswd", "Nueva123"));
    }

    @Test
    void sinSesion() throws Exception {
        assertEquals(403, estado("POST", "Actualizar", null));
    }

    @ParameterizedTest(name = "GET {0}: 405, también al administrador")
    @ValueSource(strings = {"Actualizar", "Buscar", "AltaUsuario"})
    void porGet(String accion) throws Exception {
        assertEquals(405, estado("GET", accion, sesion("ALMACEN", "100")));
    }

    @Test
    void administradorConDatosMalos() throws Exception {
        HttpSession admin = sesion("ALMACEN", "5");
        assertEquals(400, estado("POST", null, admin));
        assertEquals(400, estado("POST", "Borrar", admin));
        assertEquals(400, estado("POST", "Buscar", admin, "usuario", "1' OR '1'='1"));
        assertEquals(400, estado("POST", "Actualizar", admin, "Id", "9", "Usu", "x", "Correo", "a@b.com"));
    }

    @ParameterizedTest(name = "perfil {0} de {1} administra al perfil {2}: {3}")
    @CsvSource({"100, ALMACEN, 100, true", "100, ALMACEN, 1, true", "100, ALMACEN, 2, true",
        "1, ALMACEN, 1, false", "1, ALMACEN, 100, false", "1, ALMACEN, ' 100 ', false", "1, ALMACEN, 5, true",
        "5, ALMACEN, 1, false", "5, ALMACEN, 2, true", "5, ALMACEN, , false",
        "2, ALMACEN, 2, false", "100, AUDITORIA, 2, false", "1, COMPRAS, 13, false"})
    void perfilesQueAdministra(String propio, String acceso, String otro, boolean esperado) {
        assertEquals(esperado, PoliticaSesion.puedeAdministrarPerfil(sesion(Acceso.valueOf(acceso).name(), propio), otro));
    }
}

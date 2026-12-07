/*
 * Document   : EntradaEquiposServletTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Validación del lado del servidor de Entrada de Equipos (EntradaEquiposServlet.leer). No usa la base: la petición es
 * un Proxy que solo responde getParameter.
 */
@DisplayName("Entrada de Equipos: validación de campos en el servidor")
class EntradaEquiposServletTest {

    /** Captura mínima válida; cada prueba cambia un campo. */
    private static Map<String, String> valida() {
        Map<String, String> m = new HashMap<>();
        m.put("clave", "EQ-0001");
        m.put("ubicacion", "nueva_MDF");
        m.put("marca", "3");
        m.put("proyecto", "1");
        m.put("origen", "1");
        m.put("proveedor", "10");
        return m;
    }

    private static HttpServletRequest peticion(Map<String, String> p) {
        return (HttpServletRequest) Proxy.newProxyInstance(EntradaEquiposServletTest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class}, (proxy, metodo, args) -> {
                    if ("getParameter".equals(metodo.getName())) {
                        return p.get((String) args[0]);
                    }
                    throw new UnsupportedOperationException(metodo.getName());
                });
    }

    private static EquipoDao.Equipo leer(Map<String, String> p) throws EquipoDao.Rechazo {
        return EntradaEquiposServlet.leer(peticion(p));
    }

    private static String rechazo(Map<String, String> p) {
        return assertThrows(EquipoDao.Rechazo.class, () -> leer(p)).getMessage();
    }

    @Test
    void capturaMinimaSinEmpaque() throws Exception {
        EquipoDao.Equipo e = leer(valida());
        assertEquals("EQ-0001", e.clave());
        assertNull(e.costo());
        assertEquals(new EquipoDao.Empaque(0, 0, 0, 0, 0, 0), e.empaque());
    }

    @ParameterizedTest(name = "costo \"{0}\" = {1}")
    @CsvSource({"15250.56, 15250.56", "'15,250.56', 15250.56", "$1000, 1000", "0, 0", "999999999999.99, 999999999999.99",
        "12.50, 12.50", "12.500, 12.500"})
    void costosAceptados(String costo, String esperado) throws Exception {
        Map<String, String> p = valida();
        p.put("costo", costo);
        assertEquals(0, new BigDecimal(esperado).compareTo(leer(p).costo()));
    }

    @ParameterizedTest(name = "costo \"{0}\" -> {1}")
    @CsvSource({
        "abc, El costo no es un número.",
        "12a, El costo no es un número.",
        "1.2.3, El costo no es un número.",
        "-5, El costo no puede ser negativo.",
        "10.123, El costo lleva máximo 2 decimales.",
        "1000000000000, 'El costo es demasiado grande (máximo 999,999,999,999.99).'"
    })
    void costosRechazados(String costo, String mensaje) {
        Map<String, String> p = valida();
        p.put("costo", costo);
        assertEquals(mensaje, rechazo(p));
    }

    @ParameterizedTest(name = "falta {0}")
    @CsvSource({
        "clave, Busque y elija el equipo (clave o descripción).",
        "ubicacion, Elija la ubicación de ingreso.",
        "marca, Elija la marca o escriba una nueva.",
        "proyecto, 'Elija proyecto, origen y proveedor.'",
        "proveedor, 'Elija proyecto, origen y proveedor.'"
    })
    void obligatorios(String campo, String mensaje) {
        Map<String, String> p = valida();
        p.remove(campo);
        assertEquals(mensaje, rechazo(p));
    }

    @Test
    void marcaNuevaSustituyeMarca() throws Exception {
        Map<String, String> p = valida();
        p.remove("marca");
        p.put("marcaNueva", "  MARCA NUEVA ");
        assertEquals("MARCA NUEVA", leer(p).marcaNueva());
    }

    @Test
    void enteroNoNumerico() {
        Map<String, String> p = valida();
        p.put("proyecto", "uno");
        assertEquals("Valor no válido en proyecto.", rechazo(p));
    }

    @Test
    void serieMasLargaQueElLote() {
        Map<String, String> p = valida();
        p.put("serie", "S".repeat(31));
        assertEquals("El campo serie admite hasta 30 caracteres.", rechazo(p));
    }

    @Test
    void condicionDelCatalogo() throws Exception {
        Map<String, String> p = valida();
        p.put("condicion", "Nuevo");
        assertEquals("Nuevo", leer(p).condicion());
        p.put("condicion", "Roto");
        assertEquals("Condición no válida.", rechazo(p));
    }

    @Test
    void fechas() throws Exception {
        Map<String, String> p = valida();
        p.put("fechaCompra", LocalDate.now().plusDays(1).toString());
        assertEquals("La fecha de compra no puede ser futura.", rechazo(p));

        p.put("fechaCompra", "2026-01-10");
        p.put("garantiaHasta", "2026-01-09");
        assertEquals("La garantía no puede terminar antes de la fecha de compra.", rechazo(p));

        p.put("garantiaHasta", "2028-01-10");
        assertEquals(LocalDate.of(2028, 1, 10), leer(p).garantiaHasta());

        p.put("fechaCompra", "10/01/2026");
        assertEquals("Fecha no válida en fechaCompra.", rechazo(p));
    }

    @Test
    void empaqueComoEntradaManual() throws Exception {
        Map<String, String> p = valida();
        p.put("tarimasC", "2");
        p.put("cajasXTarima", "10");
        p.put("piezasXCaja", "5");
        p.put("tarimasI", "1");
        p.put("cajasI", "3");
        p.put("resto", "4");
        assertEquals(new EquipoDao.Empaque(2, 10, 5, 1, 3, 4), leer(p).empaque());
    }

    @ParameterizedTest(name = "piezas por caja \"{0}\"")
    @CsvSource({"abc", "-1", "1.5", "12345678"})
    void empaqueSoloEnteros(String v) {
        Map<String, String> p = valida();
        p.put("piezasXCaja", v);
        assertEquals("En piezas por caja escriba un número entero de 0 a 9,999,999.", rechazo(p));
    }

    @Test
    void empaqueConTope() {
        Map<String, String> p = valida();
        p.put("tarimasC", "9999999");
        p.put("cajasXTarima", "9999999");
        p.put("piezasXCaja", "9999999");
        assertEquals("La entrada pasa de 10,000,000 de piezas: revise tarimas, cajas y piezas.", rechazo(p));
    }
}

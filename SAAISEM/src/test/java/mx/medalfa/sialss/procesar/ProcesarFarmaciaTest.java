/*
 * Document   : ProcesarFarmaciaTest
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.procesar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ProcesarFarmaciaTest {

    @Test
    void estatusComoIMSS() {
        assertEquals("CARGADO XLX", ProcesarFarmacia.estatusTexto(6));
        assertEquals("RECIBIDO", ProcesarFarmacia.estatusTexto(5));
        assertEquals("PROCESADO", ProcesarFarmacia.estatusTexto(0));
        assertEquals("REMISIONADO", ProcesarFarmacia.estatusTexto(2));
        assertEquals("INDEFINIDO", ProcesarFarmacia.estatusTexto(9));
    }

    @Test
    void soloCargadoORecibidoSeProcesa() {
        assertTrue(ProcesarFarmacia.procesable(6));
        assertTrue(ProcesarFarmacia.procesable(5));
        assertFalse(ProcesarFarmacia.procesable(0));
        assertFalse(ProcesarFarmacia.procesable(2));
        assertThrows(IllegalArgumentException.class,
                () -> ProcesarFarmacia.procesar(null, "1", LocalDate.now(), 0, 1));
    }

    @Test
    void tipoDeInsumoYOrigen() {
        assertEquals("Controlado", ProcesarFarmacia.tipoMedTexto(4));
        assertEquals("APE", ProcesarFarmacia.tipoMedTexto(3));
        assertEquals("Red fría", ProcesarFarmacia.tipoMedTexto(2));
        assertEquals("Normal", ProcesarFarmacia.tipoMedTexto(1));
        assertEquals(1, ProcesarFarmacia.tipoReq(5));
        assertEquals(2, ProcesarFarmacia.tipoReq(6));
        assertEquals("Farmacia", ProcesarFarmacia.tipoReqTexto(1));
        assertEquals("Excel", ProcesarFarmacia.tipoReqTexto(2));
    }

    @Test
    void filtroDeEstatus() {
        assertEquals(ProcesarFarmacia.Filtro.PENDIENTES, ProcesarFarmacia.Filtro.de(null));
        assertEquals(ProcesarFarmacia.Filtro.PENDIENTES, ProcesarFarmacia.Filtro.de("1 OR 1=1"));
        assertEquals(ProcesarFarmacia.Filtro.PROCESADOS, ProcesarFarmacia.Filtro.de("procesados"));
        assertEquals(ProcesarFarmacia.Filtro.TODOS, ProcesarFarmacia.Filtro.de(" TODOS "));
    }

    @Test
    void fechasYRangos() {
        assertNull(ProcesarFarmacia.fecha("", "fecha"));
        assertEquals(LocalDate.of(2026, 12, 21), ProcesarFarmacia.fecha("2026-12-21", "fecha"));
        assertThrows(IllegalArgumentException.class, () -> ProcesarFarmacia.fecha("21/12/2026", "fecha"));
        assertThrows(IllegalArgumentException.class, () -> ProcesarFarmacia.fecha("2026-02-30", "fecha"));
        ProcesarFarmacia.rango(null, null, "entrega");
        ProcesarFarmacia.rango(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1), "entrega");
        assertThrows(IllegalArgumentException.class, () -> ProcesarFarmacia.rango(LocalDate.of(2026, 1, 1), null, "entrega"));
        assertThrows(IllegalArgumentException.class,
                () -> ProcesarFarmacia.rango(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), "entrega"));
    }

    @Test
    void claveDeUnidad() {
        assertNull(ProcesarFarmacia.unidad("  "));
        assertEquals("200962.02", ProcesarFarmacia.unidad(" 200962.02 "));
        assertThrows(IllegalArgumentException.class, () -> ProcesarFarmacia.unidad("1' OR '1"));
        assertThrows(IllegalArgumentException.class, () -> ProcesarFarmacia.unidad("12345678901"));
    }

    @Test
    void consultaParametrizada() {
        String sql = ProcesarFarmacia.sqlLista(new ProcesarFarmacia.Filtros("A1", LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2), ProcesarFarmacia.Filtro.PENDIENTES));
        assertEquals(5, sql.chars().filter(ch -> ch == '?').count());
        assertTrue(sql.contains("ur.F_Status IN (5,6)"));
        assertTrue(sql.contains("LIMIT " + (ProcesarFarmacia.MAXIMO + 1)));
        String sinFiltros = ProcesarFarmacia.sqlLista(new ProcesarFarmacia.Filtros(null, null, null, null, null,
                ProcesarFarmacia.Filtro.PROCESADOS));
        assertEquals(0, sinFiltros.chars().filter(ch -> ch == '?').count());
        assertTrue(sinFiltros.contains("ur.F_Status IN (0)"));
    }

    @Test
    void menuTraeProcesarParaLosPerfilesAcordados() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/mx/medalfa/sialss/menu/menu-roles.csv")) {
            String csv = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(csv.contains("ALMACEN;PROCESAR;Procesar Farmacia;" + ProcesarServlet.PAGINA_FARMACIA + ";0;100,1,2,3,7"));
            assertTrue(csv.contains("ALMACEN;PROCESAR;Generar Concentrado;" + ProcesarServlet.PAGINA_CONCENTRADO + ";0;100,1,2,3,7"));
        }
    }
}

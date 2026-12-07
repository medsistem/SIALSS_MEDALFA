/*
 * Document   : MenuSialssOrdenTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Menú: módulos en orden alfabético")
class MenuSialssOrdenTest {

    @Test
    void modulosAlfabeticosSinImportarAcentos() {
        List<String> desordenados = List.of("USUARIO", "DASHBOARD", "ÓRDENES DE COMPRA", "ENTRADA", "CATÁLOGOS",
                "CARGA DE ARCHIVOS", "REMISIÓN", "CONFIGURACIÓN", "PDF", "INVENTARIO", "CONSULTA", "REPORTE");
        assertEquals(List.of("CARGA DE ARCHIVOS", "CATÁLOGOS", "CONFIGURACIÓN", "CONSULTA", "DASHBOARD", "ENTRADA",
                "INVENTARIO", "ÓRDENES DE COMPRA", "PDF", "REMISIÓN", "REPORTE", "USUARIO"),
                MenuSialss.ordenModulos(desordenados));
    }

    @Test
    void sinDistinguirMayusculas() {
        assertEquals(List.of("almacén", "Compras", "DASHBOARD"), MenuSialss.ordenModulos(List.of("DASHBOARD", "Compras", "almacén")));
    }
}

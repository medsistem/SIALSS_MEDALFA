/*
 * Document   : CargaUbicacionesTest
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.cargas;

import static org.junit.jupiter.api.Assertions.assertEquals;

import mx.medalfa.sialss.catalogos.Ubicaciones;
import org.junit.jupiter.api.Test;

class CargaUbicacionesTest {

    @Test
    void columnasDelArchivoACaptura() {
        // Clave, Tipo, Bodega, Descripción, Estatus, Clasificación, Sección, Letra, Nivel, Posición, Temporal
        Ubicaciones.Captura c = CargaUbicaciones.captura(new String[]{"101.0", "1", "2", "D", "3", "4", "S", "L", "N", "P", "T"});
        assertEquals(new Ubicaciones.Captura("101", "D", "1", "2", "3", "4", "S", "P", "N", "L", "T"), c);
    }

    @Test
    void obligatoriasPrimero() {
        // Excel.plantilla marca con * las 3 primeras: Clave, Tipo y Bodega.
        assertEquals("Clave de la ubicación", CargaUbicaciones.COLUMNAS[0]);
        assertEquals("Tipo", CargaUbicaciones.COLUMNAS[1]);
        assertEquals("Bodega", CargaUbicaciones.COLUMNAS[2]);
    }

    @Test
    void ejemploConTodasLasColumnas() {
        assertEquals(CargaUbicaciones.COLUMNAS.length, CargaUbicaciones.ejemplos()[0].length);
    }
}

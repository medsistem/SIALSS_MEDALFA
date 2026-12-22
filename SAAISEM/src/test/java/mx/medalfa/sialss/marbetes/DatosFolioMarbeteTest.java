/*
 * Document   : DatosFolioMarbeteTest
 * Created on : 22/12/2026
 * Author     : sistemas_cedis
 * Updated on : 22/12/2026
 */
package mx.medalfa.sialss.marbetes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DatosFolioMarbeteTest {

    @Test
    void cajasRedondeaHaciaArriba() {
        assertEquals(8, DatosFolioMarbete.cajas(210, 28));
        assertEquals(1, DatosFolioMarbete.cajas(6, 6));
        assertEquals(2, DatosFolioMarbete.cajas(7, 6));
        assertEquals(576, DatosFolioMarbete.cajas(28800, 50));
    }

    @Test
    void sinPiezasPorCajaCuentaUna() {
        assertEquals(1, DatosFolioMarbete.cajas(354, 0));
        assertEquals(1, DatosFolioMarbete.cajas(354, -3));
    }

    @Test
    void sinPiezasNoCuenta() {
        assertEquals(0, DatosFolioMarbete.cajas(0, 24));
        assertEquals(0, DatosFolioMarbete.cajas(-5, 24));
    }

    @Test
    void aproximadoNuncaMenorQueUnoNiMayorQueElCampo() {
        assertEquals(1, DatosFolioMarbete.aproximado(0));
        assertEquals(1, DatosFolioMarbete.aproximado(-4));
        assertEquals(82, DatosFolioMarbete.aproximado(82));
        assertEquals(DatosFolioMarbete.MAXIMO, DatosFolioMarbete.aproximado(50000));
    }

    @Test
    void rutaUrgenteSoloSiLaObservacionLoDice() {
        assertEquals("1", DatosFolioMarbete.ruta("Ordinario"));
        assertEquals("1", DatosFolioMarbete.ruta(null));
        assertEquals("3", DatosFolioMarbete.ruta("Urgente"));
        assertEquals("3", DatosFolioMarbete.ruta("URGENTE"));
    }
}

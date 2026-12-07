/*
 * Document   : HtmlTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Html: escapa para evitar XSS reflejado")
class HtmlTest {

    @Test
    void escapaLosCaracteresDeHtml() {
        assertEquals("&lt;svg&#47;onload=alert(1)&gt;", Html.escapar("<svg/onload=alert(1)>"));
        assertEquals("a &amp; b", Html.escapar("a & b"));
        assertEquals("&quot;x&quot; &#39;y&#39;", Html.escapar("\"x\" 'y'"));
        assertEquals("ruta&#47;archivo", Html.escapar("ruta/archivo"));
    }

    @Test
    void elScriptInyectadoYaNoEsEtiqueta() {
        String salida = Html.escapar("\"><script>alert(1)</script>");
        assertFalse(salida.contains("<script>"));
        assertFalse(salida.contains("\">"));
    }

    @Test
    void textoNormalYNullNoCambian() {
        assertEquals("PARACETAMOL 500 MG", Html.escapar("PARACETAMOL 500 MG"));
        assertEquals("", Html.escapar(null));
    }
}

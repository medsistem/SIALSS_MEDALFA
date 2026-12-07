/*
 * Document   : SubidaSeguraTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Saneo del nombre de los archivos subidos")
class SubidaSeguraTest {

    @ParameterizedTest(name = "\"{0}\" -> \"{1}\"")
    @CsvSource({
        "inventario.xlsx, inventario.xlsx",
        "DATOS.XLS, DATOS.XLS",
        "'  recetas.csv  ', recetas.csv",
        "C:\\temp\\lista.xlsx, lista.xlsx",
        "../../shell.xls, shell.xls",
        "carpeta/sub/archivo.pdf, archivo.pdf"
    })
    void dejaSoloElNombreConExtensionPermitida(String entrada, String esperado) {
        assertEquals(esperado, SubidaSegura.nombreSeguro(entrada));
    }

    @ParameterizedTest(name = "rechaza \"{0}\"")
    @ValueSource(strings = {"shell.jsp", "../shell.jsp", "x.jspx", "a.class", "b.war", "c.jar", "d.exe", "e.sh",
        "f.bat", "g.js", "h.html", "sinextension", "archivo."})
    void rechazaEjecutablesYSinExtension(String nombre) {
        assertThrows(IllegalArgumentException.class, () -> SubidaSegura.nombreSeguro(nombre));
    }

    @Test
    void rechazaVacioNuloYRutaSola() {
        assertThrows(IllegalArgumentException.class, () -> SubidaSegura.nombreSeguro(null));
        assertThrows(IllegalArgumentException.class, () -> SubidaSegura.nombreSeguro(""));
        assertThrows(IllegalArgumentException.class, () -> SubidaSegura.nombreSeguro("   "));
        assertThrows(IllegalArgumentException.class, () -> SubidaSegura.nombreSeguro("../"));
    }
}

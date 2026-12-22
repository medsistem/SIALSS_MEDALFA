/*
 * Document   : ConcentradoTest
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.procesar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class ConcentradoTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 12, 23);
    private static final List<Concentrado.Renglon> RENGLONES = List.of(
            new Concentrado.Renglon("010.000.0104.00", "PARACETAMOL TABLETA 500 MG", "CAJA CON 10", 3, 120, 50),
            new Concentrado.Renglon("060.004.0109", "GASA SECA", "PAQUETE", 1, 10, 40));

    @Test
    void faltanteNuncaNegativo() {
        assertEquals(70, RENGLONES.get(0).faltante());
        assertEquals(0, RENGLONES.get(1).faltante());
    }

    @Test
    void nombreDelArchivoConFechaYRuta() {
        assertEquals("Concentrado_20261223_ruta_23.xlsx", Concentrado.nombreArchivo(FECHA, "xlsx"));
    }

    @Test
    void excelConTitulosRenglonesYTotal() throws Exception {
        byte[] x = Concentrado.excel(FECHA, RENGLONES);
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(x))) {
            Sheet s = wb.getSheetAt(0);
            assertTrue(s.getRow(0).getCell(0).getStringCellValue().contains("23/12/2026"));
            assertEquals("Clave", s.getRow(2).getCell(1).getStringCellValue());
            assertEquals("010.000.0104.00", s.getRow(3).getCell(1).getStringCellValue());
            assertEquals(70, (long) s.getRow(3).getCell(7).getNumericCellValue());
            assertEquals("Total", s.getRow(5).getCell(4).getStringCellValue());
            assertEquals(130, (long) s.getRow(5).getCell(5).getNumericCellValue());
            assertEquals(70, (long) s.getRow(5).getCell(7).getNumericCellValue());
        }
    }

    @Test
    void pdfValido() throws Exception {
        byte[] p = Concentrado.pdf(FECHA, RENGLONES, "prueba");
        assertTrue(p.length > 500);
        assertEquals("%PDF", new String(p, 0, 4, StandardCharsets.US_ASCII));
    }

    @Test
    void correosValidosSinRepetir() {
        assertEquals(List.of("a@medalfa.mx", "b@x.com"), Concentrado.correos(" A@medalfa.mx; b@x.com, a@medalfa.mx "));
        assertThrows(IllegalArgumentException.class, () -> Concentrado.correos(""));
        assertThrows(IllegalArgumentException.class, () -> Concentrado.correos("no-es-correo"));
        assertThrows(IllegalArgumentException.class, () -> Concentrado.correos("a@x.com\r\nBcc: c@x.com"));
        StringBuilder muchos = new StringBuilder();
        for (int i = 0; i <= Concentrado.MAXIMO_CORREOS; i++) {
            muchos.append("u").append(i).append("@x.com,");
        }
        assertThrows(IllegalArgumentException.class, () -> Concentrado.correos(muchos.toString()));
    }
}

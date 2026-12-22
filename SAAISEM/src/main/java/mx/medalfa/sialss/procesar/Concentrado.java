/*
 * Document   : Concentrado
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.procesar;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Generar Concentrado (Almacén › PROCESAR), como "Concentrados" de SIALSS IMSS: junta por fecha de entrega lo que ya
 * se procesó en Procesar Farmacia ({@code tb_unireq} estatus 0) y da por clave lo requerido contra la existencia
 * (tb_lote con existencia). Se imprime (PDF), se exporta a Excel o se envía por correo.
 */
public final class Concentrado {

    public static final DateTimeFormatter DMA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Destinatarios por envío. */
    public static final int MAXIMO_CORREOS = 10;
    private static final Pattern CORREO = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    private Concentrado() {
    }

    /** Una fecha de entrega con lo procesado pendiente de remisionar. Ruta = día del mes, como IMSS. */
    public record Fecha(String fecha, int ruta, int unidades, int claves, long piezas) {
    }

    /** Un renglón del concentrado. */
    public record Renglon(String clave, String descripcion, String presentacion, int unidades, long requerido,
            long existencia) {

        public long faltante() {
            return Math.max(0, requerido - existencia);
        }
    }

    public static List<Fecha> fechas(Connection c) throws SQLException {
        List<Fecha> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT DATE_FORMAT(ur.F_Fecha, '%Y-%m-%d'), DAY(ur.F_Fecha), "
                + "COUNT(DISTINCT ur.F_ClaUni), COUNT(DISTINCT ur.F_ClaPro), SUM(ur.F_Solicitado) FROM tb_unireq ur "
                + "WHERE ur.F_Status = " + ProcesarFarmacia.PROCESADO + " AND ur.F_Solicitado > 0 "
                + "GROUP BY ur.F_Fecha ORDER BY ur.F_Fecha");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                r.add(new Fecha(rs.getString(1), rs.getInt(2), rs.getInt(3), rs.getInt(4), rs.getLong(5)));
            }
        }
        return r;
    }

    public static List<Renglon> detalle(Connection c, LocalDate fecha) throws SQLException {
        List<Renglon> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT ur.F_ClaPro, IFNULL(MAX(m.F_DesPro), ''), IFNULL(MAX(m.F_PrePro), ''), "
                + "COUNT(DISTINCT ur.F_ClaUni), SUM(ur.F_Solicitado), IFNULL(MAX(ex.existencia), 0) "
                + "FROM tb_unireq ur LEFT JOIN tb_medica m ON m.F_ClaPro = ur.F_ClaPro "
                + "LEFT JOIN (SELECT l.F_ClaPro, SUM(l.F_ExiLot) AS existencia FROM tb_lote l WHERE l.F_ExiLot > 0 "
                + "GROUP BY l.F_ClaPro) ex ON ex.F_ClaPro = ur.F_ClaPro "
                + "WHERE ur.F_Fecha = ? AND ur.F_Status = " + ProcesarFarmacia.PROCESADO + " AND ur.F_Solicitado > 0 "
                + "GROUP BY ur.F_ClaPro ORDER BY ur.F_ClaPro")) {
            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    r.add(new Renglon(rs.getString(1), ProcesarFarmacia.texto(rs.getString(2)),
                            ProcesarFarmacia.texto(rs.getString(3)), rs.getInt(4), rs.getLong(5), rs.getLong(6)));
                }
            }
        }
        return r;
    }

    public static String nombreArchivo(LocalDate fecha, String extension) {
        return "Concentrado_" + fecha.format(DateTimeFormatter.BASIC_ISO_DATE) + "_ruta_" + fecha.getDayOfMonth() + "." + extension;
    }

    static final String[] TITULOS = {"Ruta", "Clave", "Descripción", "Presentación", "Unidades", "Requerido", "Existencia", "Faltante"};

    public static byte[] excel(LocalDate fecha, List<Renglon> renglones) throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet s = wb.createSheet("Concentrado");
            XSSFFont negrita = wb.createFont();
            negrita.setBold(true);
            CellStyle titulo = wb.createCellStyle();
            titulo.setFont(negrita);
            Row r0 = s.createRow(0);
            Cell c0 = r0.createCell(0);
            c0.setCellValue("Concentrado de requerimientos procesados · entrega " + fecha.format(DMA) + " · ruta " + fecha.getDayOfMonth());
            c0.setCellStyle(titulo);
            Row t = s.createRow(2);
            for (int i = 0; i < TITULOS.length; i++) {
                Cell c = t.createCell(i);
                c.setCellValue(TITULOS[i]);
                c.setCellStyle(titulo);
            }
            int fila = 3;
            long req = 0, falta = 0;
            for (Renglon x : renglones) {
                Row r = s.createRow(fila++);
                r.createCell(0).setCellValue(fecha.getDayOfMonth());
                r.createCell(1).setCellValue(x.clave());
                r.createCell(2).setCellValue(x.descripcion());
                r.createCell(3).setCellValue(x.presentacion());
                r.createCell(4).setCellValue(x.unidades());
                r.createCell(5).setCellValue(x.requerido());
                r.createCell(6).setCellValue(x.existencia());
                r.createCell(7).setCellValue(x.faltante());
                req += x.requerido();
                falta += x.faltante();
            }
            Row tot = s.createRow(fila);
            Cell ct = tot.createCell(4);
            ct.setCellValue("Total");
            ct.setCellStyle(titulo);
            tot.createCell(5).setCellValue(req);
            tot.createCell(7).setCellValue(falta);
            s.setColumnWidth(0, 8 * 256);
            s.setColumnWidth(1, 16 * 256);
            s.setColumnWidth(2, 60 * 256);
            s.setColumnWidth(3, 30 * 256);
            for (int i = 4; i < TITULOS.length; i++) {
                s.setColumnWidth(i, 12 * 256);
            }
            s.createFreezePane(0, 3);
            wb.write(out);
            return out.toByteArray();
        }
    }

    public static byte[] pdf(LocalDate fecha, List<Renglon> renglones, String usuario) throws DocumentException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document d = new Document(PageSize.LETTER.rotate(), 28, 28, 28, 28);
        PdfWriter.getInstance(d, out);
        d.open();
        Font tit = new Font(Font.HELVETICA, 13, Font.BOLD);
        Font chica = new Font(Font.HELVETICA, 8);
        Font cab = new Font(Font.HELVETICA, 8, Font.BOLD, Color.WHITE);
        d.add(new Paragraph("Concentrado de requerimientos procesados", tit));
        d.add(new Paragraph("Fecha de entrega: " + fecha.format(DMA) + "    Ruta: " + fecha.getDayOfMonth()
                + "    Claves: " + renglones.size() + "    Generó: " + usuario + "    "
                + java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), chica));
        d.add(new Paragraph(" ", chica));
        PdfPTable t = new PdfPTable(new float[]{4, 9, 34, 20, 7, 8, 8, 8});
        t.setWidthPercentage(100);
        t.setHeaderRows(1);
        Color fondo = new Color(0x0f, 0x6e, 0x76);
        for (String h : TITULOS) {
            PdfPCell c = new PdfPCell(new Phrase(h, cab));
            c.setBackgroundColor(fondo);
            c.setPadding(4);
            t.addCell(c);
        }
        long req = 0, falta = 0;
        for (Renglon x : renglones) {
            celda(t, String.valueOf(fecha.getDayOfMonth()), chica, false);
            celda(t, x.clave(), chica, false);
            celda(t, x.descripcion(), chica, false);
            celda(t, x.presentacion(), chica, false);
            celda(t, miles(x.unidades()), chica, true);
            celda(t, miles(x.requerido()), chica, true);
            celda(t, miles(x.existencia()), chica, true);
            celda(t, miles(x.faltante()), chica, true);
            req += x.requerido();
            falta += x.faltante();
        }
        Font neg = new Font(Font.HELVETICA, 8, Font.BOLD);
        PdfPCell total = new PdfPCell(new Phrase("Total", neg));
        total.setColspan(5);
        total.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(total);
        celda(t, miles(req), neg, true);
        celda(t, "", neg, true);
        celda(t, miles(falta), neg, true);
        d.add(t);
        d.close();
        return out.toByteArray();
    }

    private static void celda(PdfPTable t, String texto, Font f, boolean numero) {
        PdfPCell c = new PdfPCell(new Phrase(texto, f));
        c.setPadding(3);
        if (numero) {
            c.setHorizontalAlignment(Element.ALIGN_RIGHT);
        }
        t.addCell(c);
    }

    static String miles(long n) {
        return String.format(Locale.US, "%,d", n);
    }

    /**
     * Revisa la lista de destinatarios (separados por coma, punto y coma o espacio): correos válidos, sin repetir,
     * de 1 a {@value #MAXIMO_CORREOS}.
     */
    public static List<String> correos(String texto) {
        Set<String> r = new LinkedHashSet<>();
        for (String p : (texto == null ? "" : texto).split("[,;\\s]+")) {
            String c = p.trim();
            if (c.isEmpty()) {
                continue;
            }
            if (c.length() > 120 || !CORREO.matcher(c).matches()) {
                throw new IllegalArgumentException("El correo \"" + (c.length() > 40 ? c.substring(0, 40) + "…" : c) + "\" no es válido.");
            }
            r.add(c.toLowerCase(Locale.ROOT));
        }
        if (r.isEmpty()) {
            throw new IllegalArgumentException("Escriba al menos un correo.");
        }
        if (r.size() > MAXIMO_CORREOS) {
            throw new IllegalArgumentException("Máximo " + MAXIMO_CORREOS + " correos por envío.");
        }
        return new ArrayList<>(r);
    }
}

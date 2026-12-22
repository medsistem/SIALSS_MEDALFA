/*
 * Document   : ExcelExistenciaProyecto
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 22/12/2026
 */
package DescargaExcel;

import com.gnk.impl.UbicacionesNoMostrar;

import conn.ConectionDB;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.hssf.usermodel.HSSFFont;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Drawing;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Picture;
import org.apache.poi.ss.usermodel.RichTextString;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.util.IOUtils;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFCreationHelper;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 *
 * @author sistemas_cedis
 */
@WebServlet(name = "ExcelExistenciaProyecto", urlPatterns = {"/ExcelExistenciaProyecto"})
public class ExcelExistenciaProyecto extends HttpServlet {

    private static final double LIMIT = 100000;

    /**
     * Processes requests for both HTTP <code>GET</code> and <code>POST</code>
     * methods.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String Proyecto = request.getParameter("Proyecto");
        // Se pega al SQL: solo se acepta un número (antes cualquier texto, riesgo de inyección).
        if (Proyecto == null || !Proyecto.trim().matches("[0-9]{1,9}")) {
            Proyecto = "-1";
        }
        Proyecto = Proyecto.trim();
        String Tipo = request.getParameter("Tipo");
        String Consulta = request.getParameter("Consulta");
        ConectionDB con = new ConectionDB();
        PrintWriter pw = null;
        HttpSession sesion = request.getSession();
        String Nombre = "";
        ResultSet rsetDatos = null;
        PreparedStatement psDatos = null;
        try {
            //con = ConectionDB.instancias.get(0);
            con.conectar();
            pw = response.getWriter();
            System.out.println("Proyecto: "+Proyecto+"  "+Tipo);
            DecimalFormat formatter = new DecimalFormat("#,###,###");
            String QueryProyecto = "SELECT F_DesProy FROM tb_proyectos WHERE F_Id = ?;";
            if (Proyecto.equals("0")) {
                Nombre = "Todos";
            } else {
                psDatos = con.getConn().prepareStatement(QueryProyecto);
                psDatos.setString(1, Proyecto);
                rsetDatos = psDatos.executeQuery();
                if (rsetDatos.next()) {
                    Nombre = rsetDatos.getString(1);
                }
            }

            String path = sesion.getServletContext().getRealPath("");
            String name = "Inventario-Proyecto-%s.xlsx";

            if (Proyecto != null) {
                name = String.format(name, Nombre.concat("-%s"));
            }
            name = String.format(name, Nombre);

            String filename = path + name;
            String sheetName = "Detalles";

            XSSFWorkbook wb = new XSSFWorkbook();
            XSSFSheet sheet = wb.createSheet(sheetName);
            int width = 20;
            sheet.setAutobreaks(true);
            sheet.setDefaultColumnWidth(width);
            
            // Logo desde la aplicación (antes una ruta fija C:\Imagenes que no existe en todos los equipos y tiraba la descarga).
            try (java.io.InputStream is = sesion.getServletContext().getResourceAsStream("/imagenes/mdf/LogoMedalfa.png")) {
                if (is != null) {
                    int pictureIdx = wb.addPicture(IOUtils.toByteArray(is), Workbook.PICTURE_TYPE_PNG);
                    XSSFCreationHelper helper = wb.getCreationHelper();
                    Drawing drawing = sheet.createDrawingPatriarch();
                    XSSFClientAnchor anchor = helper.createClientAnchor();
                    anchor.setCol1(2);
                    anchor.setRow1(2);
                    drawing.createPicture(anchor, pictureIdx);
                }
            }
//auto-size picture relative to its top-left corner
           // pict.resize();

            //int width = 1;
           // sheet.setAutobreaks(true);
           // sheet.setDefaultColumnWidth(width);

            //FORMATO DE CELDAS
            XSSFCellStyle style = wb.createCellStyle();
            XSSFFont font = wb.createFont();
            font.setFontName(HSSFFont.FONT_ARIAL);
            font.setColor(IndexedColors.WHITE.getIndex());
            font.setFontHeightInPoints((short) 10);
            font.setBold(true);
            style.setFont(font);
            style.setFillForegroundColor((new XSSFColor(new java.awt.Color(0, 187, 178))));
            style.setFillPattern(HSSFCellStyle.SOLID_FOREGROUND);
            XSSFCellStyle styleBorder = wb.createCellStyle();
            styleBorder.setBorderBottom(XSSFCellStyle.BORDER_MEDIUM);
            styleBorder.setBorderTop(XSSFCellStyle.BORDER_MEDIUM);
            styleBorder.setBorderRight(XSSFCellStyle.BORDER_MEDIUM);
            styleBorder.setBorderLeft(XSSFCellStyle.BORDER_MEDIUM);

            List<String> unidades = new ArrayList<>();
            int totPiezas = 0, veces = 0;
            String qry = null, auxLimit;
            ResultSet rset;
           // String imageUrl = "https://4.bp.blogspot.com/-QPFcJij97lE/XkwwIpM6omI/AAAAAAAABcA/GwpuompAg60ucAtDnYPBGkf-A6SwPHAYwCLcBGAsYHQ/s1600/logoMdf.png";

            int index = 0;

            XSSFRow rowHeadInv = sheet.createRow(index);
            //rowHeadInv.createCell((int) 0).setCellValue((RichTextString) pict);

            index = 4;
             if (Tipo.equals("Compra")) {
                Consulta = "2"; 
             }
            System.out.println("consulta: "+Consulta);
            rowHeadInv = sheet.createRow(index);
            switch (Consulta) {
                case "1":
                    rowHeadInv.createCell((int) 0).setCellValue("Clave");
                    rowHeadInv.createCell((int) 1).setCellValue("Nombre Generico");
                    rowHeadInv.createCell((int) 2).setCellValue("Descripción");
                    rowHeadInv.createCell((int) 3).setCellValue("Presentacion");
                    rowHeadInv.createCell((int) 4).setCellValue("Cantidad");
                    for (int i = 0; i <= 4; i++) {
                        rowHeadInv.getCell(i).setCellStyle(style);
                    }
                    break;
                case "2":
                    rowHeadInv.createCell((int) 0).setCellValue("Clave");
                    rowHeadInv.createCell((int) 1).setCellValue("Nombre Generico");
                    rowHeadInv.createCell((int) 2).setCellValue("Descripción");
                    rowHeadInv.createCell((int) 3).setCellValue("Presentacion");
                    rowHeadInv.createCell((int) 4).setCellValue("Lote");
                    rowHeadInv.createCell((int) 5).setCellValue("Caducidad");
                    rowHeadInv.createCell((int) 6).setCellValue("Cantidad");
                    rowHeadInv.createCell((int) 7).setCellValue("Origen");
                    rowHeadInv.createCell((int) 8).setCellValue("Proveedor");
                    rowHeadInv.createCell((int) 9).setCellValue("Tarima");
                    rowHeadInv.createCell((int) 10).setCellValue("Estado del lote");
                    for (int i = 0; i <= 10; i++) {
                        rowHeadInv.getCell(i).setCellStyle(style);
                    }
                    break;
                case "3":
                    rowHeadInv.createCell((int) 0).setCellValue("Clave");
                    rowHeadInv.createCell((int) 1).setCellValue("Nombre Generico");
                    rowHeadInv.createCell((int) 2).setCellValue("Descripción");
                    rowHeadInv.createCell((int) 3).setCellValue("Presentacion");
                    rowHeadInv.createCell((int) 4).setCellValue("Lote");
                    rowHeadInv.createCell((int) 5).setCellValue("Caducidad");
                    rowHeadInv.createCell((int) 6).setCellValue("Ubicación");
                    rowHeadInv.createCell((int) 7).setCellValue("Cantidad");
                    rowHeadInv.createCell((int) 8).setCellValue("Origen");
                    rowHeadInv.createCell((int) 9).setCellValue("Bodega");
                 
                    rowHeadInv.createCell((int) 10).setCellValue("Tarima");
                    rowHeadInv.createCell((int) 11).setCellValue("Estado del lote");
                    for (int i = 0; i <= 11; i++) {
                        rowHeadInv.getCell(i).setCellStyle(style);
                    }
                    break;
                default:
                    break;
            }

            int aux;
            PreparedStatement ps;
            ResultSet rsTemp;

            String AND = "", Ubicaciones = "";
            if (Tipo.equals("Compra")) {
                // Antes se leían de la tabla tb_ubicanomostrar (eliminada); mismos valores en UbicacionesNoMostrar.
                AND = " AND L.F_Ubica NOT IN (" + UbicacionesNoMostrar.NO_MOSTRAR + ") ";
            } else {
                AND = "";
            }

            if (Proyecto.equals("0")) {

                switch (Consulta) {
                    case "1":
                        qry = "SELECT P.F_DesProy, L.F_ClaPro, M.F_DesPro, L.F_ClaLot, DATE_FORMAT(L.F_FecCad, '%d/%m/%Y') AS F_FecCad, SUM(L.F_ExiLot) AS F_ExiLot, O.F_DesOri, L.F_Ubica,M.F_PrePro,tb_proveedor.F_ClaProve,tb_proveedor.F_NomPro, b.Nombre_Bodega as lugar, IFNULL(M.F_NomGen,'') AS NomGen FROM tb_lote L INNER JOIN tb_medica M ON L.F_ClaPro = M.F_ClaPro INNER JOIN tb_origen O ON L.F_Origen = O.F_ClaOri INNER JOIN tb_proyectos P ON L.F_Proyecto = P.F_Id INNER JOIN tb_proveedor ON tb_proveedor.F_ClaProve = L.F_ClaPrv LEFT JOIN tb_ubica as u ON u.F_ClaUbi=L.F_Ubica LEFT JOIN tb_bodegas AS b ON b.Id_Bodega = u.Id_Bodega WHERE L.F_ExiLot > 0 " + AND + "  AND u.Estatus=1 AND b.Estatus=1 GROUP BY L.F_ClaPro, L.F_Proyecto;";
                        break;
                    case "2":
                        qry = "SELECT P.F_DesProy, L.F_ClaPro, M.F_DesPro, L.F_ClaLot, DATE_FORMAT(L.F_FecCad, '%d/%m/%Y') AS F_FecCad, SUM(L.F_ExiLot) AS F_ExiLot, O.F_DesOri, L.F_Ubica,M.F_PrePro,tb_proveedor.F_ClaProve,tb_proveedor.F_NomPro, b.Nombre_Bodega as lugar, IFNULL(M.F_NomGen,'') AS NomGen, GROUP_CONCAT(DISTINCT NULLIF(TRIM(L.F_tarima),'') ORDER BY L.F_tarima SEPARATOR ', ') AS Tarima, IFNULL(GROUP_CONCAT(DISTINCT EL.F_Estatus ORDER BY EL.F_Estatus SEPARATOR ', '),'') AS EstadoLote FROM tb_lote L INNER JOIN tb_medica M ON L.F_ClaPro = M.F_ClaPro INNER JOIN tb_origen O ON L.F_Origen = O.F_ClaOri INNER JOIN tb_proyectos P ON L.F_Proyecto = P.F_Id INNER JOIN tb_proveedor ON tb_proveedor.F_ClaProve = L.F_ClaPrv LEFT JOIN tb_estatus_lote EL ON EL.F_IdEstatus = L.F_IdEstatus LEFT JOIN tb_ubica as u ON u.F_ClaUbi=L.F_Ubica LEFT JOIN tb_bodegas AS b ON b.Id_Bodega = u.Id_Bodega WHERE L.F_ExiLot > 0 " + AND + "  AND u.Estatus=1 AND b.Estatus=1 GROUP BY L.F_ClaPro, L.F_ClaLot, L.F_FecCad, L.F_Origen, L.F_Proyecto,tb_proveedor.F_NomPro;";
                        break;
                    case "3":
                        qry = "SELECT P.F_DesProy, L.F_ClaPro, M.F_DesPro, L.F_ClaLot, DATE_FORMAT(L.F_FecCad, '%d/%m/%Y') AS F_FecCad, SUM(L.F_ExiLot) AS F_ExiLot, O.F_DesOri, L.F_Ubica,M.F_PrePro,tb_proveedor.F_ClaProve,tb_proveedor.F_NomPro, b.Nombre_Bodega as lugar, C.F_FuenteFinanza , IFNULL(M.F_NomGen,'') AS NomGen, GROUP_CONCAT(DISTINCT NULLIF(TRIM(L.F_tarima),'') ORDER BY L.F_tarima SEPARATOR ', ') AS Tarima, IFNULL(GROUP_CONCAT(DISTINCT EL.F_Estatus ORDER BY EL.F_Estatus SEPARATOR ', '),'') AS EstadoLote FROM tb_lote L INNER JOIN tb_medica M ON L.F_ClaPro = M.F_ClaPro INNER JOIN tb_origen O ON L.F_Origen = O.F_ClaOri INNER JOIN tb_proyectos P ON L.F_Proyecto = P.F_Id INNER JOIN tb_proveedor ON tb_proveedor.F_ClaProve = L.F_ClaPrv LEFT JOIN tb_compra C ON C.F_Lote = L.F_FolLot AND C.F_ClaPro = L.F_ClaPro LEFT JOIN tb_estatus_lote EL ON EL.F_IdEstatus = L.F_IdEstatus LEFT JOIN tb_ubica as u ON u.F_ClaUbi=L.F_Ubica LEFT JOIN tb_bodegas AS b ON b.Id_Bodega = u.Id_Bodega WHERE L.F_ExiLot > 0 " + AND + "  AND u.Estatus=1 AND b.Estatus=1 GROUP BY L.F_ClaPro, L.F_ClaLot, L.F_FecCad, L.F_Origen, L.F_Proyecto, L.F_Ubica;";
                        break;
                    default:
                        break;
                }
            } else {
                switch (Consulta) {
                    case "1":
                        qry = "SELECT P.F_DesProy, L.F_ClaPro, M.F_DesPro, L.F_ClaLot, DATE_FORMAT(L.F_FecCad, '%d/%m/%Y') AS F_FecCad, SUM(L.F_ExiLot) AS F_ExiLot, O.F_DesOri, L.F_Ubica,M.F_PrePro,tb_proveedor.F_ClaProve,tb_proveedor.F_NomPro, b.Nombre_Bodega as lugar, IFNULL(M.F_NomGen,'') AS NomGen  FROM tb_lote L INNER JOIN tb_medica M ON L.F_ClaPro = M.F_ClaPro INNER JOIN tb_origen O ON L.F_Origen = O.F_ClaOri INNER JOIN tb_proyectos P ON L.F_Proyecto = P.F_Id INNER JOIN tb_proveedor ON tb_proveedor.F_ClaProve = L.F_ClaPrv LEFT JOIN tb_ubica as u ON u.F_ClaUbi=L.F_Ubica LEFT JOIN tb_bodegas AS b ON b.Id_Bodega = u.Id_Bodega WHERE L.F_Proyecto = '" + Proyecto + "' AND L.F_ExiLot>0 " + AND + "  AND L.F_Origen <> '19' AND u.Estatus=1 AND b.Estatus=1 GROUP BY L.F_ClaPro, L.F_Proyecto;";
                        break;
                    case "2":
                        qry = "SELECT P.F_DesProy, L.F_ClaPro, M.F_DesPro, L.F_ClaLot, DATE_FORMAT(L.F_FecCad, '%d/%m/%Y') AS F_FecCad, SUM(L.F_ExiLot) AS F_ExiLot, O.F_DesOri, L.F_Ubica,M.F_PrePro,tb_proveedor.F_ClaProve,tb_proveedor.F_NomPro, b.Nombre_Bodega as lugar, IFNULL(M.F_NomGen,'') AS NomGen, GROUP_CONCAT(DISTINCT NULLIF(TRIM(L.F_tarima),'') ORDER BY L.F_tarima SEPARATOR ', ') AS Tarima, IFNULL(GROUP_CONCAT(DISTINCT EL.F_Estatus ORDER BY EL.F_Estatus SEPARATOR ', '),'') AS EstadoLote FROM tb_lote L INNER JOIN tb_medica M ON L.F_ClaPro = M.F_ClaPro INNER JOIN tb_origen O ON L.F_Origen = O.F_ClaOri INNER JOIN tb_proyectos P ON L.F_Proyecto = P.F_Id INNER JOIN tb_proveedor ON tb_proveedor.F_ClaProve = L.F_ClaPrv LEFT JOIN tb_estatus_lote EL ON EL.F_IdEstatus = L.F_IdEstatus LEFT JOIN tb_ubica as u ON u.F_ClaUbi=L.F_Ubica LEFT JOIN tb_bodegas AS b ON b.Id_Bodega = u.Id_Bodega WHERE L.F_Proyecto = '" + Proyecto + "' AND L.F_ExiLot>0 " + AND + "  AND L.F_Origen <> '19'  AND u.Estatus=1 AND b.Estatus=1 GROUP BY L.F_ClaPro, L.F_ClaLot, L.F_FecCad, L.F_Origen, L.F_Proyecto,tb_proveedor.F_NomPro;";
                        break;
                    case "3":
                        qry = "SELECT P.F_DesProy, L.F_ClaPro, M.F_DesPro, L.F_ClaLot, DATE_FORMAT(L.F_FecCad, '%d/%m/%Y') AS F_FecCad, SUM(L.F_ExiLot) AS F_ExiLot, O.F_DesOri, L.F_Ubica,M.F_PrePro,tb_proveedor.F_ClaProve,tb_proveedor.F_NomPro, b.Nombre_Bodega as lugar, '' AS F_FuenteFinanza, IFNULL(M.F_NomGen,'') AS NomGen, GROUP_CONCAT(DISTINCT NULLIF(TRIM(L.F_tarima),'') ORDER BY L.F_tarima SEPARATOR ', ') AS Tarima, IFNULL(GROUP_CONCAT(DISTINCT EL.F_Estatus ORDER BY EL.F_Estatus SEPARATOR ', '),'') AS EstadoLote FROM tb_lote L INNER JOIN tb_medica M ON L.F_ClaPro = M.F_ClaPro INNER JOIN tb_origen O ON L.F_Origen = O.F_ClaOri INNER JOIN tb_proyectos P ON L.F_Proyecto = P.F_Id INNER JOIN tb_proveedor ON tb_proveedor.F_ClaProve = L.F_ClaPrv LEFT JOIN tb_estatus_lote EL ON EL.F_IdEstatus = L.F_IdEstatus LEFT JOIN tb_ubica as u ON u.F_ClaUbi=L.F_Ubica LEFT JOIN tb_bodegas AS b ON b.Id_Bodega = u.Id_Bodega WHERE L.F_Proyecto = '" + Proyecto + "' AND L.F_ExiLot>0 " + AND + "  AND L.F_Origen <> '19' AND u.Estatus=1 AND b.Estatus=1 GROUP BY L.F_ClaPro, L.F_ClaLot, L.F_FecCad, L.F_Origen, L.F_Proyecto, L.F_Ubica;";
                        break;
                    default:
                        break;
                }

            }

            aux = 0;

            ps = con.getConn().prepareStatement(qry);
            rsTemp = ps.executeQuery();
            System.out.println(ps);
            while (rsTemp.next()) {
                aux++;
                index++;
                totPiezas += rsTemp.getInt(6);

                XSSFRow row = sheet.createRow(index);

                switch (Consulta) {
                    case "1":
                        row.createCell((int) 0).setCellValue(rsTemp.getString(2));
                        row.createCell((int) 1).setCellValue(rsTemp.getString("NomGen"));
                        row.createCell((int) 2).setCellValue(rsTemp.getString(3));
                        row.createCell((int) 3).setCellValue(rsTemp.getString(9));
                        row.createCell((int) 4).setCellValue(formatter.format(rsTemp.getInt(6)));
                        for (int i = 0; i <= 4; i++) {
                            row.getCell(i).setCellStyle(styleBorder);
                        }
                        break;
                    case "2":
                        row.createCell((int) 0).setCellValue(rsTemp.getString(2));
                        row.createCell((int) 1).setCellValue(rsTemp.getString("NomGen"));
                        row.createCell((int) 2).setCellValue(rsTemp.getString(3));
                        row.createCell((int) 3).setCellValue(rsTemp.getString(9));
                        row.createCell((int) 4).setCellValue(rsTemp.getString(4));
                        row.createCell((int) 5).setCellValue(rsTemp.getString(5));
                        row.createCell((int) 6).setCellValue(formatter.format(rsTemp.getInt(6)));
                        row.createCell((int) 7).setCellValue(rsTemp.getString(7));
                        row.createCell((int) 8).setCellValue(rsTemp.getString(11));
                        row.createCell((int) 9).setCellValue(rsTemp.getString("Tarima") == null ? "" : rsTemp.getString("Tarima"));
                        row.createCell((int) 10).setCellValue(rsTemp.getString("EstadoLote") == null ? "" : rsTemp.getString("EstadoLote"));
                        for (int i = 0; i <= 10; i++) {
                            row.getCell(i).setCellStyle(styleBorder);
                        }
                        break;
                    case "3":
                        row.createCell((int) 0).setCellValue(rsTemp.getString(2));
                        row.createCell((int) 1).setCellValue(rsTemp.getString("NomGen"));
                        row.createCell((int) 2).setCellValue(rsTemp.getString(3));
                        row.createCell((int) 3).setCellValue(rsTemp.getString(9));
                        row.createCell((int) 4).setCellValue(rsTemp.getString(4));
                        row.createCell((int) 5).setCellValue(rsTemp.getString(5));
                        row.createCell((int) 6).setCellValue(rsTemp.getString(8));
                        row.createCell((int) 7).setCellValue(formatter.format(rsTemp.getInt(6)));
                        row.createCell((int) 8).setCellValue(rsTemp.getString(7));
                        row.createCell((int) 9).setCellValue(rsTemp.getString(12));
                     
                        row.createCell((int) 10).setCellValue(rsTemp.getString("Tarima") == null ? "" : rsTemp.getString("Tarima"));
                        row.createCell((int) 11).setCellValue(rsTemp.getString("EstadoLote") == null ? "" : rsTemp.getString("EstadoLote"));
                        for (int i = 0; i <= 11; i++) {
                            row.getCell(i).setCellStyle(styleBorder);
                        }
                        break;
                    default:
                        break;
                }
            }
            rsTemp.close();
            ps.close();
            //}

            index = 0;

            rowHeadInv = sheet.getRow(index);
            //rowHeadInv.getCell((int) 0).setCellValue(String.format("Total de existencias en %d unidades de atención: %s", unidades.size(), formatter.format(totPiezas)));
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 3));

            try (FileOutputStream fileOut = new FileOutputStream(filename)) {
                wb.write(fileOut);
            }
            wb.close();
            String disHeader = "Attachment;Filename=\"" + name + "\"";
            response.setHeader("Content-Disposition", disHeader);
            File desktopFile = new File(filename);
            System.out.println("Va comenzar escritura.");
            try (FileInputStream fileInputStream = new FileInputStream(desktopFile)) {
                int j;
                while ((j = fileInputStream.read()) != -1) {
                    pw.write(j);
                }
                fileInputStream.close();
            }
        } catch (Exception ex) {
            Logger.getLogger(ExcelExistenciaProyecto.class.getName()).log(Level.SEVERE, null, ex);
        } finally {
            try {
                response.flushBuffer();
                pw.flush();

                pw.close();
                con.cierraConexion();
            } catch (Exception ex) {
                Logger.getLogger(ExcelExistenciaProyecto.class.getName()).log(Level.SEVERE, null, ex);
            }
        }

    }

    // <editor-fold defaultstate="collapsed" desc="HttpServlet methods. Click on the + sign on the left to edit the code.">
    /**
     * Handles the HTTP <code>GET</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Handles the HTTP <code>POST</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Returns a short description of the servlet.
     *
     * @return a String containing servlet description
     */
    @Override
    public String getServletInfo() {
        return "Short description";
    }// </editor-fold>

}

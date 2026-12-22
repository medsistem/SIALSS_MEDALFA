/*
 * Document   : marbetesGenerar
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 22/12/2026
 */
package Marbetes;

import com.gnk.dao.marbetesDao;
import com.gnk.impl.marbeteDaoImpl;
import com.google.gson.Gson;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.marbetes.DatosFolioMarbete;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 *
 * @author sistemas_cedis
 */
@WebServlet(name = "marbetesGenerar", urlPatterns = {"/marbetesGenerar"})
public class marbetesGenerar extends HttpServlet {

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
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            /* TODO output your page here. You may use following sample code. */
            out.println("<!DOCTYPE html>");
            out.println("<html>");
            out.println("<head>");
            out.println("<title>Servlet marbetesGenerar</title>");
            out.println("</head>");
            out.println("<body>");
            out.println("<h1>Servlet marbetesGenerar at " + request.getContextPath() + "</h1>");
            out.println("</body>");
            out.println("</html>");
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

        int accion = Integer.parseInt(request.getParameter("ban"));
        switch (accion) {
            case 3:
                // Con solo el folio: proyectos donde existe, unidad, ruta sugerida y aproximado de marbetes.
                try (Connection c = BaseDatos.GENERAL.conexion()) {
                    int folio = Integer.parseInt(request.getParameter("folio").trim());
                    json(response, Map.of("proyectos", DatosFolioMarbete.buscar(c, folio)));
                } catch (NumberFormatException | NullPointerException e) {
                    json(response, Map.of("proyectos", List.of()));
                } catch (SQLException e) {
                    Logger.getLogger(marbetesGenerar.class.getName()).log(Level.SEVERE, "Marbetes: datos del folio", e);
                    response.setStatus(500);
                    json(response, Map.of("error", "No se pudieron leer los datos del folio."));
                }
                break;
            case 0:
                try {
                    int folio = Integer.parseInt(request.getParameter("folio"));
                    int Proyecto = Integer.parseInt(request.getParameter("Proyecto"));
                    Map marbeteMap = new LinkedHashMap();
                    marbetesDao marbete = new marbeteDaoImpl();
                    String nombreUnidad = marbete.nombreUnidad(folio, Proyecto);
                    System.out.println(nombreUnidad);
                    int posi = nombreUnidad.indexOf('/');
                    if (posi < 0) {
                        // Folio que no existe en ese proyecto: antes tronaba aquí y la pantalla decía "Error Contactar".
                        json(response, Map.of("unidad", "", "RF", 0, "Ct", 0));
                        break;
                    }
                    String Cantidad = nombreUnidad.substring(0, posi);
                    nombreUnidad = nombreUnidad.substring(posi + 1, nombreUnidad.length());
//                    String TipoM = nombreUnidad.substring(posi + 2, nombreUnidad.length());
                    if(nombreUnidad.contains("/RF")){
                        marbeteMap.put("unidad", nombreUnidad);
                        marbeteMap.put("RF", Cantidad);
                        marbeteMap.put("Ct", 0);
                    } else if(nombreUnidad.contains("/Cont")){
                        marbeteMap.put("unidad", nombreUnidad);
                        marbeteMap.put("Ct", Cantidad);
                        marbeteMap.put("RF", 0);
                    }else{
                        marbeteMap.put("unidad", nombreUnidad);
                        marbeteMap.put("RF", 0);
                        marbeteMap.put("Ct", 0);
                    }
                    
                    String json1;
                    json1 = new Gson().toJson(marbeteMap);
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write(json1);

                } catch (NumberFormatException | IOException e) {
                    Logger.getLogger(marbetesGenerar.class.getName()).log(Level.SEVERE, null, e);
                }
                break;
            case 1:
                try {
                    int folio = Integer.parseInt(request.getParameter("folio"));
                    int marbeteCantidad = Integer.parseInt(request.getParameter("marbetes"));
                    String unidad = request.getParameter("unidad");
                    int Proyecto = Integer.parseInt(request.getParameter("Proyecto"));
                    String ruta = request.getParameter("ruta");
                    String RutaN = request.getParameter("RutaN");
                    if (marbeteCantidad < 1 || marbeteCantidad > DatosFolioMarbete.MAXIMO) {
                        json(response, Map.of("msj", "cantidad", "error",
                                "El número de marbetes debe ser de 1 a " + DatosFolioMarbete.MAXIMO + "."));
                        break;
                    }
                    Map marbeteMap = new LinkedHashMap();
                    marbetesDao marbete = new marbeteDaoImpl();

                    System.out.println("rutaN: "+RutaN);
                    boolean guardado = marbete.insertar(unidad, folio, marbeteCantidad, Proyecto, ruta, RutaN);
                    if (guardado) {
                        marbeteMap.put("msj", "realizado");
                    } else {
                        marbeteMap.put("msj", "fallo");
                    }
                    String json1;
                    json1 = new Gson().toJson(marbeteMap);
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write(json1);

                } catch (NumberFormatException | IOException e) {
                    Logger.getLogger(marbetesGenerar.class.getName()).log(Level.SEVERE, null, e);
                }
                // Sin este break seguía al case 2 y escribía un segundo JSON: el navegador no podía leer la
                // respuesta y mostraba "Error Contactar al departamento de sistemas" aunque sí se guardara.
                break;
            case 2:
                try {
                    String Clave = request.getParameter("Clave");
                    String Lote = request.getParameter("unidad");
                    int Proyecto = Integer.parseInt(request.getParameter("Proyecto"));
               
                    Map marbeteMap = new LinkedHashMap();
                    marbetesDao marbete = new marbeteDaoImpl();
                    
                    System.out.println("Lote: "+Lote);
                  //  boolean guardado = marbete.insertar(unidad, folio, marbeteCantidad, Proyecto, ruta, RutaN);
                 //  if (guardado) {
                        marbeteMap.put("msj", "realizado");
                //    } else {
               //         marbeteMap.put("msj", "fallo");
               //     }
                    String json1;
                    json1 = new Gson().toJson(marbeteMap);
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write(json1);

                } catch (NumberFormatException | IOException e) {
                    Logger.getLogger(marbetesGenerar.class.getName()).log(Level.SEVERE, null, e);
                }    
                break;
        }

    }

    private static void json(HttpServletResponse response, Object cuerpo) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(new Gson().toJson(cuerpo));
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

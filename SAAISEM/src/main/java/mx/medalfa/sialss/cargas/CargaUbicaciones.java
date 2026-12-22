/*
 * Document   : CargaUbicaciones
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.cargas;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import mx.medalfa.sialss.catalogos.Ubicaciones;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;
import mx.medalfa.sialss.seguridad.Acceso;

/**
 * Carga del catálogo de ubicaciones (tb_ubica) con las reglas de la pantalla ({@link Ubicaciones}). Tipo, bodega,
 * estatus y clasificación aceptan número, nombre o "número - nombre" (lista de la plantilla). Una clave ya registrada
 * (sin distinguir mayúsculas, como la llave de la tabla) o repetida en el archivo se omite con aviso: la carga no
 * modifica ubicaciones, eso se hace en el catálogo.
 */
public final class CargaUbicaciones implements CargaArchivo {

    /** Las obligatorias van primero: la plantilla las marca con *. */
    static final String[] COLUMNAS = {"Clave de la ubicación", "Tipo", "Bodega", "Descripción", "Estatus", "Clasificación",
            "Sección", "Letra o pasillo", "Nivel", "Posición en el mapa", "Temporal (SÍ/NO)"};

    record Datos(ArrayList<Ubicaciones.Ubicacion> ubicaciones, int omitidos) implements Serializable {
    }

    /** Renglón de ejemplo de la plantilla: no se carga si el archivo lo trae tal cual. */
    static String[][] ejemplos() {
        return new String[][]{{"EJEMPLO-A1-N1", "1", "1", "EJEMPLO A1 NIVEL 1", "1", "2", "EJEMPLO", "A1", "1", "1", "NO"}};
    }

    private static final String SQL_CLASIFICACIONES = "SELECT 1, 'RECIBO' UNION ALL SELECT 2, 'ALMACÉN' UNION ALL SELECT 3, 'SURTIDO'";

    @Override
    public String nombre() {
        return "ubicaciones";
    }

    @Override
    public String pagina() {
        return "CargaArchivoUbicaciones.jsp";
    }

    @Override
    public Set<Acceso> accesos() {
        return Set.of(Acceso.ALMACEN);
    }

    @Override
    public void plantilla(Connection c, OutputStream salida) throws IOException, SQLException {
        Excel.plantilla(salida, "Ubicaciones", COLUMNAS, 3,
                ejemplos(),
                List.of(Excel.Bloque.lista("Tipo (columna B)", Consultas.lista(c, "SELECT F_IdTipoUbica, F_Tipo FROM tb_tipoubica ORDER BY F_IdTipoUbica"), 1),
                        Excel.Bloque.lista("Bodega (columna C)", Consultas.lista(c, "SELECT Id_Bodega, Nombre_Bodega FROM tb_bodegas ORDER BY Id_Bodega"), 2),
                        Excel.Bloque.lista("Estatus (columna E)", Consultas.lista(c, "SELECT Id_Sts_ubica, Desc_Sts FROM tb_ubicasts ORDER BY Id_Sts_ubica"), 4),
                        Excel.Bloque.lista("Clasificación (columna F)", Consultas.lista(c, SQL_CLASIFICACIONES), 5),
                        new Excel.Bloque("Ubicaciones ya registradas", Consultas.lista(c, "SELECT F_ClaUbi, F_DesUbi FROM tb_ubica ORDER BY F_ClaUbi"))),
                List.of("Carga del catálogo de ubicaciones SIALSS (tb_ubica). Un renglón por ubicación.",
                        "Obligatorias: Clave (hasta " + Ubicaciones.LARGO_CLAVE + " caracteres: letras, números, guion, guion bajo o punto, sin espacios), "
                                + "Tipo y Bodega. Tipo, Bodega, Estatus y Clasificación: elija de la lista (número - nombre) o escriba el número o el nombre.",
                        "Descripción vacía = la clave (hasta " + Ubicaciones.LARGO_DESCRIPCION + " caracteres). Estatus vacío = 1 NORMAL. "
                                + "Clasificación vacía = 1 RECIBO. Temporal: SÍ o NO (vacío = NO). Nivel de 0 a 255; posición en el mapa, número entero.",
                        "El código de barras de la ubicación lo asigna el sistema.",
                        "No se duplican: una clave ya registrada o repetida en el archivo se omite y se carga lo demás. "
                                + "Para cambiar una ubicación existente use Catálogos › Catálogo de Ubicaciones.",
                        "Máximo " + Excel.MAXIMO_RENGLONES + " renglones. Si un renglón tiene error no se carga nada: corrija el archivo y vuelva a subirlo."));
    }

    @Override
    public Revision revisar(Connection c, InputStream archivo, Usuario u) throws IOException, SQLException {
        List<Excel.Renglon> crudos;
        try {
            crudos = Excel.leer(archivo, COLUMNAS.length, Set.of(), ejemplos());
        } catch (Excel.Ilegible e) {
            return Revision.conError(e.getMessage());
        }
        // Número, nombre o "número - nombre" → número.
        Catalogo.de(c, "SELECT F_IdTipoUbica, F_Tipo FROM tb_tipoubica").normalizar(crudos, 1);
        Catalogo.de(c, "SELECT Id_Bodega, Nombre_Bodega FROM tb_bodegas").normalizar(crudos, 2);
        Catalogo.de(c, "SELECT Id_Sts_ubica, Desc_Sts FROM tb_ubicasts").normalizar(crudos, 4);
        Catalogo.de(c, SQL_CLASIFICACIONES).normalizar(crudos, 5);
        Ubicaciones.Catalogos cat = Ubicaciones.catalogos(c);
        Map<String, String> registradas = new HashMap<>();
        for (Fila f : Consultas.lista(c, "SELECT F_ClaUbi, F_DesUbi FROM tb_ubica")) {
            registradas.put(f.get(1).trim().toUpperCase(Locale.ROOT), f.get(1));
        }
        Map<String, Integer> enArchivo = new HashMap<>();
        List<String> errores = new ArrayList<>();
        ArrayList<Ubicaciones.Ubicacion> nuevas = new ArrayList<>();
        List<List<String>> muestra = new ArrayList<>();
        Omitidos omitidos = new Omitidos();
        for (Excel.Renglon cr : crudos) {
            String[] v = cr.v();
            List<String> mal = new ArrayList<>();
            Ubicaciones.Ubicacion ub = Ubicaciones.revisar(captura(v), cat, mal);
            if (ub == null) {
                errores.add("Renglón " + cr.numero() + ": " + String.join("; ", mal) + ".");
                continue;
            }
            String llave = ub.clave().toUpperCase(Locale.ROOT);
            String motivo = registradas.containsKey(llave) ? "la ubicación " + registradas.get(llave) + " ya está registrada"
                    : enArchivo.containsKey(llave) ? "se repite en el archivo (renglón " + enArchivo.get(llave) + ")" : null;
            if (motivo != null) {
                omitidos.agregar(cr.numero(), ub.clave() + ": " + motivo);
                continue;
            }
            enArchivo.put(llave, cr.numero());
            nuevas.add(ub);
            if (muestra.size() < MAX_MUESTRA) {
                muestra.add(List.of(String.valueOf(cr.numero()), ub.clave(), ub.descripcion(), cat.tipos().get(ub.tipo()),
                        cat.bodegas().get(ub.bodega()), cat.estatus().get(ub.estatus()),
                        Ubicaciones.CLASIFICACIONES.get(ub.clasificacion()), Campos.oGuion(ub.seccion()), Campos.oGuion(ub.letra()),
                        ub.nivel() == null ? "-" : String.valueOf(ub.nivel()), ub.temporal() ? "Sí" : "No"));
            }
        }
        if (!errores.isEmpty()) {
            return new Revision(errores, muestra, "", null);
        }
        if (nuevas.isEmpty()) {
            return omitidos.sinNuevos(crudos.size(), "ubicaciones nuevas");
        }
        return omitidos.valida(muestra, Texto.cuantos(nuevas.size(), "ubicación nueva", "ubicaciones nuevas") + ".",
                new Datos(nuevas, omitidos.cuantos()));
    }

    /** Columnas del archivo ({@link #COLUMNAS}) → captura. */
    static Ubicaciones.Captura captura(String[] v) {
        return new Ubicaciones.Captura(Excel.sinDecimalCero(v[0]), v[3], v[1], v[2], v[4], v[5], v[6], v[9], v[8], v[7], v[10]);
    }

    @Override
    public String aplicar(Connection c, Revision r, Usuario u) throws SQLException {
        Datos d = (Datos) r.datos();
        boolean auto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            // Alguien pudo dar de alta una de estas claves entre la revisión y la confirmación.
            List<String> claves = new ArrayList<>();
            for (Ubicaciones.Ubicacion x : d.ubicaciones()) {
                claves.add(x.clave());
            }
            List<Fila> ya = Consultas.lista(c, "SELECT F_ClaUbi FROM tb_ubica WHERE F_ClaUbi IN (" + Consultas.marcas(claves.size())
                    + ") FOR UPDATE", claves);
            if (!ya.isEmpty()) {
                throw mx.medalfa.sialss.config.ErrorBase.rechazo("Mientras revisaba el archivo se dio de alta la ubicación " + ya.get(0).get(1)
                        + ". Vuelva a revisar el archivo; no se guardó ningún cambio.");
            }
            Ubicaciones.insertar(c, d.ubicaciones());
            c.commit();
        } catch (SQLException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(auto);
        }
        return "Se cargaron " + Texto.cuantos(d.ubicaciones().size(), "ubicación", "ubicaciones") + "." + Omitidos.mensajeFinal(d.omitidos());
    }
}

/*
 * Document   : CargaRedistribucion
 * Created on : 07/12/2026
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;
import mx.medalfa.sialss.inventario.RedistribucionVarios;
import mx.medalfa.sialss.inventario.ReglasRedistribucion;
import mx.medalfa.sialss.seguridad.Acceso;

/**
 * Carga de Redistribución: mueve por Excel varias claves y lotes a otras ubicaciones, con las mismas reglas que
 * Redistribución HH ({@link RedistribucionVarios}). Todo el archivo es de un solo proyecto y ningún lote cambia de
 * proyecto (no puede ir a una ubicación propia de otro proyecto). La ubicación nueva no puede ser la misma de la que
 * sale. Si un renglón tiene error no se mueve nada. A merma, destrucción, cuarentena o resguardo el Motivo es
 * obligatorio y queda en la observación del kardex (la contraseña ya la pide toda carga al confirmar).
 */
public final class CargaRedistribucion implements CargaArchivo {

    static final String[] COLUMNAS = {"Proyecto", "Clave", "Lote", "Caducidad", "Ubicación actual", "Cantidad", "Ubicación nueva", "Motivo"};
    /** Las primeras 7 son obligatorias; Motivo solo para merma, destrucción, cuarentena y resguardo. */
    private static final int OBLIGATORIAS = 7;
    private static final Set<Integer> FECHAS = Set.of(3);
    private static final DateTimeFormatter DMA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    record Datos(ArrayList<RedistribucionVarios.Movimiento> movimientos, ArrayList<Integer> renglones, int proyecto)
            implements Serializable {
    }

    /** Renglones de ejemplo de la plantilla: no se cargan si el archivo los trae tal cual. */
    static String[][] ejemplos() {
        return new String[][]{{"1", "0104", "LOTE-EJEMPLO", "31/12/2027", "UBICACION-ACTUAL", "10", "UBICACION-NUEVA", ""}};
    }

    @Override
    public String nombre() {
        return "redistribucion";
    }

    @Override
    public String pagina() {
        return "CargaArchivoRedistribucion.jsp";
    }

    @Override
    public Set<Acceso> accesos() {
        return Set.of(Acceso.ALMACEN);
    }

    @Override
    public void plantilla(Connection c, OutputStream salida) throws IOException, SQLException {
        Excel.plantilla(salida, "Redistribucion", COLUMNAS, OBLIGATORIAS, ejemplos(),
                List.of(Excel.Bloque.lista("Proyecto (columna A)", Consultas.lista(c, "SELECT F_Id, F_DesProy FROM tb_proyectos ORDER BY F_Id"), 0)),
                List.of("Carga de Redistribución SIALSS: un renglón por movimiento (piezas de un lote que pasan de una ubicación a otra).",
                        "Las columnas con * son obligatorias. Proyecto: elija de la lista (número - nombre) o escriba el número o el nombre. Todo el archivo debe ser de un solo proyecto: "
                                + "los lotes no cambian de proyecto ni pueden ir a una ubicación propia de otro proyecto.",
                        "Clave, Lote, Caducidad (dd/mm/aaaa) y Ubicación actual identifican el lote con existencia; la ubicación se escribe con su clave "
                                + "o con su código de barras.",
                        "Cantidad: piezas enteras mayores a 0, sin pasar de lo disponible (existencia menos lo apartado en remisiones). "
                                + "Si el mismo lote sale en varios renglones, se suman.",
                        "Ubicación nueva: debe existir y no puede ser la misma de la que sale. Se aplican las mismas reglas que en Redistribución HH "
                                + "(controlados solo a ubicaciones de controlado; ACOPIO, conciliación y AT solo usuarios autorizados; nada desde MERMA-REDFRIA ni a COVID).",
                        "Motivo: obligatorio cuando la ubicación nueva es de merma, destrucción, cuarentena o resguardo (de "
                                + ReglasRedistribucion.MOTIVO_MINIMO + " a " + ReglasRedistribucion.MOTIVO_MAXIMO
                                + " letras); queda en la observación del kardex. En las demás ubicaciones puede ir vacío.",
                        "Máximo " + Excel.MAXIMO_RENGLONES + " renglones. Si un renglón tiene error no se mueve nada: corrija el archivo y vuelva a subirlo. "
                                + "Para confirmar se pide su contraseña."));
    }

    @Override
    public Revision revisar(Connection c, InputStream archivo, Usuario u) throws IOException, SQLException {
        List<Excel.Renglon> crudos;
        try {
            crudos = Excel.leer(archivo, COLUMNAS.length, FECHAS, ejemplos());
        } catch (Excel.Ilegible e) {
            return Revision.conError(e.getMessage());
        }
        Catalogo.de(c, "SELECT F_Id, F_DesProy FROM tb_proyectos").normalizar(crudos, 0); // número, nombre o "número - nombre" → número
        Map<String, String> proyectos = new HashMap<>();
        for (Fila f : Consultas.lista(c, "SELECT F_Id, F_DesProy FROM tb_proyectos")) {
            proyectos.put(f.get(1), f.get(2));
        }
        Map<String, String> insumos = new HashMap<>();
        for (Fila f : Consultas.lista(c, "SELECT F_ClaPro, F_DesPro FROM tb_medica")) {
            insumos.put(f.get(1), f.get(2));
        }
        Map<String, String> ubicaciones = new HashMap<>();
        List<String> errores = new ArrayList<>();
        ArrayList<RedistribucionVarios.Movimiento> movimientos = new ArrayList<>();
        ArrayList<Integer> renglones = new ArrayList<>();
        List<List<String>> muestra = new ArrayList<>();
        String proyectoArchivo = null;
        int renglonProyecto = 0;
        for (Excel.Renglon cr : crudos) {
            String[] v = cr.v();
            List<String> mal = new ArrayList<>();
            String proyecto = Excel.sinDecimalCero(v[0] == null ? "" : v[0].trim());
            if (proyecto.isEmpty()) {
                mal.add("falta el proyecto");
            } else if (!proyectos.containsKey(proyecto)) {
                mal.add("el proyecto " + proyecto + " no existe (hoja Catálogos)");
            } else if (proyectoArchivo == null) {
                proyectoArchivo = proyecto;
                renglonProyecto = cr.numero();
            } else if (!proyectoArchivo.equals(proyecto)) {
                mal.add("es del proyecto " + proyecto + " · " + proyectos.get(proyecto) + " y el archivo es del proyecto "
                        + proyectoArchivo + " · " + proyectos.get(proyectoArchivo) + " (renglón " + renglonProyecto
                        + "): todo el archivo debe ser de un solo proyecto");
            }
            String clave = null;
            if (v[1] == null || v[1].isBlank()) {
                mal.add("falta la clave");
            } else {
                clave = Claves.resolver(v[1], insumos);
                if (clave == null) {
                    mal.add("la clave " + v[1].trim() + " no existe");
                }
            }
            String lote = Campos.obligatorio(v[2], 150, "el lote", mal);
            LocalDate caducidad = Excel.fecha(v[3], "la caducidad", true, mal);
            String actual = null;
            if (v[4] == null || v[4].isBlank()) {
                mal.add("falta la ubicación actual");
            } else {
                actual = RedistribucionVarios.resolverUbicacion(c, v[4], ubicaciones);
                if (actual == null) {
                    mal.add("la ubicación actual \"" + v[4].trim() + "\" no existe");
                }
            }
            int cantidad = Excel.cantidad(v[5], "la cantidad", mal);
            String nueva = v[6] == null ? "" : v[6].trim();
            String motivo = v[7] == null ? "" : v[7].trim();
            if (nueva.isEmpty()) {
                mal.add("falta la ubicación nueva");
            }
            if (mal.isEmpty()) {
                List<Fila> l = Consultas.lista(c, "SELECT F_IdLote FROM tb_lote WHERE F_ClaPro = ? AND F_ClaLot = ? AND F_FecCad = ? "
                        + "AND F_Ubica = ? AND F_Proyecto = ? AND F_ExiLot > 0 ORDER BY F_IdLote",
                        clave, lote, caducidad, actual, Integer.valueOf(proyecto));
                if (l.isEmpty()) {
                    mal.add("no hay existencia de la clave " + clave + " lote " + lote + " con caducidad " + DMA.format(caducidad)
                            + " en " + actual + " para el proyecto " + proyecto);
                } else if (l.size() > 1) {
                    mal.add("hay " + l.size() + " registros de ese lote en " + actual + " (folios distintos): muévalo desde la pantalla "
                            + "Redistribución HH, donde se elige cada uno");
                } else {
                    movimientos.add(new RedistribucionVarios.Movimiento(l.get(0).entero(1), cantidad, nueva, motivo));
                    renglones.add(cr.numero());
                    if (muestra.size() < MAX_MUESTRA) {
                        muestra.add(List.of(String.valueOf(cr.numero()), proyecto + " · " + proyectos.get(proyecto), clave,
                                insumos.get(clave), lote, DMA.format(caducidad), actual, String.valueOf(cantidad), nueva, motivo));
                    }
                }
            }
            if (!mal.isEmpty()) {
                errores.add("Renglón " + cr.numero() + ": " + String.join("; ", mal) + ".");
            }
        }
        if (!movimientos.isEmpty()) {
            // Reglas de la redistribución (origen, ubicación nueva, controlados, proyecto, disponible) de los renglones
            // que sí identificaron su lote, aunque otros tengan error: así se ven todos los errores de una vez.
            RedistribucionVarios.Revision r = RedistribucionVarios.revisar(c, movimientos, renglones, "Renglón", u.usuario(),
                    Integer.valueOf(proyectoArchivo), false);
            errores.addAll(r.errores());
            errores.sort(java.util.Comparator.comparingInt(CargaRedistribucion::numeroDeRenglon));
        }
        if (!errores.isEmpty()) {
            return new Revision(errores, muestra, "", null);
        }
        int piezas = movimientos.stream().mapToInt(RedistribucionVarios.Movimiento::cantidad).sum();
        return new Revision(errores, muestra, Texto.cuantos(movimientos.size(), "movimiento", "movimientos") + " del proyecto "
                + proyectoArchivo + " · " + proyectos.get(proyectoArchivo) + ", " + Texto.cuantos(piezas, "pieza", "piezas") + ".",
                new Datos(movimientos, renglones, Integer.parseInt(proyectoArchivo)));
    }

    /** "Renglón 12: …" → 12 (para ordenar los errores). */
    static int numeroDeRenglon(String error) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^Renglón (\\d+)").matcher(error);
        return m.find() ? Integer.parseInt(m.group(1)) : Integer.MAX_VALUE;
    }

    @Override
    public String aplicar(Connection c, Revision r, Usuario u) throws SQLException {
        Datos d = (Datos) r.datos();
        return RedistribucionVarios.aplicar(c, d.movimientos(), d.renglones(), "Renglón", u.usuario(), d.proyecto());
    }
}

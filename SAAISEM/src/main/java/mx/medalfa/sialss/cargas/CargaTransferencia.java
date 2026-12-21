/*
 * Document   : CargaTransferencia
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
import mx.medalfa.sialss.inventario.ReglasTransferencia;
import mx.medalfa.sialss.inventario.TransferenciaProyectos;
import mx.medalfa.sialss.seguridad.Acceso;

/**
 * Carga de Transferencia entre Proyectos: pasa por Excel lotes de un proyecto a otro con las mismas reglas que la
 * pantalla ({@link TransferenciaProyectos}): proyecto nuevo distinto, clave en el catálogo del proyecto nuevo, ubicación
 * que no sea propia de otro proyecto, disponible y motivo (5 a 100 letras, va al kardex). Cada lote recibe un folio de
 * lote nuevo. Si un renglón tiene error no se transfiere nada. La contraseña la pide toda carga al confirmar.
 */
public final class CargaTransferencia implements CargaArchivo {

    static final String[] COLUMNAS = {"Proyecto actual", "Clave", "Lote", "Caducidad", "Ubicación actual", "Cantidad",
            "Proyecto nuevo", "Motivo", "Ubicación nueva"};
    /** Las primeras 8 son obligatorias; Ubicación nueva vacía = se queda en la ubicación actual. */
    private static final int OBLIGATORIAS = 8;
    private static final Set<Integer> FECHAS = Set.of(3);
    private static final DateTimeFormatter DMA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    record Datos(ArrayList<TransferenciaProyectos.Movimiento> movimientos, ArrayList<Integer> renglones) implements Serializable {
    }

    static String[][] ejemplos() {
        return new String[][]{{"1", "0104", "LOTE-EJEMPLO", "31/12/2027", "UBICACION-ACTUAL", "10", "2", "MOTIVO DE EJEMPLO", ""}};
    }

    @Override
    public String nombre() {
        return "transferencia";
    }

    @Override
    public String pagina() {
        return "CargaArchivoTransferencia.jsp";
    }

    @Override
    public Set<Acceso> accesos() {
        return Set.of(Acceso.ALMACEN);
    }

    @Override
    public void plantilla(Connection c, OutputStream salida) throws IOException, SQLException {
        Excel.plantilla(salida, "Transferencia", COLUMNAS, OBLIGATORIAS, ejemplos(),
                List.of(Excel.Bloque.lista("Proyecto (columnas A y G)", Consultas.lista(c, "SELECT F_Id, F_DesProy FROM tb_proyectos ORDER BY F_Id"), 0, 6)),
                List.of("Carga de Transferencia entre Proyectos SIALSS: un renglón por lote que pasa de un proyecto a otro.",
                        "Las columnas con * son obligatorias. Proyecto actual y Proyecto nuevo: elija de la lista (número - nombre) o escriba el número o el nombre; deben ser distintos.",
                        "Proyecto actual, Clave, Lote, Caducidad (dd/mm/aaaa) y Ubicación actual identifican el lote con existencia; la ubicación "
                                + "se escribe con su clave o su código de barras.",
                        "Cantidad: piezas enteras mayores a 0, sin pasar de lo disponible (existencia menos lo apartado en remisiones). "
                                + "Si el mismo lote sale en varios renglones, se suman.",
                        "La clave debe estar en el catálogo del proyecto nuevo. Cada lote transferido recibe un folio de lote nuevo.",
                        "Motivo: de " + ReglasTransferencia.MOTIVO_MINIMO + " a " + ReglasTransferencia.MOTIVO_MAXIMO
                                + " letras; queda en la observación del kardex (salida concepto 60 y entrada concepto 9).",
                        "Ubicación nueva: vacía = el lote se queda en la ubicación que tiene. No puede ser una ubicación propia de otro proyecto "
                                + "(por ejemplo la del proyecto anterior); se aplican las mismas reglas que en Redistribución HH.",
                        "Máximo " + Excel.MAXIMO_RENGLONES + " renglones. Si un renglón tiene error no se transfiere nada: corrija el archivo y "
                                + "vuelva a subirlo. Para confirmar se pide su contraseña."));
    }

    @Override
    public Revision revisar(Connection c, InputStream archivo, Usuario u) throws IOException, SQLException {
        List<Excel.Renglon> crudos;
        try {
            crudos = Excel.leer(archivo, COLUMNAS.length, FECHAS, ejemplos());
        } catch (Excel.Ilegible e) {
            return Revision.conError(e.getMessage());
        }
        Catalogo proyectosCat = Catalogo.de(c, "SELECT F_Id, F_DesProy FROM tb_proyectos"); // número, nombre o "número - nombre" → número
        proyectosCat.normalizar(crudos, 0);
        proyectosCat.normalizar(crudos, 6);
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
        ArrayList<TransferenciaProyectos.Movimiento> movimientos = new ArrayList<>();
        ArrayList<Integer> renglones = new ArrayList<>();
        List<List<String>> muestra = new ArrayList<>();
        for (Excel.Renglon cr : crudos) {
            String[] v = cr.v();
            List<String> mal = new ArrayList<>();
            String actualProy = proyecto(v[0], "el proyecto actual", proyectos, mal);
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
            String nuevoProy = proyecto(v[6], "el proyecto nuevo", proyectos, mal);
            String motivo = v[7] == null ? "" : v[7].trim();
            if (motivo.isEmpty()) {
                mal.add("falta el motivo");
            }
            String nueva = v[8] == null ? "" : v[8].trim();
            if (mal.isEmpty()) {
                List<Fila> l = Consultas.lista(c, "SELECT F_IdLote FROM tb_lote WHERE F_ClaPro = ? AND F_ClaLot = ? AND F_FecCad = ? "
                        + "AND F_Ubica = ? AND F_Proyecto = ? AND F_ExiLot > 0 ORDER BY F_IdLote",
                        clave, lote, caducidad, actual, Integer.valueOf(actualProy));
                if (l.isEmpty()) {
                    mal.add("no hay existencia de la clave " + clave + " lote " + lote + " con caducidad " + DMA.format(caducidad)
                            + " en " + actual + " para el proyecto " + actualProy);
                } else if (l.size() > 1) {
                    mal.add("hay " + l.size() + " registros de ese lote en " + actual + " (folios distintos): transfiéralo desde la "
                            + "pantalla Transferencia entre Proyectos, donde se elige cada uno");
                } else {
                    movimientos.add(new TransferenciaProyectos.Movimiento(l.get(0).entero(1), cantidad, Integer.parseInt(nuevoProy),
                            nueva, motivo));
                    renglones.add(cr.numero());
                    if (muestra.size() < MAX_MUESTRA) {
                        muestra.add(List.of(String.valueOf(cr.numero()), clave, insumos.get(clave), lote, DMA.format(caducidad),
                                actualProy + " · " + proyectos.get(actualProy), nuevoProy + " · " + proyectos.get(nuevoProy),
                                nueva.isEmpty() ? actual + " (la misma)" : actual + " → " + nueva, String.valueOf(cantidad), motivo));
                    }
                }
            }
            if (!mal.isEmpty()) {
                errores.add("Renglón " + cr.numero() + ": " + String.join("; ", mal) + ".");
            }
        }
        if (!movimientos.isEmpty()) {
            // Reglas de la transferencia de los renglones que sí identificaron su lote, aunque otros tengan error.
            TransferenciaProyectos.Revision r = TransferenciaProyectos.revisar(c, movimientos, renglones, "Renglón", u.usuario(), false);
            errores.addAll(r.errores());
            errores.sort(java.util.Comparator.comparingInt(CargaRedistribucion::numeroDeRenglon));
        }
        if (!errores.isEmpty()) {
            return new Revision(errores, muestra, "", null);
        }
        int piezas = movimientos.stream().mapToInt(TransferenciaProyectos.Movimiento::cantidad).sum();
        return new Revision(errores, muestra, Texto.cuantos(movimientos.size(), "transferencia", "transferencias") + ", "
                + Texto.cuantos(piezas, "pieza", "piezas") + ". Cada lote recibe un folio de lote nuevo.",
                new Datos(movimientos, renglones));
    }

    /** Número de proyecto del renglón (sin ".0"), o null con el error. */
    private static String proyecto(String valor, String que, Map<String, String> proyectos, List<String> mal) {
        String p = Excel.sinDecimalCero(valor == null ? "" : valor.trim());
        if (p.isEmpty()) {
            mal.add("falta " + que);
            return null;
        }
        if (!proyectos.containsKey(p)) {
            mal.add(que + " " + p + " no existe (hoja Catálogos)");
            return null;
        }
        return p;
    }

    @Override
    public String aplicar(Connection c, Revision r, Usuario u) throws SQLException {
        Datos d = (Datos) r.datos();
        return TransferenciaProyectos.aplicar(c, d.movimientos(), d.renglones(), "Renglón", u.usuario());
    }
}

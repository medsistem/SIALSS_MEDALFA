/*
 * Document   : UbicacionesDevolucion
 * Created on : 01/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package Develuciones;

import java.util.ArrayList;
import java.util.List;
import modelos.UbicaDevFactura;

/**
 * Ubicaciones a las que puede regresar el producto de una devolución de remisión.
 * Antes se leían de la tabla tb_ubicadevfactura (2 renglones fijos, sin pantalla para cambiarlos);
 * la tabla se eliminó (despliegue/tablas_borrar.sql) y los valores quedan aquí, iguales:
 * <ul>
 * <li>1 = UBICACION DE ORIGEN: el producto regresa a la ubicación original del lote.</li>
 * <li>2 = INCIDENCIAS_REMISIONES: el producto se manda a la ubicación INCIDENCIAS_REMISIONES.</li>
 * </ul>
 */
public final class UbicacionesDevolucion {

    /** Id que significa "regresar a la ubicación original del lote". */
    public static final int ORIGEN = 1;
    /** Id de la ubicación de incidencias de remisiones. */
    public static final int INCIDENCIAS = 2;

    private static final int[] IDS = {ORIGEN, INCIDENCIAS};
    private static final String[] CLAVES = {"UBICACION DE ORIGEN", "INCIDENCIAS_REMISIONES"};

    private UbicacionesDevolucion() {
    }

    /** Lista para el combo de la pantalla, en el mismo orden que antes (por id). */
    public static List<UbicaDevFactura> lista() {
        List<UbicaDevFactura> lista = new ArrayList<>();
        for (int i = 0; i < IDS.length; i++) {
            UbicaDevFactura u = new UbicaDevFactura();
            u.setId(IDS[i]);
            u.setF_claUbi(CLAVES[i]);
            u.setEstatus("1");
            lista.add(u);
        }
        return lista;
    }

    /** Clave de ubicación (F_ClaUbi) del id recibido, o null si el id no existe. */
    public static String claveUbicacion(String id) {
        if (id == null) {
            return null;
        }
        for (int i = 0; i < IDS.length; i++) {
            if (String.valueOf(IDS[i]).equals(id.trim())) {
                return CLAVES[i];
            }
        }
        return null;
    }
}

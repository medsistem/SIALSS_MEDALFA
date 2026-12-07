/*
 * Document   : ReglasTransferencia
 * Created on : 07/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import java.util.Map;

/**
 * Reglas de la Transferencia entre Proyectos (Almacén › Inventario), sin base de datos. Una transferencia saca piezas
 * de un lote de un proyecto y las pone en un lote nuevo del otro proyecto, con folio de lote nuevo (F_FolLot) para que
 * los reportes no mezclen los dos proyectos. La ubicación puede quedarse igual (es lo que se propone) o cambiar.
 */
public final class ReglasTransferencia {

    /** Kardex: salida del proyecto anterior y entrada al nuevo (tb_coninv). */
    public static final int CONCEPTO_SALIDA = 60;
    public static final int CONCEPTO_ENTRADA = 9;

    /** El motivo va a tb_movinv.F_Comentarios, varchar(100). */
    public static final int MOTIVO_MINIMO = ReglasRedistribucion.MOTIVO_MINIMO;
    public static final int MOTIVO_MAXIMO = ReglasRedistribucion.MOTIVO_MAXIMO;

    private ReglasTransferencia() {
    }

    /** ¿El motivo sirve? null si sí; si no, por qué. Es obligatorio en toda transferencia. */
    public static String motivoInvalido(String motivo) {
        String m = motivo == null ? "" : motivo.trim();
        if (m.isEmpty()) {
            return "falta el motivo de la transferencia";
        }
        if (m.length() < MOTIVO_MINIMO) {
            return "el motivo debe tener al menos " + MOTIVO_MINIMO + " letras";
        }
        if (m.length() > MOTIVO_MAXIMO) {
            return "el motivo tiene " + m.length() + " letras; el máximo es " + MOTIVO_MAXIMO;
        }
        return null;
    }

    /** ¿Puede ir al proyecto nuevo? null si sí. {@code nombreNuevo} null = el proyecto no existe. */
    public static String motivoProyecto(int proyectoActual, int proyectoNuevo, String nombreNuevo) {
        if (nombreNuevo == null) {
            return "el proyecto " + proyectoNuevo + " no existe";
        }
        if (proyectoActual == proyectoNuevo) {
            return "ya es del proyecto " + nombreNuevo + ": elija otro proyecto";
        }
        return null;
    }

    /** La clave debe estar en el catálogo del proyecto nuevo (tb_medica, columna F_Campo del proyecto). */
    public static String motivoCatalogo(boolean enCatalogo, String clave, String nombreNuevo) {
        return enCatalogo ? null : "la clave " + clave + " no está en el catálogo del proyecto " + nombreNuevo;
    }

    /**
     * La ubicación donde queda el lote no puede ser propia de otro proyecto (ABR, ABR-APE, ABR-RF y sus "nueva_").
     * Por ejemplo, si se deja en la ubicación propia del proyecto anterior, hay que elegir otra.
     */
    public static String motivoUbicacion(String ubicacion, int proyectoNuevo, String nombreNuevo, Map<String, Integer> abreviaturas) {
        Integer dueno = ReglasRedistribucion.proyectoDeUbicacion(ubicacion, abreviaturas);
        if (dueno != null && dueno != proyectoNuevo) {
            return ubicacion + " es una ubicación de otro proyecto: elija una del proyecto " + nombreNuevo + " o una general";
        }
        return null;
    }
}

/*
 * Document   : ReglasInventario
 * Created on : 08/12/2026
 * Author     : sistemas_cedis
 * Updated on : 08/12/2026
 */
package mx.medalfa.sialss.inventario.fisico;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reglas del inventario físico y cíclico que no dependen de la base (se prueban en ReglasInventarioTest).
 * <ul>
 *   <li>Criterios: TODO (inventario total) o, para un cíclico, UBICACION (prefijos), CLAVE (lista), ABC (clases) y
 *       AZAR (n ubicaciones).</li>
 *   <li>Segundo conteo: si |conteo − sistema| pasa la tolerancia, otra persona vuelve a contar la ubicación.</li>
 *   <li>Valor final: el segundo conteo si lo hay; si no, el primero.</li>
 *   <li>ABC por rotación: piezas que salieron en los últimos {@link #DIAS_ROTACION} días; A hasta el 80 % acumulado,
 *       B hasta el 95 %, C el resto. Frecuencia de conteo: A cada 30 días, B cada 90, C cada 180.</li>
 * </ul>
 */
public final class ReglasInventario {

    public static final String TOTAL = "TOTAL";
    public static final String CICLICO = "CICLICO";
    public static final List<String> CRITERIOS = List.of("TODO", "UBICACION", "CLAVE", "ABC", "AZAR");

    public static final String ABIERTO = "ABIERTO";
    public static final String AJUSTADO = "AJUSTADO";
    public static final String CANCELADO = "CANCELADO";
    public static final String PENDIENTE = "PENDIENTE";
    public static final String CONTADA = "CONTADA";

    /** tb_coninv: 13 ENTRADA AJUSTE INVENTARIO y 68 SALIDA AJUSTE INVENTARIO. */
    public static final int CONCEPTO_ENTRADA = 13;
    public static final int CONCEPTO_SALIDA = 68;
    /** Salidas que no cuentan como rotación (ajustes, transferencias y redistribución). */
    public static final List<Integer> SALIDAS_SIN_ROTACION = List.of(53, 60, 68, 1000);

    public static final int DIAS_ROTACION = 180;
    public static final int MAX_UBICACIONES = 3000;
    public static final int MAX_TOLERANCIA = 100000;
    public static final int MAX_CANTIDAD = 9_999_999;
    public static final int MAX_FILTROS = 200;

    private ReglasInventario() {
    }

    /** TOTAL si se cuenta todo el almacén; si no, CICLICO. */
    public static String tipo(String criterio) {
        return "TODO".equals(criterio) ? TOTAL : CICLICO;
    }

    /** Error del plan o null si está bien. {@code filtro} ya viene separado en elementos. */
    public static String motivoPlan(String criterio, List<String> filtro, String descripcion, int tolerancia, int azar,
                                    LocalDate fecha, LocalDate hoy) {
        if (criterio == null || !CRITERIOS.contains(criterio)) {
            return "Elija el criterio del inventario.";
        }
        String d = descripcion == null ? "" : descripcion.trim();
        if (d.length() < 5 || d.length() > 150) {
            return "La descripción debe tener de 5 a 150 letras.";
        }
        if (tolerancia < 0 || tolerancia > MAX_TOLERANCIA) {
            return "La tolerancia debe ser de 0 a " + MAX_TOLERANCIA + " piezas.";
        }
        if (fecha == null) {
            return "Escriba la fecha programada.";
        }
        if (fecha.isBefore(hoy)) {
            return "La fecha programada no puede ser anterior a hoy.";
        }
        switch (criterio) {
            case "UBICACION" -> {
                if (filtro.isEmpty()) {
                    return "Escriba al menos un prefijo de ubicación (por ejemplo MDE-3 o PS7).";
                }
            }
            case "CLAVE" -> {
                if (filtro.isEmpty()) {
                    return "Escriba al menos una clave.";
                }
            }
            case "ABC" -> {
                if (filtro.isEmpty() || !filtro.stream().allMatch(c -> c.equals("A") || c.equals("B") || c.equals("C"))) {
                    return "Elija las clases a contar (A, B o C).";
                }
            }
            case "AZAR" -> {
                if (azar < 1 || azar > MAX_UBICACIONES) {
                    return "El número de ubicaciones al azar debe ser de 1 a " + MAX_UBICACIONES + ".";
                }
            }
            default -> {
            }
        }
        if (filtro.size() > MAX_FILTROS) {
            return "Son " + filtro.size() + " elementos en el filtro; el máximo es " + MAX_FILTROS + ".";
        }
        return null;
    }

    /**
     * Separa un filtro escrito por el usuario (comas, punto y coma o renglones), sin vacíos ni repetidos. Solo letras,
     * números, espacio, punto, guion y guion bajo (máx. 40 cada uno): lo demás se descarta.
     */
    public static List<String> separar(String texto) {
        Set<String> r = new LinkedHashSet<>();
        if (texto == null) {
            return new ArrayList<>();
        }
        for (String s : texto.split("[,;\\r\\n]+")) {
            String t = s.trim().toUpperCase();
            if (!t.isEmpty() && t.length() <= 40 && t.matches("[A-Z0-9 ._\\-ÑÁÉÍÓÚ]+")) {
                r.add(t);
            }
        }
        return new ArrayList<>(r);
    }

    /** Escapa % y _ para usar el prefijo en un LIKE. */
    public static String prefijoLike(String prefijo) {
        return prefijo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    public static boolean pideSegundoConteo(int sistema, int conteo, int tolerancia) {
        return Math.abs(conteo - sistema) > tolerancia;
    }

    /** Valor final del renglón: segundo conteo si lo hay; si no, el primero (null = sin contar). */
    public static Integer valorFinal(Integer conteo1, Integer conteo2) {
        return conteo2 != null ? conteo2 : conteo1;
    }

    /** El segundo conteo lo hace otra persona. Error o null. */
    public static String motivoSegundoContador(String primerContador, String usuario) {
        if (primerContador != null && primerContador.equalsIgnoreCase(usuario)) {
            return "El segundo conteo de esta ubicación lo debe hacer otra persona (el primero lo hizo " + primerContador + ").";
        }
        return null;
    }

    public static String motivoCantidad(int cantidad) {
        if (cantidad < 0) {
            return "la cantidad no puede ser negativa";
        }
        if (cantidad > MAX_CANTIDAD) {
            return "la cantidad es demasiado grande";
        }
        return null;
    }

    /** Motivo del ajuste o de la cancelación: 5 a 200 letras. Error o null. */
    public static String motivoTexto(String motivo) {
        String m = motivo == null ? "" : motivo.trim();
        if (m.length() < 5 || m.length() > 200) {
            return "Escriba el motivo (de 5 a 200 letras).";
        }
        return null;
    }

    /**
     * Clasificación ABC por rotación. Se ordena de mayor a menor; A mientras el acumulado anterior sea menor al 80 %,
     * B menor al 95 %, C el resto. Sin salidas = C. El orden del mapa devuelto es el de rotación.
     */
    public static Map<String, Character> clasificarAbc(Map<String, Long> piezas) {
        Map<String, Character> r = new LinkedHashMap<>();
        long total = piezas.values().stream().mapToLong(v -> Math.max(0, v)).sum();
        List<Map.Entry<String, Long>> orden = new ArrayList<>(piezas.entrySet());
        orden.sort(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()));
        long acumulado = 0;
        for (Map.Entry<String, Long> e : orden) {
            long v = Math.max(0, e.getValue());
            char clase;
            if (v == 0 || total == 0) {
                clase = 'C';
            } else if (acumulado * 100 < total * 80L) {
                clase = 'A';
            } else if (acumulado * 100 < total * 95L) {
                clase = 'B';
            } else {
                clase = 'C';
            }
            r.put(e.getKey(), clase);
            acumulado += v;
        }
        return r;
    }

    public static int frecuenciaDias(char clase) {
        return switch (clase) {
            case 'A' -> 30;
            case 'B' -> 90;
            default -> 180;
        };
    }

    /** Fecha en que toca volver a contar la clave (null = nunca se ha contado: toca ya). */
    public static LocalDate vence(char clase, LocalDate ultimoConteo) {
        return ultimoConteo == null ? null : ultimoConteo.plusDays(frecuenciaDias(clase));
    }

    public static boolean vencido(char clase, LocalDate ultimoConteo, LocalDate hoy) {
        LocalDate v = vence(clase, ultimoConteo);
        return v == null || !v.isAfter(hoy);
    }

    /** Porcentaje de renglones sin diferencia, con un decimal. Sin renglones = 100. */
    public static double exactitud(int renglones, int sinDiferencia) {
        if (renglones <= 0) {
            return 100.0;
        }
        return Math.round(sinDiferencia * 1000.0 / renglones) / 10.0;
    }
}

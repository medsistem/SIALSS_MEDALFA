/*
 * Document   : ReglasCita
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.citas;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reglas de la agenda de citas de entrega de proveedores, sin base de datos (para probarlas):
 * <ul>
 * <li>Días hábiles: lunes a viernes, sin feriados oficiales (Ley Federal del Trabajo, art. 74) ni los días inhábiles
 * que se den de alta en tb_cita_inhabil.</li>
 * <li>Horario de recepción de 8:00 a 17:00 en bloques de 30 minutos; la cita debe terminar a más tardar a las 17:00.</li>
 * <li>Fecha propuesta de cada entrega: las entregas de la OC (F_Priori) se reparten entre la fecha de la OC y su
 * fecha de entrega (F_FecSur); la última cae en la fecha de entrega. Nunca se propone después del vencimiento si
 * hay días hábiles antes.</li>
 * <li>Duración: la del vehículo (tráiler 2 h, camioneta de 1 t media hora...), redondeada a bloques de 30 minutos.
 * El vehículo se sugiere por las piezas de la entrega.</li>
 * <li>Dos citas no se cruzan, salvo que quien agenda lo acepte.</li>
 * </ul>
 */
public final class ReglasCita {

    public static final LocalTime INICIO = LocalTime.of(8, 0);
    public static final LocalTime FIN = LocalTime.of(17, 0);
    public static final int PASO = 30;
    public static final int MINUTOS_MAX = (int) ChronoUnit.MINUTES.between(INICIO, FIN);
    /** Cuántos días hábiles hacia adelante se buscan horarios libres. */
    public static final int DIAS_BUSQUEDA = 30;

    public record Vehiculo(int id, String nombre, int minutos, Integer piezasMax) {
    }

    /** Una cita ya agendada (para revisar cruces). */
    public record Ocupado(int idCita, LocalDate fecha, LocalTime inicio, LocalTime fin, String etiqueta) {

        boolean cruza(LocalTime ini, LocalTime fn) {
            return ini.isBefore(fin) && inicio.isBefore(fn);
        }
    }

    /** Un horario propuesto. */
    public record Opcion(LocalDate fecha, LocalTime inicio, LocalTime fin) {
    }

    private ReglasCita() {
    }

    // ---------------------------------------------------------------- días hábiles

    /** Feriados obligatorios de la Ley Federal del Trabajo (art. 74) del año. */
    public static Set<LocalDate> feriadosOficiales(int anio) {
        Set<LocalDate> s = new HashSet<>();
        s.add(LocalDate.of(anio, 1, 1));
        s.add(LocalDate.of(anio, 2, 1).with(TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY)));
        s.add(LocalDate.of(anio, 3, 1).with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.MONDAY)));
        s.add(LocalDate.of(anio, 5, 1));
        s.add(LocalDate.of(anio, 9, 16));
        s.add(LocalDate.of(anio, 11, 1).with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.MONDAY)));
        s.add(LocalDate.of(anio, 12, 25));
        if (anio >= 2024 && (anio - 2024) % 6 == 0) {
            s.add(LocalDate.of(anio, 10, 1));   // transmisión del Poder Ejecutivo Federal
        }
        return s;
    }

    /** Nombre del feriado oficial, o null si no lo es. */
    public static String feriado(LocalDate d) {
        if (!feriadosOficiales(d.getYear()).contains(d)) {
            return null;
        }
        return switch (d.getMonthValue()) {
            case 1 -> "Año Nuevo";
            case 2 -> "Día de la Constitución";
            case 3 -> "Natalicio de Benito Juárez";
            case 5 -> "Día del Trabajo";
            case 9 -> "Día de la Independencia";
            case 10 -> "Transmisión del Poder Ejecutivo";
            case 11 -> "Día de la Revolución";
            default -> "Navidad";
        };
    }

    /** ¿Se reciben entregas ese día? {@code inhabiles} = días de tb_cita_inhabil. */
    public static boolean habil(LocalDate d, Collection<LocalDate> inhabiles) {
        DayOfWeek w = d.getDayOfWeek();
        return w != DayOfWeek.SATURDAY && w != DayOfWeek.SUNDAY && feriado(d) == null
                && (inhabiles == null || !inhabiles.contains(d));
    }

    /** El mismo día si es hábil; si no, el siguiente hábil. */
    public static LocalDate siguienteHabil(LocalDate d, Collection<LocalDate> inhabiles) {
        LocalDate x = d;
        while (!habil(x, inhabiles)) {
            x = x.plusDays(1);
        }
        return x;
    }

    /** El mismo día si es hábil; si no, el hábil anterior. */
    public static LocalDate anteriorHabil(LocalDate d, Collection<LocalDate> inhabiles) {
        LocalDate x = d;
        while (!habil(x, inhabiles)) {
            x = x.minusDays(1);
        }
        return x;
    }

    // ---------------------------------------------------------------- fecha de cada entrega

    /**
     * Fecha propuesta para la entrega {@code numero} (1..entregas): reparte las entregas entre la fecha de la OC y su
     * fecha de entrega; la última cae en la fecha de entrega. Se mueve al hábil siguiente, o al anterior si con eso
     * rebasaría el vencimiento (o la fecha de entrega cuando no hay vencimiento).
     */
    public static LocalDate fechaObjetivo(LocalDate fechaOC, LocalDate fechaEntrega, LocalDate vencimiento, int entregas,
                                          int numero, Collection<LocalDate> inhabiles) {
        LocalDate desde = fechaOC != null ? fechaOC : fechaEntrega;
        LocalDate hasta = fechaEntrega != null ? fechaEntrega : desde;
        if (desde == null) {
            throw new IllegalArgumentException("La orden no tiene fecha.");
        }
        if (hasta.isBefore(desde)) {
            hasta = desde;
        }
        int n = Math.max(1, entregas);
        int k = Math.min(Math.max(1, numero), n);
        long dias = ChronoUnit.DAYS.between(desde, hasta);
        LocalDate bruta = desde.plusDays((long) Math.ceil((double) k * dias / n));
        LocalDate limite = vencimiento != null && !vencimiento.isBefore(hasta) ? vencimiento : hasta;
        LocalDate d = siguienteHabil(bruta, inhabiles);
        if (d.isAfter(limite)) {
            LocalDate antes = anteriorHabil(bruta, inhabiles);
            if (!antes.isBefore(desde)) {
                d = antes;
            }
        }
        return d;
    }

    // ---------------------------------------------------------------- duración y vehículo

    /** Minutos redondeados hacia arriba a bloques de 30, entre 30 y 540 (todo el horario). */
    public static int minutos(int minutos) {
        int m = Math.max(PASO, minutos);
        m = (int) Math.ceil((double) m / PASO) * PASO;
        return Math.min(m, MINUTOS_MAX);
    }

    /** El primer vehículo (de menor a mayor tiempo) en el que caben las piezas; si ninguno, el más grande. */
    public static Vehiculo vehiculoSugerido(List<Vehiculo> vehiculos, long piezas) {
        Vehiculo mayor = null;
        for (Vehiculo v : vehiculos.stream().sorted((a, b) -> Integer.compare(a.minutos(), b.minutos())).toList()) {
            if (v.piezasMax() == null || piezas <= v.piezasMax()) {
                return v;
            }
            mayor = v;
        }
        return mayor;
    }

    /** Piezas estimadas de cada entrega que falta: lo pendiente entre las entregas que faltan. */
    public static long piezasPorEntrega(long pendientes, int entregasRestantes) {
        if (pendientes <= 0) {
            return 0;
        }
        return (long) Math.ceil((double) pendientes / Math.max(1, entregasRestantes));
    }

    // ---------------------------------------------------------------- horarios

    /** ¿La cita empieza en un bloque de 30 minutos y queda dentro de 8:00 a 17:00? */
    public static boolean dentroDeHorario(LocalTime inicio, int minutos) {
        if (inicio == null || inicio.getMinute() % PASO != 0 || inicio.getSecond() != 0 || inicio.isBefore(INICIO)) {
            return false;
        }
        return !inicio.plusMinutes(minutos).isAfter(FIN) && inicio.plusMinutes(minutos).isAfter(inicio);
    }

    /** Citas del día que se cruzan con el horario, sin contar la cita {@code excluir} (la que se reprograma). */
    public static List<Ocupado> cruces(List<Ocupado> delDia, LocalTime inicio, LocalTime fin, Integer excluir) {
        List<Ocupado> l = new ArrayList<>();
        for (Ocupado o : delDia) {
            if ((excluir == null || o.idCita() != excluir) && o.cruza(inicio, fin)) {
                l.add(o);
            }
        }
        return l;
    }

    /** Inicios libres del día para una cita de {@code minutos}, desde {@code desde} (null = 8:00). */
    public static List<LocalTime> huecos(List<Ocupado> delDia, int minutos, LocalTime desde, Integer excluir) {
        List<LocalTime> l = new ArrayList<>();
        for (LocalTime t = INICIO; !t.plusMinutes(minutos).isAfter(FIN); t = t.plusMinutes(PASO)) {
            if ((desde == null || !t.isBefore(desde)) && cruces(delDia, t, t.plusMinutes(minutos), excluir).isEmpty()) {
                l.add(t);
            }
            if (t.plusMinutes(PASO).isBefore(t)) {
                break;
            }
        }
        return l;
    }

    /** Primer bloque de 30 minutos que empieza en o después de {@code ahora}. */
    public static LocalTime siguienteBloque(LocalTime ahora) {
        int m = ahora.getHour() * 60 + ahora.getMinute() + (ahora.getSecond() > 0 || ahora.getNano() > 0 ? 1 : 0);
        int b = (int) Math.ceil((double) m / PASO) * PASO;
        return b >= 24 * 60 ? LocalTime.MAX : LocalTime.of(b / 60, b % 60);
    }

    /**
     * Horarios recomendados: a partir del primer día hábil desde {@code objetivo} (y no antes de hoy), el primer hueco
     * de cada día; si el día tiene libre la hora preferida (la de la OC), esa. Devuelve hasta {@code cuantas} opciones,
     * la primera es la recomendada. {@code ocupados} trae las citas de los días a revisar.
     */
    public static List<Opcion> recomendar(LocalDate objetivo, LocalTime preferida, int minutos, List<Ocupado> ocupados,
                                          Collection<LocalDate> inhabiles, LocalDate hoy, LocalTime ahora, int cuantas,
                                          Integer excluir) {
        int dur = minutos(minutos);
        LocalDate d = siguienteHabil(objetivo.isBefore(hoy) ? hoy : objetivo, inhabiles);
        List<Opcion> l = new ArrayList<>();
        for (int i = 0; i < DIAS_BUSQUEDA && l.size() < cuantas; i++, d = siguienteHabil(d.plusDays(1), inhabiles)) {
            final LocalDate dia = d;
            List<Ocupado> delDia = ocupados.stream().filter(o -> o.fecha().equals(dia)).toList();
            LocalTime desde = dia.equals(hoy) ? siguienteBloque(ahora) : null;
            List<LocalTime> libres = huecos(delDia, dur, desde, excluir);
            if (libres.isEmpty()) {
                continue;
            }
            LocalTime t = preferida != null && libres.contains(preferida) ? preferida : libres.get(0);
            l.add(new Opcion(dia, t, t.plusMinutes(dur)));
            // El día recomendado ofrece también otro horario libre lejos del primero.
            if (l.size() == 1 && libres.size() > 1 && l.size() < cuantas) {
                LocalTime otro = libres.get(libres.size() / 2);
                if (!otro.equals(t)) {
                    l.add(new Opcion(dia, otro, otro.plusMinutes(dur)));
                }
            }
        }
        return l;
    }
}

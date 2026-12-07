/*
 * Document   : Rango
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.tablero;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Periodo de un tablero: del {@code desde} al {@code hasta}, ambos incluidos. Sin fechas son los últimos 30 días.
 * Máximo 2 años para que las consultas no recorran todo tb_movinv.
 */
public record Rango(LocalDate desde, LocalDate hasta) {

    public static final int DIAS_POR_DEFECTO = 30;
    public static final int DIAS_MAXIMOS = 731;
    /** Hasta este número de días la gráfica va por día; más largo, por mes. */
    public static final int DIAS_GRAFICA_DIARIA = 62;

    /** Lee las fechas aaaa-mm-dd de la pantalla. Lanza IllegalArgumentException con el mensaje para el usuario. */
    public static Rango de(String desde, String hasta, LocalDate hoy) {
        LocalDate h = fecha(hasta, "final", hoy);
        LocalDate d = fecha(desde, "inicial", h.minusDays(DIAS_POR_DEFECTO - 1L));
        if (d.isAfter(h)) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
        }
        if (ChronoUnit.DAYS.between(d, h) + 1 > DIAS_MAXIMOS) {
            throw new IllegalArgumentException("El periodo puede ser de hasta 2 años.");
        }
        return new Rango(d, h);
    }

    private static LocalDate fecha(String v, String cual, LocalDate porDefecto) {
        if (v == null || v.isBlank()) {
            return porDefecto;
        }
        try {
            return LocalDate.parse(v.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La fecha " + cual + " no es válida.");
        }
    }

    public long dias() {
        return ChronoUnit.DAYS.between(desde, hasta) + 1;
    }

    /** El periodo del mismo largo inmediatamente anterior (para comparar). */
    public Rango anterior() {
        return new Rango(desde.minusDays(dias()), desde.minusDays(1));
    }

    public boolean porMes() {
        return dias() > DIAS_GRAFICA_DIARIA;
    }
}

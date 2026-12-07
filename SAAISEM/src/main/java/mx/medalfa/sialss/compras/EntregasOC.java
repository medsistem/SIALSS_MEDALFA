/*
 * Document   : EntregasOC
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.compras;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;

/**
 * Entregas de una orden de compra: cuántas se programaron al crearla (tb_pedido_sialss.F_Priori, 1 a 10) contra
 * cuántas remisiones distintas ya se recibieron (tb_compra) o se están capturando (tb_compratemp), y si la fecha de
 * entrega (F_FecSur) ya pasó. La Entrada automática muestra los avisos; no bloquea la recepción.
 */
public final class EntregasOC {

    public static final int MINIMO = 1, MAXIMO = 10;

    public record Estado(int programadas, int recibidas, boolean remisionNueva, boolean excede, LocalDate fechaEntrega,
            long diasRetraso, List<String> avisos) {
    }

    private EntregasOC() {
    }

    /** Número de entregas válido (1 a 10); cualquier otro valor o vacío = 1. */
    public static int entregas(String valor) {
        try {
            int n = Integer.parseInt(valor == null ? "" : valor.trim());
            return n >= MINIMO && n <= MAXIMO ? n : MINIMO;
        } catch (NumberFormatException e) {
            return MINIMO;
        }
    }

    public static Estado estado(Connection c, String oc, String remisionActual) throws SQLException {
        return estado(c, oc, remisionActual, LocalDate.now());
    }

    static Estado estado(Connection c, String oc, String remisionActual, LocalDate hoy) throws SQLException {
        int programadas = MINIMO;
        LocalDate fecha = null;
        for (Fila f : Consultas.lista(c, "SELECT MAX(F_Priori + 0), MIN(F_FecSur) FROM tb_pedido_sialss "
                + "WHERE F_NoCompra = ? AND F_StsPed != '2'", oc)) {
            programadas = entregas(f.get(1));
            if (f.get(2) != null && f.get(2).length() >= 10) {
                fecha = LocalDate.parse(f.get(2).substring(0, 10));
            }
        }
        Set<String> remisiones = new LinkedHashSet<>();
        for (Fila f : Consultas.lista(c, "SELECT DISTINCT UPPER(TRIM(F_FolRemi)) FROM tb_compra WHERE F_OrdCom = ? "
                + "UNION SELECT DISTINCT UPPER(TRIM(F_FolRemi)) FROM tb_compratemp WHERE F_OrdCom = ?", oc, oc)) {
            if (f.get(1) != null && !f.get(1).isBlank()) {
                remisiones.add(f.get(1));
            }
        }
        return evaluar(programadas, remisiones, remisionActual, fecha, hoy);
    }

    /** Reglas sin base de datos (para pruebas). */
    static Estado evaluar(int programadas, Set<String> remisiones, String remisionActual, LocalDate fecha, LocalDate hoy) {
        String actual = remisionActual == null ? "" : remisionActual.trim().toUpperCase();
        boolean nueva = !actual.isEmpty() && !remisiones.contains(actual);
        int recibidas = remisiones.size();
        int conActual = recibidas + (nueva ? 1 : 0);
        boolean excede = conActual > programadas;
        long dias = fecha != null && hoy.isAfter(fecha) ? ChronoUnit.DAYS.between(fecha, hoy) : 0;
        List<String> avisos = new ArrayList<>();
        if (excede) {
            avisos.add("La orden se programó en " + programadas + (programadas == 1 ? " entrega" : " entregas") + " y con esta remisión serían "
                    + conActual + ". Ya rebasó las entregas de la OC.");
        } else if (recibidas >= programadas && actual.isEmpty()) {
            avisos.add("Ya se recibieron las " + programadas + (programadas == 1 ? " entrega programada" : " entregas programadas") + " de esta orden.");
        }
        if (dias > 0) {
            avisos.add("Entrega con retraso: la fecha de entrega era el " + String.format("%02d/%02d/%d", fecha.getDayOfMonth(),
                    fecha.getMonthValue(), fecha.getYear()) + " (" + dias + (dias == 1 ? " día" : " días") + " de retraso).");
        }
        return new Estado(programadas, recibidas, nueva, excede, fecha, dias, avisos);
    }
}

/*
 * Document   : UbicacionesNoMostrar
 * Created on : 01/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package com.gnk.impl;

/**
 * Ubicaciones que no se cuentan en los reportes de existencias.
 * Antes se leían de dos tablas de un solo renglón, sin pantalla para cambiarlas, que se eliminaron
 * (despliegue/tablas_borrar.sql); aquí quedan los mismos valores para que los reportes den lo mismo.
 * Los textos ya van entre comillas simples, listos para usarse en {@code F_Ubica NOT IN (...)}.
 */
public final class UbicacionesNoMostrar {

    /** Antes: tabla ubicaciones_excluidas (columna ubicacion). Existencias por proyecto y reportes de compras. */
    public static final String EXCLUIDAS = "'NUEVA'";

    /** Antes: tabla tb_ubicanomostrar (columna F_ClaUbi, un renglón con la lista completa). */
    public static final String NO_MOSTRAR = "'CADUCADOS','MERMA', 'CROSSDOCKMORELIA', 'INGRESOS_V', 'AT' ,'A0T','AT2',  'AT3', 'AT4', 'ATI','NUEVA', 'NUEVAT','duplicado','CADUCADOSFARMACIA','CADUCADOS_CONTROLADO','CADUCADOS AT'";

    private UbicacionesNoMostrar() {
    }
}

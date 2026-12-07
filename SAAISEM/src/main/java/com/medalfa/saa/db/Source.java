/*
 * Document   : Source
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package com.medalfa.saa.db;

import mx.medalfa.sialss.config.BaseDatos;

/**
 *
 * @author sistemas_cedis
 */
public enum Source 
{
    SAA_RECEPTION(BaseDatos.RECEPCION),
    SAA_AUDIT(BaseDatos.AUDITORIA),
    SAA_WAREHOUSE(BaseDatos.ALMACEN),
    SAA_BILLING(BaseDatos.FACTURACION);
    public final String text;
    /** Pool real: JNDI del context.xml o el .env (ver {@link BaseDatos}). */
    public final BaseDatos baseDatos;

    private Source(final BaseDatos baseDatos) {
        this.baseDatos = baseDatos;
        this.text = "java:comp/env/" + baseDatos.jndi();
    }

    @Override
    public String toString() {
        return String.format("%s:%s", this.name(), this.text);
    }
    
}

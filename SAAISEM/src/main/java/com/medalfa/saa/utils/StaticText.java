/*
 * Document   : StaticText
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package com.medalfa.saa.utils;

/**
 *
 * @author sistemas_cedis
 */
public class StaticText 
{
    // Valores de kardex
    public static final int OBTENER_CATALOGO_CLAVE = 1;
    public static final int OBTENER_CATALOGO_DESCRIPCION = 2;
    public static final int OBTENER_CATALOGO_CB = 3;
    public static final int OBTENER_INFORMACION_CLAVE = 4;
    public static final int BUSCAR_INFORMACION_FOLLOT=5;
    public static final int KARDEX_POR_CLAVE=6;
    public static final int KARDEX_POR_LOTE=7;
    public static final int OBTENER_INFORMACION_LOTE_CADUCIAD_ORIGEN=8;    
    public static final int KARDEX_POR_CLAVE_FECHA=9;    
    public static final int KARDEX_POR_LOTE_FECHA=10;
    public static final int KARDEX_POR_FECHA=11;    
    public static final String BUSCAR_CLAVE = "clave"; 
    public static final String BUSCAR_DESCRIPCION = "descripcion";
    public static final String BUSCAR_POR_CLAVE_FECHAS = "clave_fechas";
    public static final String BUSCAR_POR_DESCRIPCION_FECHAS = "descripcion_fechas";
    
    // Valores de compras
    public static final int OBTENER_INFORMACION_POR_PROYECTO = 1;
    
    public static final int OBTENER_POR_ORDEN_DE_COMPRA = 1;
    public static final int OBTENER_POR_PROVEEDOR = 2;
    public static final int CERRAR_ORDEN = 3;
    public static final int REPORTE_ORDENES_CERRADAS = 4;
}

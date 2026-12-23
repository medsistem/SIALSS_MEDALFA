/*
 * Document   : CatalogoSimple
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 23/12/2026
 */
package mx.medalfa.sialss.catalogos;

import java.util.Locale;

/**
 * Catálogos de clave y descripción que se consultan y se dan de alta desde Catálogos (servlet
 * {@link CatalogosSimplesServlet}, pantalla común jspf/catalogoSimple.jspf). La clave no es autoincremental en estas
 * tablas: el alta toma la mayor + 1 con el catálogo bloqueado (sin contar la clave reservada, ver {@link #claveReservada}). Nada se modifica ni se borra, porque lotes y claves ya
 * usan estos registros.
 * <p>
 * Tablas y columnas son constantes de este enum, nunca vienen del navegador.
 */
public enum CatalogoSimple {

    /**
     * tb_origen (tb_lote.F_Origen, tb_medica.F_Origen). Nombres cortos (MDF, MR): solo se rechazan los iguales. El 100 (TI)
     * es reservado: no se lista y no cuenta para la clave siguiente.
     */
    ORIGEN("/CatalogoOrigen", "catalogoOrigen.jsp", "tb_origen", "F_ClaOri", "F_DesOri", 50, "F_TipOri", 50,
            "Catálogo de origen", "Orígenes del insumo (tb_origen), que usan los lotes y las claves.",
            "origen", "el origen", "Nuevo origen", "Origen", "Tipo de origen", false, 100),
    /** tb_tipmed (tb_medica.F_TipMed): medicamento, material de curación y tipos de equipo. */
    TIPO_MEDICAMENTO("/CatalogoTipoMedicamento", "catalogoTipoMedicamento.jsp", "tb_tipmed", "F_TipMed", "F_DesMed", 50,
            null, 0, "Catálogo de tipo de medicamento",
            "Tipos de producto de las claves (tb_tipmed): medicamento, material de curación y tipos de equipo.",
            "tipo de medicamento", "el tipo", "Nuevo tipo", "Tipo", null, true, null);

    public final String ruta;
    public final String pagina;
    final String tabla;
    final String colClave;
    final String colNombre;
    public final int largoNombre;
    /** Segunda descripción obligatoria (F_TipOri) o null si el catálogo no la tiene. */
    final String colTipo;
    public final int largoTipo;
    public final String titulo;
    public final String descripcion;
    /** Cómo se nombra un registro en los mensajes: "origen", "tipo de medicamento". */
    public final String registro;
    /** Con artículo, para "ya existe el origen …". */
    public final String conArticulo;
    public final String tituloAlta;
    public final String etiquetaNombre;
    public final String etiquetaTipo;
    /** También rechaza nombres parecidos (una letra distinta), además de los iguales. */
    final boolean parecidos;
    /**
     * Clave reservada del sistema (origen 100 TI) o null: no sale en la lista, no cuenta para la clave siguiente y el
     * alta nunca la asigna. Sí cuenta para rechazar un nombre repetido.
     */
    public final Integer claveReservada;

    CatalogoSimple(String ruta, String pagina, String tabla, String colClave, String colNombre, int largoNombre,
            String colTipo, int largoTipo, String titulo, String descripcion, String registro, String conArticulo,
            String tituloAlta, String etiquetaNombre, String etiquetaTipo, boolean parecidos, Integer claveReservada) {
        this.ruta = ruta;
        this.pagina = pagina;
        this.tabla = tabla;
        this.colClave = colClave;
        this.colNombre = colNombre;
        this.largoNombre = largoNombre;
        this.colTipo = colTipo;
        this.largoTipo = largoTipo;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.registro = registro;
        this.conArticulo = conArticulo;
        this.tituloAlta = tituloAlta;
        this.etiquetaNombre = etiquetaNombre;
        this.etiquetaTipo = etiquetaTipo;
        this.parecidos = parecidos;
        this.claveReservada = claveReservada;
    }

    /** La clave es la reservada de este catálogo (se omite en la lista). */
    public boolean esReservada(int clave) {
        return claveReservada != null && claveReservada == clave;
    }

    /**
     * Clave para el alta: la mayor sin contar la reservada, más 1; si esa es la reservada, la que sigue.
     *
     * @param mayor la mayor clave registrada sin contar la reservada (0 si no hay)
     */
    public int siguiente(int mayor) {
        int clave = mayor + 1;
        return esReservada(clave) ? clave + 1 : clave;
    }

    public boolean tieneTipo() {
        return colTipo != null;
    }

    /** El catálogo atendido en esa ruta del servlet, o null. */
    public static CatalogoSimple porRuta(String ruta) {
        for (CatalogoSimple c : values()) {
            if (c.ruta.equals(ruta)) {
                return c;
            }
        }
        return null;
    }

    /** Sin espacios de más y en mayúsculas, como se guarda. */
    public static String limpiar(String t) {
        return t == null ? "" : t.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    /**
     * Revisa lo capturado (ya limpio) antes de ir a la base.
     *
     * @return el mensaje para el usuario, o null si está bien
     */
    public String revisar(String nombre, String tipo) {
        String n = etiquetaNombre.toLowerCase(Locale.ROOT);
        if (nombre.isEmpty()) {
            return "Escriba " + (this == ORIGEN ? "el origen." : "el tipo.");
        }
        if (nombre.length() > largoNombre) {
            return "El " + n + " admite hasta " + largoNombre + " caracteres.";
        }
        if (!permitido(nombre)) {
            return "El " + n + " solo admite letras, números, espacios y . , - / ( ) &.";
        }
        if (tieneTipo()) {
            if (tipo.isEmpty()) {
                return "Escriba el " + etiquetaTipo.toLowerCase(Locale.ROOT) + ".";
            }
            if (tipo.length() > largoTipo) {
                return "El " + etiquetaTipo.toLowerCase(Locale.ROOT) + " admite hasta " + largoTipo + " caracteres.";
            }
            if (!permitido(tipo)) {
                return "El " + etiquetaTipo.toLowerCase(Locale.ROOT) + " solo admite letras, números, espacios y . , - / ( ) &.";
            }
        }
        return null;
    }

    /** Letras (con acentos y Ñ), números, espacio y . , - / ( ) &: nada de comillas, punto y coma ni signos de código. */
    static boolean permitido(String t) {
        return t.matches("[\\p{L}0-9 .,\\-/()&]+");
    }
}

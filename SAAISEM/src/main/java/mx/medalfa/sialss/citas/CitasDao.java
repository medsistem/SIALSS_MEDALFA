/*
 * Document   : CitasDao
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.citas;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mx.medalfa.sialss.citas.ReglasCita.Ocupado;
import mx.medalfa.sialss.citas.ReglasCita.Opcion;
import mx.medalfa.sialss.citas.ReglasCita.Vehiculo;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;

/**
 * Consultas de la agenda de citas de entrega (tb_cita_entrega, tb_cita_vehiculo, tb_cita_inhabil) y de las órdenes
 * de compra que se agendan (tb_pedido_sialss, lo recibido en tb_compra). Todo con parámetros.
 */
public class CitasDao {

    /** Error que ve el usuario (400). */
    public static class CitaException extends Exception {

        public CitaException(String mensaje) {
            super(mensaje);
        }
    }

    /** El horario se cruza con otras citas y no se aceptó el cruce (409). */
    public static class CruceException extends CitaException {

        public final transient List<Map<String, Object>> cruces;

        public CruceException(String mensaje, List<Map<String, Object>> cruces) {
            super(mensaje);
            this.cruces = cruces;
        }
    }

    /** Datos de una orden de compra para agendar. */
    public record Orden(String oc, String proveedor, String nombreProveedor, int proyecto, String nombreProyecto,
            LocalDate fechaOC, LocalDate fechaEntrega, LocalTime hora, LocalDate vencimiento, int entregas, long piezas,
            long recibidas, int remisiones, int claves, int agendadas) {

        long pendientes() {
            return Math.max(0, piezas - recibidas);
        }
    }

    private static final DateTimeFormatter DMA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    /** OC abiertas (no canceladas ni cerradas a mano). */
    private static final String ORDENES = """
            SELECT o.*,
                   (SELECT IFNULL(SUM(c.F_CanCom), 0) FROM tb_compra c WHERE c.F_OrdCom = o.oc) AS recibidas,
                   (SELECT COUNT(DISTINCT c.F_FolRemi) FROM tb_compra c WHERE c.F_OrdCom = o.oc) AS remisiones,
                   (SELECT COUNT(*) FROM tb_cita_entrega ce WHERE ce.F_NoCompra = o.oc AND ce.F_Status = 'A') AS agendadas
              FROM (SELECT p.F_NoCompra AS oc, MIN(p.F_Provee) AS proveedor, MAX(IFNULL(pr.F_NomPro, '')) AS nombreProveedor,
                           MIN(p.F_Proyecto) AS proyecto, MAX(IFNULL(py.F_DesProy, '')) AS nombreProyecto,
                           DATE(MIN(p.F_Fecha)) AS fechaOC, MIN(p.F_FecSur) AS fechaEntrega, MIN(p.F_HorSur) AS hora,
                           MIN(p.Fecha_Vencimiento) AS vencimiento, MAX(p.F_Priori + 0) AS entregas,
                           SUM(p.F_Cant + 0) AS piezas, COUNT(DISTINCT p.F_Clave) AS claves
                      FROM tb_pedido_sialss p
                      LEFT JOIN tb_proveedor pr ON pr.F_ClaProve = p.F_Provee
                      LEFT JOIN tb_proyectos py ON py.F_Id = p.F_Proyecto
                     WHERE p.F_StsPed != '2' AND p.F_Cerrada = 0 %s
                     GROUP BY p.F_NoCompra) o
            """;

    private static final String CITAS = """
            SELECT ce.F_IdCita, ce.F_NoCompra, ce.F_Proyecto, ce.F_Provee, IFNULL(pr.F_NomPro, ce.F_Provee) AS nombreProveedor,
                   ce.F_NumEntrega, ce.F_Fecha, ce.F_HoraIni, ce.F_HoraFin, ce.F_IdVehiculo, v.F_Nombre AS vehiculo,
                   ce.F_Minutos, ce.F_Piezas, ce.F_Traslape, ce.F_Obs, ce.F_Status, IFNULL(u.F_Usu, ce.F_IdUsu) AS usuario,
                   ce.F_MotivoCancela
              FROM tb_cita_entrega ce
              JOIN tb_cita_vehiculo v ON v.F_IdVehiculo = ce.F_IdVehiculo
              LEFT JOIN tb_proveedor pr ON pr.F_ClaProve = ce.F_Provee
              LEFT JOIN tb_usuarios u ON u.F_IdUsu = ce.F_IdUsu
            """;

    private final Connection c;

    public CitasDao(Connection c) {
        this.c = c;
    }

    // ---------------------------------------------------------------- catálogos

    public List<Vehiculo> vehiculos() throws SQLException {
        List<Vehiculo> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT F_IdVehiculo, F_Nombre, F_Minutos, F_PiezasMax FROM tb_cita_vehiculo "
                + "WHERE F_Status = 'A' ORDER BY F_Orden, F_Minutos")) {
            l.add(new Vehiculo(f.entero(1), f.get(2), f.entero(3), f.get(4) == null ? null : f.entero(4)));
        }
        return l;
    }

    public Set<LocalDate> inhabiles(LocalDate desde, LocalDate hasta) throws SQLException {
        Set<LocalDate> s = new HashSet<>();
        for (Fila f : Consultas.lista(c, "SELECT F_Fecha FROM tb_cita_inhabil WHERE F_Fecha BETWEEN ? AND ?", desde, hasta)) {
            s.add(LocalDate.parse(f.get(1).substring(0, 10)));
        }
        return s;
    }

    /** Días inhábiles del año: los oficiales (calculados) y los de tb_cita_inhabil. */
    public List<Map<String, Object>> listaInhabiles(int anio) throws SQLException {
        List<Map<String, Object>> l = new ArrayList<>();
        ReglasCita.feriadosOficiales(anio).stream().sorted().forEach(d -> l.add(mapa("fecha", d.toString(), "texto",
                fecha(d), "descripcion", ReglasCita.feriado(d), "oficial", true)));
        for (Fila f : Consultas.lista(c, "SELECT i.F_Fecha, i.F_Descripcion, IFNULL(u.F_Usu, i.F_IdUsu) FROM tb_cita_inhabil i "
                + "LEFT JOIN tb_usuarios u ON u.F_IdUsu = i.F_IdUsu WHERE YEAR(i.F_Fecha) = ? ORDER BY i.F_Fecha", anio)) {
            LocalDate d = LocalDate.parse(f.get(1).substring(0, 10));
            l.add(mapa("fecha", d.toString(), "texto", fecha(d), "descripcion", f.get(2), "oficial", false, "usuario", f.get(3)));
        }
        l.sort((a, b) -> ((String) a.get("fecha")).compareTo((String) b.get("fecha")));
        return l;
    }

    public void agregarInhabil(LocalDate d, String descripcion, int idUsuario) throws SQLException, CitaException {
        if (ReglasCita.feriado(d) != null) {
            throw new CitaException("El " + fecha(d) + " ya es feriado oficial (" + ReglasCita.feriado(d) + ").");
        }
        String desc = descripcion == null ? "" : descripcion.trim();
        if (desc.isEmpty() || desc.length() > 120) {
            throw new CitaException("Escriba el motivo del día inhábil (máximo 120 caracteres).");
        }
        List<Fila> citas = Consultas.lista(c, "SELECT COUNT(*) FROM tb_cita_entrega WHERE F_Fecha = ? AND F_Status = 'A'", d);
        int n = citas.get(0).entero(1);
        if (n > 0) {
            throw new CitaException("El " + fecha(d) + (n == 1 ? " tiene 1 cita agendada. Reprográmela o cancélela"
                    : " tiene " + n + " citas agendadas. Reprográmelas o cancélelas") + " antes de marcarlo inhábil.");
        }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_cita_inhabil (F_Fecha, F_Descripcion, F_IdUsu) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE F_Descripcion = VALUES(F_Descripcion), F_IdUsu = VALUES(F_IdUsu)")) {
            Consultas.asignar(ps, d, desc, idUsuario);
            ps.executeUpdate();
        }
    }

    public boolean quitarInhabil(LocalDate d) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM tb_cita_inhabil WHERE F_Fecha = ?")) {
            ps.setObject(1, d);
            return ps.executeUpdate() > 0;
        }
    }

    // ---------------------------------------------------------------- órdenes de compra

    /** OC abiertas con piezas pendientes o con citas agendadas, de la fecha de entrega más próxima a la más lejana. */
    public List<Map<String, Object>> ordenes() throws SQLException {
        List<Map<String, Object>> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, ORDENES.formatted("") + " HAVING recibidas < piezas OR agendadas > 0 ORDER BY fechaEntrega, oc")) {
            Orden o = orden(f);
            l.add(mapa("oc", o.oc(), "proveedor", o.nombreProveedor(), "proyecto", o.nombreProyecto(),
                    "fechaEntrega", texto(o.fechaEntrega()), "vencimiento", texto(o.vencimiento()),
                    "entregas", o.entregas(), "agendadas", o.agendadas(), "pendientes", o.pendientes()));
        }
        return l;
    }

    public Orden orden(String oc) throws SQLException, CitaException {
        List<Fila> l = Consultas.lista(c, ORDENES.formatted("AND p.F_NoCompra = ?"), oc);
        if (l.isEmpty()) {
            throw new CitaException("La orden de compra " + oc + " no existe, está cancelada o ya se cerró.");
        }
        return orden(l.get(0));
    }

    private static Orden orden(Fila f) {
        return new Orden(f.get("oc"), f.get("proveedor"), limpio(f.get("nombreProveedor")), f.entero("proyecto"), f.get("nombreProyecto"),
                dia(f.get("fechaOC")), dia(f.get("fechaEntrega")), hora(f.get("hora")), dia(f.get("vencimiento")),
                Math.max(1, f.entero("entregas")), largo(f.get("piezas")), largo(f.get("recibidas")), f.entero("remisiones"),
                f.entero("claves"), f.entero("agendadas"));
    }

    /** Detalle de la OC para la pantalla, con sus citas y la recomendación de la siguiente entrega. */
    public Map<String, Object> detalle(String oc, Integer idVehiculo, Integer minutos, Integer excluir, LocalDate hoy,
                                       LocalTime ahora) throws SQLException, CitaException {
        Orden o = orden(oc);
        List<Map<String, Object>> citas = citas("WHERE ce.F_NoCompra = ? ORDER BY ce.F_Status, ce.F_NumEntrega, ce.F_Fecha", oc);
        Map<String, Object> m = mapa("oc", o.oc(), "proveedor", o.nombreProveedor(), "claveProveedor", o.proveedor(),
                "proyecto", o.nombreProyecto(), "fechaOC", texto(o.fechaOC()), "fechaEntrega", texto(o.fechaEntrega()),
                "hora", o.hora() == null ? "" : o.hora().format(HM), "vencimiento", texto(o.vencimiento()),
                "entregas", o.entregas(), "agendadas", o.agendadas(), "remisiones", o.remisiones(), "claves", o.claves(),
                "piezas", o.piezas(), "recibidas", o.recibidas(), "pendientes", o.pendientes(), "citas", citas);
        m.put("recomendacion", recomendacion(o, idVehiculo, minutos, excluir, hoy, ahora));
        return m;
    }

    /** Siguiente número de entrega libre (1..entregas) o 0 si ya están todas agendadas. */
    private int siguienteNumero(String oc, int entregas, Integer excluir) throws SQLException {
        Set<Integer> usados = new HashSet<>();
        for (Fila f : Consultas.lista(c, "SELECT F_IdCita, F_NumEntrega FROM tb_cita_entrega WHERE F_NoCompra = ? AND F_Status = 'A'", oc)) {
            if (excluir == null || f.entero(1) != excluir) {
                usados.add(f.entero(2));
            }
        }
        for (int i = 1; i <= entregas; i++) {
            if (!usados.contains(i)) {
                return i;
            }
        }
        return 0;
    }

    Map<String, Object> recomendacion(Orden o, Integer idVehiculo, Integer minutos, Integer excluir, LocalDate hoy,
                                      LocalTime ahora) throws SQLException {
        int numero = numeroDe(o, excluir);
        List<Vehiculo> vehiculos = vehiculos();
        long piezas = ReglasCita.piezasPorEntrega(o.pendientes(), o.entregas() - Math.min(o.entregas() - 1, o.remisiones()));
        Vehiculo sugerido = ReglasCita.vehiculoSugerido(vehiculos, piezas);
        Vehiculo v = vehiculos.stream().filter(x -> idVehiculo != null && x.id() == idVehiculo).findFirst().orElse(sugerido);
        Map<String, Object> r = mapa("numero", numero, "piezas", piezas,
                "vehiculoSugerido", sugerido == null ? null : sugerido.id(), "vehiculo", v == null ? null : v.id());
        if (numero == 0) {
            r.put("completa", true);
            r.put("opciones", List.of());
            r.put("avisos", List.of(todasAgendadas(o.entregas()) + " de esta orden. Para cambiar una, reprograme o cancele su cita."));
            return r;
        }
        int dur = ReglasCita.minutos(minutos != null && minutos > 0 ? minutos : v == null ? ReglasCita.PASO : v.minutos());
        r.put("minutos", dur);
        LocalDate desde = hoy;
        LocalDate objetivo = ReglasCita.fechaObjetivo(o.fechaOC(), o.fechaEntrega(), o.vencimiento(), o.entregas(), numero,
                inhabiles(desdeDe(o), hoy.plusYears(1)));
        LocalDate hasta = (objetivo.isAfter(hoy) ? objetivo : hoy).plusDays(ReglasCita.DIAS_BUSQUEDA * 2L);
        Set<LocalDate> inh = inhabiles(desde, hasta);
        LocalTime preferida = o.hora() != null && ReglasCita.dentroDeHorario(o.hora(), dur) ? o.hora() : null;
        List<Opcion> opciones = ReglasCita.recomendar(objetivo, preferida, dur, ocupados(desde, hasta), inh, hoy, ahora, 6, excluir);
        r.put("objetivo", objetivo.toString());
        r.put("objetivoTexto", fecha(objetivo));
        List<Map<String, Object>> ops = new ArrayList<>();
        for (Opcion op : opciones) {
            ops.add(mapa("fecha", op.fecha().toString(), "fechaTexto", fechaLarga(op.fecha()), "inicio", op.inicio().format(HM),
                    "fin", op.fin().format(HM)));
        }
        r.put("opciones", ops);
        List<String> avisos = new ArrayList<>();
        if (objetivo.isBefore(hoy)) {
            avisos.add("La fecha que le tocaba a la entrega " + numero + " (" + fecha(objetivo) + ") ya pasó: se recomienda el primer horario libre desde hoy.");
        }
        if (!opciones.isEmpty()) {
            avisos.addAll(avisosFecha(o, opciones.get(0).fecha()));
        } else {
            avisos.add("No hay horarios libres de " + dur + " minutos en los próximos " + ReglasCita.DIAS_BUSQUEDA
                    + " días hábiles. Elija día y hora y acepte que se cruce con otra cita.");
        }
        r.put("avisos", avisos);
        return r;
    }

    private int numeroDe(Orden o, Integer excluir) throws SQLException {
        if (excluir != null) {
            for (Fila f : Consultas.lista(c, "SELECT F_NumEntrega FROM tb_cita_entrega WHERE F_IdCita = ? AND F_Status = 'A'", excluir)) {
                return f.entero(1);
            }
        }
        return siguienteNumero(o.oc(), o.entregas(), excluir);
    }

    private static LocalDate desdeDe(Orden o) {
        return o.fechaOC() != null ? o.fechaOC() : o.fechaEntrega() != null ? o.fechaEntrega() : LocalDate.now();
    }

    static List<String> avisosFecha(Orden o, LocalDate d) {
        List<String> l = new ArrayList<>();
        if (o.vencimiento() != null && d.isAfter(o.vencimiento())) {
            l.add("La cita queda después del vencimiento de la orden (" + fecha(o.vencimiento()) + ").");
        } else if (o.fechaEntrega() != null && d.isAfter(o.fechaEntrega())) {
            l.add("La cita queda después de la fecha de entrega de la orden (" + fecha(o.fechaEntrega()) + ").");
        }
        return l;
    }

    // ---------------------------------------------------------------- citas

    public List<Map<String, Object>> citas(String donde, Object... parametros) throws SQLException {
        List<Map<String, Object>> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, CITAS + donde, parametros)) {
            LocalDate d = dia(f.get("F_Fecha"));
            l.add(mapa("id", f.entero("F_IdCita"), "oc", f.get("F_NoCompra"), "proveedor", limpio(f.get("nombreProveedor")),
                    "entrega", f.entero("F_NumEntrega"), "fecha", d.toString(), "fechaTexto", fecha(d),
                    "inicio", hora(f.get("F_HoraIni")).format(HM), "fin", hora(f.get("F_HoraFin")).format(HM),
                    "idVehiculo", f.entero("F_IdVehiculo"), "vehiculo", f.get("vehiculo"), "minutos", f.entero("F_Minutos"),
                    "piezas", f.entero("F_Piezas"), "traslape", f.entero("F_Traslape") == 1, "obs", f.get("F_Obs"),
                    "estado", "A".equals(f.get("F_Status")) ? "Agendada" : "Cancelada", "activa", "A".equals(f.get("F_Status")),
                    "usuario", f.get("usuario"), "motivo", f.get("F_MotivoCancela")));
        }
        return l;
    }

    List<Ocupado> ocupados(LocalDate desde, LocalDate hasta) throws SQLException {
        List<Ocupado> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT F_IdCita, F_Fecha, F_HoraIni, F_HoraFin, F_NoCompra FROM tb_cita_entrega "
                + "WHERE F_Status = 'A' AND F_Fecha BETWEEN ? AND ?", desde, hasta)) {
            l.add(new Ocupado(f.entero(1), dia(f.get(2)), hora(f.get(3)), hora(f.get(4)), f.get(5)));
        }
        return l;
    }

    /** Días del mes con su estado (hábil o el motivo) y las citas agendadas. */
    public Map<String, Object> mes(int anio, int mes) throws SQLException {
        LocalDate ini = LocalDate.of(anio, mes, 1);
        LocalDate fin = ini.plusMonths(1).minusDays(1);
        Set<LocalDate> inh = inhabiles(ini, fin);
        Map<String, String> motivos = new LinkedHashMap<>();
        for (Fila f : Consultas.lista(c, "SELECT F_Fecha, F_Descripcion FROM tb_cita_inhabil WHERE F_Fecha BETWEEN ? AND ?", ini, fin)) {
            motivos.put(f.get(1).substring(0, 10), f.get(2));
        }
        Map<String, List<Map<String, Object>>> porDia = new LinkedHashMap<>();
        for (Map<String, Object> ci : citas("WHERE ce.F_Status = 'A' AND ce.F_Fecha BETWEEN ? AND ? ORDER BY ce.F_Fecha, ce.F_HoraIni", ini, fin)) {
            porDia.computeIfAbsent((String) ci.get("fecha"), k -> new ArrayList<>()).add(ci);
        }
        List<Map<String, Object>> dias = new ArrayList<>();
        for (LocalDate d = ini; !d.isAfter(fin); d = d.plusDays(1)) {
            String motivo = ReglasCita.feriado(d) != null ? ReglasCita.feriado(d) : motivos.get(d.toString());
            List<Map<String, Object>> cs = porDia.getOrDefault(d.toString(), List.of());
            int minutos = cs.stream().mapToInt(x -> (Integer) x.get("minutos")).sum();
            dias.add(mapa("fecha", d.toString(), "dia", d.getDayOfMonth(), "semana", d.getDayOfWeek().getValue(),
                    "habil", ReglasCita.habil(d, inh), "motivo", motivo, "citas", cs, "minutos", minutos));
        }
        return mapa("anio", anio, "mes", mes, "minutosDia", ReglasCita.MINUTOS_MAX, "dias", dias);
    }

    /** Guarda una cita nueva ({@code idCita} null) o reprograma una existente. Devuelve id y avisos. */
    public Map<String, Object> guardar(Integer idCita, String oc, LocalDate fecha, LocalTime inicio, int idVehiculo,
                                       Integer minutos, long piezas, String obs, boolean aceptaCruce, int idUsuario,
                                       LocalDate hoy, LocalTime ahora) throws SQLException, CitaException {
        boolean auto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            Orden o = orden(oc);
            int numero;
            if (idCita != null) {
                List<Fila> ex = Consultas.lista(c, "SELECT F_NoCompra, F_NumEntrega, F_Status FROM tb_cita_entrega WHERE F_IdCita = ? FOR UPDATE", idCita);
                if (ex.isEmpty() || !"A".equals(ex.get(0).get(3)) || !oc.equals(ex.get(0).get(1))) {
                    throw new CitaException("La cita ya no existe o está cancelada. Actualice la pantalla.");
                }
                numero = ex.get(0).entero(2);
            } else {
                // Bloquea las citas de la OC para que dos personas no agenden la misma entrega a la vez.
                Consultas.lista(c, "SELECT F_IdCita FROM tb_cita_entrega WHERE F_NoCompra = ? AND F_Status = 'A' FOR UPDATE", oc);
                numero = siguienteNumero(oc, o.entregas(), null);
                if (numero == 0) {
                    throw new CitaException(todasAgendadas(o.entregas()) + " de la orden " + oc
                            + ". Reprograme o cancele una cita para cambiarla.");
                }
            }
            if (fecha == null || inicio == null) {
                throw new CitaException("Elija el día y la hora de la cita.");
            }
            Set<LocalDate> inh = inhabiles(fecha, fecha);
            if (!ReglasCita.habil(fecha, inh)) {
                throw new CitaException("El " + fecha(fecha) + " no es día hábil. Elija un día de lunes a viernes que no sea feriado ni inhábil.");
            }
            if (fecha.isBefore(hoy) || (fecha.equals(hoy) && inicio.isBefore(ReglasCita.siguienteBloque(ahora)))) {
                throw new CitaException("La fecha y hora ya pasaron. Elija un horario a partir de ahora.");
            }
            Vehiculo v = vehiculos().stream().filter(x -> x.id() == idVehiculo).findFirst()
                    .orElseThrow(() -> new CitaException("Elija el tipo de vehículo."));
            int dur = ReglasCita.minutos(minutos != null && minutos > 0 ? minutos : v.minutos());
            if (!ReglasCita.dentroDeHorario(inicio, dur)) {
                throw new CitaException("La cita de " + dur + " minutos debe empezar en punto o a la media hora y terminar a más tardar a las "
                        + ReglasCita.FIN.format(HM) + " (horario de " + ReglasCita.INICIO.format(HM) + " a " + ReglasCita.FIN.format(HM) + ").");
            }
            LocalTime fin = inicio.plusMinutes(dur);
            String nota = obs == null ? "" : obs.trim();
            if (nota.length() > 300) {
                throw new CitaException("Las observaciones admiten hasta 300 caracteres.");
            }
            // Bloquea las citas del día para que nadie ocupe el mismo horario mientras se guarda.
            List<Ocupado> delDia = new ArrayList<>();
            for (Fila f : Consultas.lista(c, "SELECT F_IdCita, F_Fecha, F_HoraIni, F_HoraFin, F_NoCompra FROM tb_cita_entrega "
                    + "WHERE F_Fecha = ? AND F_Status = 'A' FOR UPDATE", fecha)) {
                delDia.add(new Ocupado(f.entero(1), dia(f.get(2)), hora(f.get(3)), hora(f.get(4)), f.get(5)));
            }
            List<Ocupado> cruces = ReglasCita.cruces(delDia, inicio, fin, idCita);
            if (!cruces.isEmpty() && !aceptaCruce) {
                List<Map<String, Object>> det = new ArrayList<>();
                for (Ocupado x : cruces) {
                    det.addAll(citas("WHERE ce.F_IdCita = ?", x.idCita()));
                }
                throw new CruceException("El horario " + inicio.format(HM) + " a " + fin.format(HM) + " se cruza con "
                        + (cruces.size() == 1 ? "otra cita" : cruces.size() + " citas") + ".", det);
            }
            int id;
            if (idCita == null) {
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_cita_entrega (F_NoCompra, F_Proyecto, F_Provee, "
                        + "F_NumEntrega, F_Fecha, F_HoraIni, F_HoraFin, F_IdVehiculo, F_Minutos, F_Piezas, F_Traslape, F_Obs, F_IdUsu) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                    Consultas.asignar(ps, oc, o.proyecto(), o.proveedor(), numero, fecha, inicio, fin, v.id(), dur,
                            Math.max(0, piezas), cruces.isEmpty() ? 0 : 1, nota, idUsuario);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        id = rs.getInt(1);
                    }
                }
            } else {
                try (PreparedStatement ps = c.prepareStatement("UPDATE tb_cita_entrega SET F_Fecha = ?, F_HoraIni = ?, F_HoraFin = ?, "
                        + "F_IdVehiculo = ?, F_Minutos = ?, F_Piezas = ?, F_Traslape = ?, F_Obs = ?, F_IdUsu = ?, F_FecModifica = ? "
                        + "WHERE F_IdCita = ?")) {
                    Consultas.asignar(ps, fecha, inicio, fin, v.id(), dur, Math.max(0, piezas), cruces.isEmpty() ? 0 : 1, nota,
                            idUsuario, LocalDateTime.now(), idCita);
                    ps.executeUpdate();
                }
                id = idCita;
            }
            c.commit();
            List<String> avisos = new ArrayList<>(avisosFecha(o, fecha));
            if (!cruces.isEmpty()) {
                avisos.add("Se agendó cruzada con " + cruces.size() + (cruces.size() == 1 ? " cita" : " citas") + ", como lo aceptó.");
            }
            return mapa("id", id, "entrega", numero, "fecha", fecha.toString(), "texto", "Entrega " + numero + " de " + o.entregas()
                    + " agendada el " + fechaLarga(fecha) + " de " + inicio.format(HM) + " a " + fin.format(HM) + ".", "avisos", avisos);
        } catch (SQLException | CitaException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(auto);
        }
    }

    public void cancelar(int idCita, String motivo, int idUsuario) throws SQLException, CitaException {
        String m = motivo == null ? "" : motivo.trim();
        if (m.isEmpty() || m.length() > 300) {
            throw new CitaException("Escriba el motivo de la cancelación (máximo 300 caracteres).");
        }
        try (PreparedStatement ps = c.prepareStatement("UPDATE tb_cita_entrega SET F_Status = 'C', F_IdUsuCancela = ?, "
                + "F_FecCancela = ?, F_MotivoCancela = ? WHERE F_IdCita = ? AND F_Status = 'A'")) {
            Consultas.asignar(ps, idUsuario, LocalDateTime.now(), m, idCita);
            if (ps.executeUpdate() == 0) {
                throw new CitaException("La cita ya estaba cancelada o no existe. Actualice la pantalla.");
            }
        }
    }

    // ---------------------------------------------------------------- utilerías

    static Map<String, Object> mapa(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    static LocalDate dia(String v) {
        return v == null || v.length() < 10 || v.startsWith("0000") ? null : LocalDate.parse(v.substring(0, 10));
    }

    static LocalTime hora(String v) {
        if (v == null || v.isBlank()) {
            return null;
        }
        String t = v.length() > 10 ? v.substring(v.length() - 8) : v;
        return LocalTime.parse(t.length() == 5 ? t : t.substring(0, 8));
    }

    static String todasAgendadas(int entregas) {
        return entregas == 1 ? "Ya está agendada la única entrega" : "Ya están agendadas las " + entregas + " entregas";
    }

    /** Nombre sin saltos de línea ni espacios repetidos (algunos proveedores se capturaron con "\n" al final). */
    static String limpio(String v) {
        return v == null ? "" : v.replaceAll("\\s+", " ").strip();
    }

    static long largo(String v) {
        return v == null || v.isBlank() ? 0 : new java.math.BigDecimal(v.trim()).longValue();
    }

    static String fecha(LocalDate d) {
        return d == null ? "" : d.format(DMA);
    }

    static String texto(LocalDate d) {
        return d == null ? "" : d.format(DMA);
    }

    private static final String[] DIAS = {"lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"};

    static String fechaLarga(LocalDate d) {
        return DIAS[d.getDayOfWeek().getValue() - 1] + " " + d.format(DMA);
    }
}

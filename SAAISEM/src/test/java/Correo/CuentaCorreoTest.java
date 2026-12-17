/*
 * Document   : CuentaCorreoTest
 * Created on : 17/12/2026
 * Author     : sistemas_cedis
 * Updated on : 17/12/2026
 */
package Correo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;
import mx.medalfa.sialss.config.CuentaCorreo;
import mx.medalfa.sialss.config.Entorno;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** No sale ningún correo real: el único servidor que se usa es uno simulado en 127.0.0.1. */
@DisplayName("Correos: cuenta del .env, sin configuración no se envía y sin contraseñas en el mensaje")
class CuentaCorreoTest {

    private static final String DESTINO = "usuario@prueba.invalid";

    @TempDir
    Path carpeta;

    private final String envAnterior = System.getProperty("sialss.env");
    private final Logger log = Logger.getLogger(CuentaCorreo.class.getName());
    private final List<LogRecord> avisos = new CopyOnWriteArrayList<>();
    private final Handler captura = new Handler() {
        @Override
        public void publish(LogRecord r) {
            avisos.add(r);
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };
    private SmtpSimulado smtp;

    @BeforeEach
    void preparar() throws IOException {
        smtp = new SmtpSimulado();
        log.addHandler(captura);
    }

    @AfterEach
    void restaurar() throws IOException {
        log.removeHandler(captura);
        smtp.close();
        if (envAnterior == null) {
            System.clearProperty("sialss.env");
        } else {
            System.setProperty("sialss.env", envAnterior);
        }
        Entorno.iniciar("SIALSS");
    }

    /** Siempre apunta al servidor simulado: si algo se enviara por error, aquí se vería. */
    private void configurar(String cuenta) throws IOException {
        Path env = carpeta.resolve("prueba.env");
        Files.writeString(env, "CORREO_SERVIDOR=127.0.0.1\nCORREO_PUERTO=" + smtp.puerto() + "\n" + cuenta);
        System.setProperty("sialss.env", env.toString());
        Entorno.iniciar("SIALSS");
    }

    static Stream<Arguments> correos() {
        return Stream.of(
                correo("Correo.enviaCorreo", () -> new Correo().enviaCorreo("OC1")),
                correo("Correo.enviaCorreoSugerencia", () -> new Correo().enviaCorreoSugerencia("obs", "x")),
                correo("Correo.enviaCorreoSugerenciaCompra", () -> new Correo().enviaCorreoSugerenciaCompra("obs", "x")),
                correo("Correo.enviaCorreoOC", () -> new Correo().enviaCorreoOC("OC1", "1")),
                correo("CancelaCompra", () -> new CancelaCompra().cancelaCompra("OC1", "1")),
                correo("CorreoCambiaFecha", () -> new CorreoCambiaFecha().enviaCorreo("1", "x", DESTINO, "", "", "", "")),
                correo("CorreoCartaCanje", () -> new CorreoCartaCanje().enviaCorreo("OC1", "R1")),
                correo("CorreoConfirmaAT", () -> new CorreoConfirmaAT().enviaCorreoAT("1", 1, "A", "x", "P", "L", "B", "")),
                correo("CorreoConfirmaRemision", () -> new CorreoConfirmaRemision().enviaCorreo("OC1", "R1")),
                correo("CorreoFactIncidente", () -> new CorreoFactIncidente().enviaCorreoFactIncidente(1)),
                correo("CorreoModiPass.enviaCorreo", () -> new CorreoModiPass().enviaCorreo(DESTINO, "x")),
                correo("CorreoModiPass.NuevoUsuario", () -> new CorreoModiPass().NuevoUsuario(DESTINO, "x")),
                correo("CorreoRechaza", () -> new CorreoRechaza().enviaCorreo("1", "", "", DESTINO, "'1'")));
    }

    private static Arguments correo(String nombre, Runnable envio) {
        return Arguments.of(nombre, envio);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("correos")
    void sinConfiguracionNoEnviaYAvisa(String nombre, Runnable envio) throws IOException {
        configurar("CORREO_USUARIO=\nCORREO_CONTRASENA=\n");
        envio.run();
        assertEquals(0, smtp.conexiones());
        assertEquals(1, avisos.size(), "un aviso por correo no enviado");
        assertEquals(Level.WARNING, avisos.get(0).getLevel());
        String texto = avisos.get(0).getMessage();
        assertTrue(texto.startsWith("Correo NO enviado ("), texto);
        assertTrue(texto.contains("falta CORREO_USUARIO y CORREO_CONTRASENA en ") && texto.contains("prueba.env"), texto);
    }

    @Test
    void siSoloFaltaUnDatoDiceCual() throws IOException {
        configurar("CORREO_USUARIO=sialss@prueba.invalid\n");
        assertFalse(CuentaCorreo.disponible("prueba"));
        assertTrue(avisos.get(0).getMessage().contains("falta CORREO_CONTRASENA en "));
        configurar("CORREO_CONTRASENA=ficticia-1\n");
        assertFalse(CuentaCorreo.disponible("prueba"));
        String texto = avisos.get(1).getMessage();
        assertTrue(texto.contains("falta CORREO_USUARIO en "), texto);
        assertFalse(texto.contains("ficticia-1"), "la contraseña nunca va al log");
    }

    @Test
    void servidorYPuertoPorOmision() throws IOException {
        Path env = Files.writeString(carpeta.resolve("vacio.env"), "CORREO_SERVIDOR=\nCORREO_PUERTO=\n");
        System.setProperty("sialss.env", env.toString());
        Entorno.iniciar("SIALSS");
        Session s = CuentaCorreo.sesion();
        assertEquals("smtp.gmail.com", s.getProperty("mail.smtp.host"));
        assertEquals("587", s.getProperty("mail.smtp.port"));
        assertEquals("true", s.getProperty("mail.smtp.starttls.enable"));
    }

    @ParameterizedTest(name = "alta = {0}")
    @ValueSource(booleans = {true, false})
    void avisoDeContrasenaSoloLlegaAlUsuarioYNoLaLleva(boolean alta) throws Exception {
        configurar("CORREO_USUARIO=sialss@prueba.invalid\nCORREO_CONTRASENA=ficticia-1\n");
        if (alta) {
            new CorreoModiPass().NuevoUsuario(DESTINO, "jperez");
        } else {
            new CorreoModiPass().enviaCorreo(DESTINO, "jperez");
        }
        assertTrue(avisos.isEmpty());
        assertEquals(1, smtp.conexiones());
        assertEquals(List.of("RCPT TO:<" + DESTINO + ">"), smtp.destinatarios, "sin copia a otra cuenta");
        MimeMessage m = new MimeMessage(CuentaCorreo.sesion(),
                new ByteArrayInputStream(smtp.mensaje.getBytes(StandardCharsets.ISO_8859_1)));
        assertEquals("sialss@prueba.invalid", m.getFrom()[0].toString());
        String texto = m.getContent().toString();
        assertTrue(texto.contains("Usuario: jperez"), texto);
        assertTrue(texto.contains("la contraseña no se envía por correo"), texto);
        assertFalse(texto.contains("Password:"), texto);
    }

    /** Servidor SMTP mínimo en 127.0.0.1: acepta todo, no reenvía nada y guarda lo recibido. */
    private static final class SmtpSimulado implements AutoCloseable {

        private final ServerSocket servidor = new ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"));
        private final List<Boolean> recibidas = new CopyOnWriteArrayList<>();
        final List<String> destinatarios = new CopyOnWriteArrayList<>();
        volatile String mensaje = "";

        SmtpSimulado() throws IOException {
            Thread t = new Thread(() -> {
                while (!servidor.isClosed()) {
                    try (Socket s = servidor.accept()) {
                        recibidas.add(true);
                        atender(s);
                    } catch (IOException e) {
                        // Cerrado al terminar la prueba.
                    }
                }
            });
            t.setDaemon(true);
            t.start();
        }

        int puerto() {
            return servidor.getLocalPort();
        }

        int conexiones() {
            return recibidas.size();
        }

        private void atender(Socket s) throws IOException {
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.ISO_8859_1));
            OutputStream out = s.getOutputStream();
            responder(out, "220 simulado");
            for (String l = in.readLine(); l != null; l = in.readLine()) {
                String orden = l.toUpperCase();
                if (orden.startsWith("EHLO")) {
                    responder(out, "250-simulado\r\n250 AUTH PLAIN");
                } else if (orden.startsWith("AUTH")) {
                    responder(out, l.split(" ").length > 2 ? "235 ok" : "334 ");
                } else if (orden.startsWith("RCPT")) {
                    destinatarios.add(l);
                    responder(out, "250 ok");
                } else if (orden.equals("DATA")) {
                    responder(out, "354 siga");
                    StringBuilder b = new StringBuilder();
                    for (l = in.readLine(); l != null && !l.equals("."); l = in.readLine()) {
                        b.append(l).append("\r\n");
                    }
                    mensaje = b.toString();
                    responder(out, "250 ok");
                } else if (orden.startsWith("QUIT")) {
                    responder(out, "221 adios");
                    return;
                } else {
                    responder(out, "250 ok");
                }
            }
        }

        private static void responder(OutputStream out, String texto) throws IOException {
            out.write((texto + "\r\n").getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
        }

        @Override
        public void close() throws IOException {
            servidor.close();
        }
    }
}

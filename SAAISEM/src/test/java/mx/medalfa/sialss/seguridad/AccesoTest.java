/*
 * Document   : AccesoTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Accesos, perfiles y política de sesión")
class AccesoTest {

    @ParameterizedTest(name = "Auditoría admite el perfil \"{0}\"")
    @ValueSource(strings = {"28", "1", "100", " 1 "})
    void auditoriaAdmite(String perfil) {
        assertTrue(Acceso.AUDITORIA.permitePerfil(perfil));
    }

    @ParameterizedTest(name = "Auditoría rechaza el perfil \"{0}\"")
    @ValueSource(strings = {"2", "5", "11", ""})
    void auditoriaRechaza(String perfil) {
        assertFalse(Acceso.AUDITORIA.permitePerfil(perfil));
    }

    @Test
    void auditoriaRechazaPerfilNulo() {
        assertFalse(Acceso.AUDITORIA.permitePerfil(null));
    }

    @Test
    void almacenYComprasAdmitenTodos() {
        assertTrue(Acceso.ALMACEN.permitePerfil("11"));
        assertTrue(Acceso.COMPRAS.permitePerfil("2"));
    }

    @Test
    void tablasYPaginas() {
        assertTrue(Acceso.ALMACEN.usaTbUsuario());
        assertTrue(Acceso.AUDITORIA.usaTbUsuario());
        assertFalse(Acceso.COMPRAS.usaTbUsuario());
        assertEquals("indexalmacen.jsp", Acceso.ALMACEN.paginaLogin);
        assertEquals("main_menuCompras.jsp", Acceso.COMPRAS.menu);
    }

    @Test
    void politicaPorDefecto() {
        assertEquals(3, PoliticaSesion.intentosMaximos());
        assertEquals("1", PoliticaSesion.tipoCompatible(PoliticaSesion.SUPERUSUARIO));
        assertEquals("5", PoliticaSesion.tipoCompatible("5"));
        assertTrue(PoliticaSesion.mensajeBloqueoPorIntentos().contains("3 intentos"));
    }
}

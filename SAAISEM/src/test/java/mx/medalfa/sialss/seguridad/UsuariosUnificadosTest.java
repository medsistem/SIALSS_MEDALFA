/*
 * Document   : UsuariosUnificadosTest
 * Created on : 01/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.medalfa.sialss.inventario.EstatusLote;
import mx.medalfa.sialss.usuarios.EstatusUsuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Usuarios en tb_usuarios, estatus de usuario y estado de lote")
class UsuariosUnificadosTest {

    @ParameterizedTest(name = "{0}: usuarios con F_Acceso = {1}")
    @CsvSource({"ALMACEN, ALMACEN", "AUDITORIA, ALMACEN", "COMPRAS, COMPRAS"})
    void tablaYFiltro(String acceso, String usuarios) {
        Acceso a = Acceso.valueOf(acceso);
        assertEquals("tb_usuarios", a.tabla);
        assertEquals(usuarios, a.usuarios);
        assertEquals("F_Acceso = '" + usuarios + "'", a.condicion());
    }

    @ParameterizedTest(name = "Estatus \"{0}\" es válido")
    @ValueSource(strings = {"A", "S", "B", "V", "R"})
    void estatusValidos(String codigo) {
        assertTrue(EstatusUsuario.valido(codigo));
    }

    @ParameterizedTest(name = "Estatus \"{0}\" no es válido")
    @ValueSource(strings = {"", "a", "X", "AS", "' OR 1=1"})
    void estatusInvalidos(String codigo) {
        assertFalse(EstatusUsuario.valido(codigo));
    }

    @Test
    @DisplayName("Descripción y opciones del estatus")
    void descripcion() {
        assertEquals("Vacaciones", EstatusUsuario.descripcion("V"));
        assertEquals("Revisión", EstatusUsuario.descripcion("R"));
        assertEquals("", EstatusUsuario.descripcion(null));
        String op = EstatusUsuario.opciones("B");
        assertTrue(op.contains("<option value=\"B\" selected>Baja</option>"));
        assertEquals(5, op.split("<option").length - 1);
    }

    @Test
    @DisplayName("Medicamento entra VIGENTE y equipo DISPONIBLE")
    void estadoLotePorDefecto() {
        assertEquals(EstatusLote.VIGENTE, EstatusLote.porDefecto(EstatusLote.MEDICAMENTO));
        assertEquals(EstatusLote.DISPONIBLE, EstatusLote.porDefecto(EstatusLote.EQUIPO));
        assertEquals(1, EstatusLote.VIGENTE);
        assertEquals(19, EstatusLote.DISPONIBLE);
    }
}

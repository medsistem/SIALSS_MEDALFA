# Pruebas de SIALSS MDF

| Tipo | Dónde | Cómo se corre | Necesita |
|---|---|---|---|
| Unitarias (JUnit 6) | `src/test/java` | `mvn test` (Maven 3.6.3 o más nuevo, JDK 17) | Nada: no usan base ni el `.env` del servidor |
| Validación de campos (servidor) | `src/test/java/.../inventario/EntradaEquiposServletTest.java` | `mvn test` | Nada |
| Validación de campos (navegador) | `pruebas/validacion/entrada-equipos.validacion.js` | Abrir Entrada de Equipos, pegar el archivo en la consola (F12) | Sesión iniciada en un ambiente de prueba |
| Humo | `pruebas/humo/humo.ps1` | Ver abajo | Sistema arriba y un usuario de prueba |
| Carga | `pruebas/carga/` | k6, JMeter o `carga.ps1` | Un usuario de prueba por usuario virtual |
| Azure Boards y adjuntos | `pruebas/azure/` | `subir-azure.ps1` | Token de Azure DevOps en `AZURE_DEVOPS_PAT` |

Los resultados van a `pruebas/resultados/` (no se suben al repositorio). Las contraseñas y los tokens van en variables
de entorno o en `usuarios.csv`, que tampoco se suben. Nada de esto se corre contra producción: los scripts se niegan si
la URL no es `localhost` o un ambiente de prueba.

## Unitarias

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
& 'C:\Program Files\NetBeans-25\netbeans\java\maven\bin\mvn.cmd' test
```

En NetBeans: clic derecho al proyecto › Test. El Maven de `C:\Program Files\Apache Software Foundation` es 3.5.4 y no sirve
(el compilador pide 3.6.3).

## Humo

```powershell
$env:SIALSS_PRUEBA_CONTRASENA = '<contraseña del usuario de prueba>'
.\pruebas\humo\humo.ps1 -Base http://localhost:8094/SIALSS_MDF_1 -Usuario <usuario de prueba>
```

Entra con contraseña y abre todas las opciones del menú de ese usuario. Revisa HTTP 200, que no haya página de error,
traza de excepción o error de SQL, que no regrese al login, y que esté el pie común. Omite las URL con "eliminar",
"borrar" o "cerrar", porque abrirlas puede ejecutar la acción.

## Carga

- `paginas.csv`: pantallas de solo lectura y su peso (cuántas veces más se visita una que otra).
- `usuarios.ejemplo.csv`: cópielo como `usuarios.csv` con usuarios de prueba. El login de Almacén tiene sesión única:
  dos usuarios virtuales con el mismo usuario se sacan entre sí.
- `sialss-carga.k6.js`: `k6 run -e BASE=http://localhost:8094/SIALSS_MDF_1 -e ESCENARIO=carga -e USUARIOS=20 sialss-carga.k6.js`.
  Los escenarios son `humo`, `carga`, `estres`, `picos` y `resistencia`. Pasa si hay menos de 1 % de errores, el p95 es
  menor a 2 s y el login tarda menos de 3 s en el p95.
- `sialss-carga.jmx`: `jmeter -n -t sialss-carga.jmx -Jusuarios=20 -Jsubida=120 -Jduracion=600 -l resultados.jtl -e -o reporte`.
- `carga.ps1`: simulador en PowerShell para una prueba rápida sin instalar nada:
  `.\pruebas\carga\carga.ps1 -Usuarios .\pruebas\carga\usuarios.csv -Virtuales 5 -Segundos 120`.

## Azure DevOps

```powershell
.\pruebas\azure\subir-azure.ps1 -Organizacion <org> -Proyecto <proyecto> -Proceso Agile             # simulación
$env:AZURE_DEVOPS_PAT = '<token>'
.\pruebas\azure\subir-azure.ps1 -Organizacion <org> -Proyecto <proyecto> -Proceso Agile -Ejecutar   # crea o actualiza
.\pruebas\azure\subir-azure.ps1 -Organizacion <org> -Proyecto <proyecto> -Adjuntos .\pruebas\resultados\humo-*.csv -AdjuntarA 'Prueba de humo (pruebas/humo/humo.ps1)' -Ejecutar
.\pruebas\azure\subir-azure.ps1 -ExportarCsv .\boards.csv -Proceso Agile                            # CSV para importar a mano
```

El plan está en `boards-sialss.json` (épica › funcionalidades › historias, tareas y defectos). Si lo vuelve a correr, no
duplica: busca cada elemento por tipo y título, con la etiqueta `SIALSS_MDF`.

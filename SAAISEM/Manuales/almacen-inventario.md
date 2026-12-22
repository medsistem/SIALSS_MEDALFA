# Almacén › Inventario

Opciones para mover, consultar y ubicar el inventario.

## Captura de Conteo

**Para qué sirve:** Contar a ciegas, ubicación por ubicación, las piezas de un inventario físico o cíclico abierto.

**Quién la ve:** Perfiles 100 y 1.

**Cómo llegar:** Menú › Inventario › Captura de Conteo.

**Paso a paso:**
1. Elige el **Inventario**. Abajo salen las **Ubicaciones por contar** que te tocan: las asignadas a ti y las que son para cualquier contador.
2. En **1. Escanee la ubicación** escanea o escribe la ubicación (código, clave o nombre de la ubicación) y da clic en **Abrir**.
3. En **2. Escanee el lote** escanea el código de barras, o escribe el lote, la clave o el folio, y da clic en **Buscar**. Si salen varios lotes, elige el que tienes en la mano.
4. En **3. Piezas contadas** escribe las piezas y da clic en **Agregar**. El lote queda en **Contado en esta ubicación**; si lo vuelves a agregar, la cantidad se suma.
5. Repite con cada lote que encuentres. Si la ubicación está vacía, no agregues nada.
6. Da clic en **Terminar ubicación**. Lo que no contaste queda en 0. Con **Dejar para después** sales sin guardar; lo capturado se queda en esta computadora para cuando regreses.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Inventario | Inventario abierto que se está contando | Sí |
| Ubicación | Ubicación que vas a contar | Sí |
| Lote | Código de barras, lote, clave o folio | Sí, por cada lote |
| Piezas contadas | Piezas físicas, de 0 a 9,999,999 | Sí |

**Mensajes y errores frecuentes:**
- "La ubicación … no existe.", "… no es de este inventario.", "… ya está contada." o "… está asignada a …": revisa la ubicación o elige otra de tu lista.
- "Hay diferencias fuera de la tolerancia: la ubicación pasa a segundo conteo, que debe hacer otra persona.": otro contador la vuelve a contar; sale en su lista.
- "El segundo conteo de esta ubicación lo debe hacer otra persona (el primero lo hizo …)": pide que otro contador la cuente.
- "la cantidad no puede ser negativa" o "la cantidad es demasiado grande": corrige las piezas.

**Notas:** El conteo es **a ciegas**: la pantalla nunca muestra la existencia del sistema. Si encuentras lotes que el sistema no tiene en esa ubicación, se registran como **encontrados** y se revisan en **Revisión y Ajuste de Inventario**. Contar no cambia la existencia: eso solo pasa al autorizar el ajuste.

## Captura Movimiento

**Para qué sirve:** Registrar un movimiento al inventario (entrada o salida por concepto) de claves y lotes.

**Quién la ve:** Perfiles 100, 1, 2, 3 y 5.

**Cómo llegar:** Menú › Inventario › Captura Movimiento.

**Paso a paso:**
1. Da clic en **Nuevo Folio**.
2. Elige el **Movimiento** (concepto) y la **Fecha de Entrega**.
3. Captura la clave en **Ingrese CLAVE** y da clic en **Buscar**. Se muestran la **Clave** y su **Descripción**.
4. Captura la cantidad en **Ingresé Cantidad** y da clic en el segundo **Buscar** para elegir el lote.
5. Elige el lote; la clave se agrega a la tabla (**Clave**, **Lote**, **Caducidad**, **Ubicación**, **Marca**, **Cantidad**, **Remover**). Repite con cada clave.
   - Si el lote no existe, da clic en **Nuevo Lote**. Se abre la ventana **Alta de lote** con la clave, su descripción y el proyecto. Captura **Lote**, **Caducidad**, **Fabricación**, **Código de barras** (escríbelo o da clic en **Generar** para tomar el siguiente consecutivo), **Origen**, **Marca**, **Proveedor**, **Ubicación** y **Estado del lote** (VIGENTE por defecto). Da clic en **Guardar lote** y confirma; luego regresa a Captura Movimiento y da clic en **Buscar** para verlo en la lista.
   - Si el proyecto es **TI** o la clave es un equipo (no medicamento ni material de curación), la ventana dice **Alta de lote de equipo** con la etiqueta **Equipo**: el lote se llama **Serie o lote**, pide el **Modelo** (los de la marca elegida; si no está, escríbelo en **Otro modelo** y se da de alta en esa marca), la **Caducidad** es opcional (sin ella queda 31/12/2035) y el estado por defecto es DISPONIBLE. Al guardar, el equipo también se registra en la tabla de equipos (Entrada de equipos), salvo que ese lote ya estuviera ahí.
6. Para quitar una clave, da clic en el botón de eliminar del renglón y confirma.
7. Captura las **Observaciones**.
8. Da clic en **Confirmar Movimiento**, o en **Cancelar Movimiento** para anularlo.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Movimiento | Concepto del movimiento (entrada o salida) | Sí |
| Fecha de Entrega | Fecha del movimiento; no puede ser anterior a hoy | Sí |
| Ingrese CLAVE | Clave del insumo | Sí |
| Ingresé Cantidad | Piezas a mover; solo números, de 1 a 10000 | Sí |
| Observaciones | Motivo o comentario del movimiento | Sí, para confirmar |

**Mensajes y errores frecuentes:**
- "Seleccione Movimiento", "Seleccione Fecha de Entrega", "Escriba una Clave", "Escriba una cantidad": captura o elige el dato que falta.
- "Favor de Capturar Toda la información": faltan datos.
- "La cantidad debe ser mayor a cero": captura una cantidad válida.
- "Insumo sin Existencias": la clave no existe en el catálogo o no tiene existencia.
- "Favor de agregar Observación": captura las **Observaciones** antes de confirmar.
- "Seguro que desea eliminar esta clave?" y "Seguro de CANCELAR?": confirma solo si estás seguro.
- "Movimiento Eliminada Correctamente": se canceló el movimiento.
- En **Alta de lote**: "Se registró correctamente" (el lote quedó dado de alta); "Ya existe en esa ubicación" (ese lote ya está en la ubicación elegida; úsalo desde la lista); "Falta o no es válido: …" (captura el dato que dice); "Seleccione un estado del lote válido"; "También quedó en la tabla de equipos" o "El equipo ya estaba en la tabla de equipos" (solo equipos); "Elija o escriba el modelo del equipo" o "El modelo elegido no existe" (elige el modelo de la lista o escríbelo en Otro modelo); "No se pudo generar el código de barras" o "No se pudo registrar el lote" (intenta de nuevo; si sigue, avisa a sistemas).
- "Error al Generar la remisión, Contacte con el área de Sistemas": repórtalo.

**Notas:** La pantalla muestra el proyecto con el que trabajas. Los conceptos se dan de alta en **Concepto Movimiento** (módulo Consulta).

## Existencia Disponible

**Para qué sirve:** Consultar la existencia disponible por proyecto.

**Quién la ve:** Perfil 17.

**Cómo llegar:** Menú › Inventario › Existencia Disponible.

**Paso a paso:**
1. Elige el proyecto en **Seleccione Proyecto**.
2. En **Consulta**, elige **Existencias Disponibles**. La tabla se llena sola.
3. Revisa los totales **No. Claves** y **Total**.
4. Da clic en **Descargar** para obtener el archivo.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Seleccione Proyecto | Proyecto a consultar | Sí |
| Consulta | **Existencias Disponibles** | Sí |

**Mensajes y errores frecuentes:**
- "Error grave contactar con el departamento de sistemas": repórtalo.

**Notas:** La tabla muestra proyecto, clave, descripción, tipo de insumo, lote, caducidad, cantidad, origen, estatus, orden de suministro y ubicación. "Disponible" significa que no se incluyen las ubicaciones que el sistema tiene marcadas como excluidas; no se encontró que se descuente lo apartado por remisiones en proceso.

## Estado de Lote

**Para qué sirve:** Cambiar el estado de un lote ya ingresado (por ejemplo, de **VIGENTE** a **CUARENTENA**, **CADUCADO** o **MERMA**; en equipos, de **DISPONIBLE** a **MANTENIMIENTO** u **OPERATIVO**).

**Quién la ve:** Perfiles 100, 1 y 5.

**Cómo llegar:** Menú › Inventario › Estado de Lote.

**Paso a paso:**
1. Escribe la **clave**, el **lote** o el **folio** y da clic en **Buscar**. Se muestran hasta 200 lotes, primero los que tienen existencia.
2. En la columna **Estado del lote**, elige el nuevo estado. Entre dos estados surtibles se guarda al elegirlo.
3. Si el cambio bloquea o libera el lote, escribe el **motivo**. Marca **Aplicar a todas las ubicaciones de este lote** si corresponde (ya viene marcada en CUARENTENA y RETIRO) y da clic en **Guardar estado**. Arriba aparece la confirmación.

**Qué estados se pueden remisionar:**

| Tipo de remisión | Estados que pueden salir |
|---|---|
| Normal y Próximos a caducar | VIGENTE, RED FRÍA, APE, CONTROLADO, PRÓXIMO A CADUCAR, PRORROGADO, OPERATIVO y DISPONIBLE |
| Caducados | Los anteriores y CADUCADO |
| Para destrucción | Todos, excepto CUARENTENA y RETIRO |

**Estados:**
- Medicamentos: VIGENTE (por defecto), CADUCADO, MERMA, CUARENTENA, DESTRUCCIÓN, RED FRÍA, APE, CONTROLADO, PRÓXIMO A CADUCAR, PRORROGADO, EN TRÁMITE, MODIFICADO, REVOCADO, CANCELADO, DAÑADO, OBSOLETO, MANTENIMIENTO, OPERATIVO, RECHAZADO, DEVOLUCIÓN y RETIRO.
- Equipos: DISPONIBLE (por defecto), OPERATIVO, MANTENIMIENTO, DAÑADO, OBSOLETO, EN TRÁMITE, CANCELADO, REVOCADO, RECHAZADO, DEVOLUCIÓN y RETIRO.

**Mensajes y errores frecuentes:**
- "Ese estado no aplica a un lote de medicamento." (o de equipo): elige un estado de su lista.
- "Escriba el motivo del cambio de estado.": el motivo es obligatorio al bloquear o liberar un lote.
- "La página caducó. Recárguela e intente de nuevo.": recarga la pantalla.

**Notas:** El estado se captura al ingresar (Entrada Manual, Verificar OC y Entrada de Equipos) y se ve en la verificación, en Existencias por Proyecto (Por lote y Por ubicación), Kardex Claves, Kardex por día y Ubicaciones, y en sus archivos de Excel. Cada renglón es el lote en una ubicación. Cada cambio guarda estado anterior, nuevo, motivo, usuario y fecha. Si un lote en CUARENTENA o RETIRO se pasa a una ubicación nueva, conserva su estado.

## Existencias por Proyecto

**Para qué sirve:** Consultar las existencias por proyecto, clave y lote.

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5, 6 y 17.

**Cómo llegar:** Menú › Inventario › Existencias por Proyecto.

**Paso a paso:**
1. Elige el proyecto en **Seleccione Proyecto**.
2. Elige cómo ver la existencia: **Global**, **Lote** o **Ubicación**.
3. Da clic en **Mostrar Todos** para ver todo el inventario o filtra en la tabla.
4. Revisa el **Total** y da clic en **Descargar** para exportar.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Seleccione Proyecto | Proyecto a consultar | Sí |
| Global / Lote / Ubicación | Nivel de detalle de la consulta (trae **Global** de inicio) | Sí |

**Mensajes y errores frecuentes:**
- "Error grave contactar con el departamento de sistemas": repórtalo.

**Notas:** En **Lote** y **Ubicación** la tabla y el Excel traen la columna **Estado del lote** (VIGENTE, CUARENTENA, etc.). Si un lote está en varias ubicaciones con estados distintos, en **Lote** salen todos separados por coma. En **Global** no sale, porque junta todos los lotes de la clave.

## Kardex Claves

**Para qué sirve:** Ver todos los movimientos de una clave (ingresos, egresos y redistribución) en un periodo.

**Quién la ve:** Perfiles 100, 1, 2, 3, 5, 6 y 17.

**Cómo llegar:** Menú › Inventario › Kardex Claves.

**Paso a paso:**
1. Captura la **Clave** o la **Descripción** (al escribir se sugieren coincidencias) y da clic en el botón de buscar.
2. Si quieres acotar el periodo, captura **Fecha Inicial** y **Fecha Final**.
3. Para afinar, elige el **Lote** (la **Caducidad** y el **Origen** se llenan al elegirlo) y da clic en el botón de buscar de esa fila.
4. Consulta las tablas **Ingresos / Egresos** y **Redistribución en Almacén**, y la **Existencia Actual**.
5. Para obtener el kardex en un archivo, da clic en el botón de descarga (el de guardar).

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Clave | Clave del insumo | Sí, si no capturas la descripción |
| Descripción | Descripción del insumo | Sí, si no capturas la clave |
| Fecha Inicial / Fecha Final | Periodo a consultar | No; la pantalla no las exige |
| Lote, Caducidad | Lote del insumo; la caducidad corresponde a ese lote | No |
| Origen | Origen del lote (solo lectura) | No |

**Mensajes y errores frecuentes:**
- "Atención: Favor de verificar criterios de búsqueda": captura la clave o la descripción, o busca primero la clave antes de buscar por lote o descargar.
- "Error Contactar al departamento de sistemas": repórtalo.

**Notas:** La lista de **Lote** muestra el estado de cada lote; al elegirlo sale arriba en **Estado del lote**. Las tablas de movimientos y el archivo descargado también traen la columna **Estado del lote** (el estado actual del lote, no el que tenía el día del movimiento).

## Kardex por día

**Para qué sirve:** Ver los movimientos de todas las claves en un día.

**Quién la ve:** Perfiles 100, 1, 2, 3, 5 y 6.

**Cómo llegar:** Menú › Inventario › Kardex por día.

**Paso a paso:**
1. Captura la **Fecha**.
2. Consulta **Ingresos / Egresos** y **Redistribución en Almacén**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Fecha | Día a consultar | Sí |

**Mensajes y errores frecuentes:** Ninguno identificado.

**Notas:** Las tablas y el archivo descargado traen la columna **Estado del lote** (el estado actual del lote).

## Planeación de Inventarios

**Para qué sirve:** Crear inventarios totales o cíclicos, ver la clasificación ABC, asignar contadores y cancelar inventarios.

**Quién la ve:** Perfiles 100 y 1.

**Cómo llegar:** Menú › Inventario › Planeación de Inventarios.

**Paso a paso:**
1. En **Nuevo inventario**, elige **¿Qué se va a contar?**:
   - **Inventario total**: todas las ubicaciones con existencia.
   - **Cíclico por ubicación**: las ubicaciones que empiezan con los **Prefijos de ubicación** (zona, pasillo o rack), incluidas las vacías.
   - **Cíclico por clave**: las ubicaciones donde están las claves que escribas.
   - **Cíclico por clasificación ABC**: las claves de las clases A, B o C que elijas. Puedes dejar solo las que ya les toca contar.
   - **Cíclico al azar**: una muestra de **Ubicaciones al azar**.
2. Elige el **Proyecto** (o **Todos los proyectos**) y escribe la **Descripción**, la **Fecha programada** y la **Tolerancia (piezas)**.
3. Da clic en **Vista previa** para ver cuántas ubicaciones, lotes y piezas entran.
4. Da clic en **Crear inventario**. En ese momento se guarda la existencia del sistema de cada lote: es la foto contra la que se compara el conteo.
5. En **Inventarios abiertos**, da clic en **Asignar contador** para darle las ubicaciones a una persona (todas o solo las que empiezan con un texto), o déjalas para **Cualquier contador**.
6. Para anular un inventario que no se ha ajustado, da clic en **Cancelar inventario** y escribe el motivo.
7. **Ver clasificación ABC** muestra cada clave con su clase, sus salidas, el último conteo y el siguiente.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| ¿Qué se va a contar? | Tipo y criterio del inventario | Sí |
| Prefijos de ubicación, claves o clases | Según el criterio, separados por coma o espacio (máximo 200) | Sí, según el criterio |
| Ubicaciones al azar | Cuántas ubicaciones tomar, de 1 a 3,000 | Sí, si es al azar |
| Proyecto | Proyecto a contar, o todos | Sí |
| Descripción | De 5 a 150 letras | Sí |
| Fecha programada | No puede ser anterior a hoy | Sí |
| Tolerancia (piezas) | Diferencia que se acepta sin pedir segundo conteo | Sí |

**Mensajes y errores frecuentes:**
- "Elija el criterio del inventario.", "Escriba al menos un prefijo de ubicación…", "Escriba al menos una clave." o "Elija las clases a contar (A, B o C).": completa el criterio.
- "La descripción debe tener de 5 a 150 letras.", "Escriba la fecha programada.", "La fecha programada no puede ser anterior a hoy." o "La tolerancia debe ser de 0 a …": corrige el dato.
- "El criterio da … ubicaciones": el inventario es muy grande (máximo 3,000 ubicaciones). Divídelo en varios.
- "El usuario … no existe": elige el contador de la lista.
- "Escriba el motivo (de 5 a 200 letras).": aparece al cancelar un inventario.

**Notas:**
- Una ubicación no puede estar en dos inventarios abiertos. Al crear el segundo, las que ya están en otro se quedan fuera y la vista previa lo avisa.
- Las ubicaciones **no se bloquean** durante el conteo. Si un lote tiene movimientos después de crear el inventario, la revisión lo marca y pide reconteo antes de ajustar.
- La **clasificación ABC** es por rotación: salidas de los últimos 180 días, sin contar ajustes ni cancelaciones. Clase **A** hasta el 80 % de las salidas, **B** hasta el 95 % y **C** el resto, incluidas las claves sin salidas. Se cuentan cada 30 días (A), 90 (B) y 180 (C).

## Redistribución HH

**Para qué sirve:** Mover el inventario entre ubicaciones con el equipo de mano (HH). Con **Por clave de insumo** puedes mover varias claves y lotes en una sola confirmación.

**Quién la ve:** Perfiles 100 y 1.

**Cómo llegar:** Menú › Inventario › Redistribución HH.

**Paso a paso:**
1. Elige una de las tres tarjetas (cada una dice qué hace): **Insumo recién ingresado** (lo que acaba de entrar), **Insumo ya ubicado** (lo que ya está en una ubicación) o **Por clave de insumo** (todos los lotes de una o varias claves).
2. Identifica el insumo a mover:
   - En **Insumo recién ingresado**, captura el **CB del Insumo a Mover** y da clic en **Leer Insumo**; o da clic en **Por Ubicar** para ver lo que aún no tiene ubicación.
   - En **Insumo ya ubicado**, captura la **Ubicación** o el **CB Ubicación** y da clic en **Leer Ubicación**.
   - En **Por clave de insumo**, sigue los pasos del apartado de abajo.
3. En las dos primeras tarjetas, en la tabla (**Proyecto**, **Clave**, **Lote**, **Caducidad**, **Ubicación**, **Cantidad**, **Origen**), da clic en **Seleccionar** en el renglón que vas a mover. **Regresar** vuelve a las opciones.
4. Revisa los datos del insumo, captura la **Cantidad a Mover** y el **CB de Nueva Ubicación**.
5. Da clic en **Redistribuir** y confirma.

**Por clave de insumo (varias claves a la vez):**
1. En **Clave del insumo o lote**, escribe al menos 2 caracteres de la clave o de la descripción y elige la clave de la lista (muestra su existencia). También puedes dar clic en **Agregar clave**. Puedes agregar hasta 50 claves; cada una queda como una etiqueta que se quita con la **×**. **Por Ubicar** muestra los lotes que aún no tienen ubicación.
2. En la tabla **Insumos Médicos** aparecen los lotes con existencia (**Existencia**, **Disponible**, **Origen**). Usa **Buscar en la tabla** para filtrar.
3. En el renglón del lote captura la **Cantidad a mover** y la **Ubicación nueva** (clave o código de barras; el campo autocompleta) y da clic en **Agregar**.
4. Repite con los lotes que necesites. Cada movimiento se suma a **Movimientos por confirmar** (**Sale de**, **Va a**, **Cantidad**). Con **Quitar** sacas uno; con **Vaciar lista** quitas todos sin mover nada.
5. Da clic en **Confirmar movimientos** y confirma. Todos los movimientos se guardan juntos: si uno falla, no se guarda ninguno.
6. Si prefieres mover por archivo, da clic en **Carga por Excel** (aparece solo si tienes **Carga de Redistribución**).

**Merma, destrucción, cuarentena o resguardo:** cuando la **Ubicación nueva** es de ese tipo, al dar **Agregar** se pide un **Motivo** (de 5 a 100 letras) que queda en la observación del kardex. Al dar **Confirmar movimientos** se pide además tu contraseña.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| CB del Insumo a Mover | Código de barras del insumo | Sí, en **Insumo recién ingresado** |
| Ubicación / CB Ubicación | Ubicación origen o su código de barras | Una de las dos, en **Insumo ya ubicado** |
| Clave del Insumo a Mover | Clave del insumo | Sí, en **Por Clave de Insumo** |
| Cantidad a Mover | Piezas a mover; solo números, de 1 hasta lo disponible | Sí |
| CB de Nueva Ubicación | Código de barras de la ubicación destino | Sí |
| Clave del insumo o lote (Por clave de insumo) | Clave o parte de la descripción; elígela de la lista | Sí, al menos una |
| Cantidad a mover / Ubicación nueva (por lote) | Piezas enteras sin pasar de lo disponible, y clave o código de barras de la ubicación | Sí |
| Motivo | De 5 a 100 letras; solo si la ubicación nueva es de merma, destrucción, cuarentena o resguardo | Solo en esos casos |
| Contraseña | Tu contraseña, al confirmar movimientos a esas ubicaciones | Solo en esos casos |

**Mensajes y errores frecuentes:**
- "La Cantidad a mover no puede ser mayor a la cantidad en existencia.": captura una cantidad menor o igual a la existente.
- "La Cantidad a mover no puede ser vacio": captura la cantidad.
- "La Ubicación no puede ser vacio": captura el código de la ubicación destino.
- "La Ubicación no puede ser igual a la anterior": elige otra ubicación destino.
- "Seguro que desea hacer la redistribución?": confirma solo si estás seguro.
- "Ubicación no válida": el código de la ubicación destino no existe.
- "Este insumo está apartado con N piezas": parte de la existencia está comprometida en remisiones en proceso; la cantidad máxima a mover es la diferencia.
- "No se puede mover este insumo.": el insumo no se puede redistribuir.
- "Escriba una clave o un lote." / "La clave … ya está en la lista." / "Puede elegir hasta 50 claves a la vez.": captura la clave, no repitas claves o quita alguna.
- "La cantidad a mover no puede ser mayor a lo disponible.": ya sumaste otros movimientos del mismo lote; captura una cantidad menor.
- "La ubicación nueva no puede ser la misma de la que sale.": elige otra ubicación.
- "… es una ubicación de otro proyecto … no puede cambiar de proyecto": el lote no cambia de proyecto; elige una ubicación general o de su proyecto.
- "Escriba el motivo (al menos 5 letras)." / "El motivo tiene N letras; el máximo es 100.": ajusta el motivo.
- "Contraseña incorrecta. Le quedan N intentos.": vuelve a escribirla. Al tercer error no se guarda nada y la página caduca: recárgala (la lista se conserva).
- "La página caducó. Recárguela e intente de nuevo.": recarga la pantalla.
- "No se guardó ningún movimiento. Movimiento N: …": corrige el movimiento marcado en rojo en la lista, o quítalo, y confirma otra vez.

**Notas:** La lista de **Movimientos por confirmar** se conserva si recargas la página. Algunas ubicaciones destino están restringidas (por ejemplo, de conciliación o de caducos) y bloquean el botón **Redistribuir**. Algunos renglones (como los de ubicaciones de acopio o de merma de red fría) aparecen con **Seleccionar** desactivado. Mover lo que está en ACOPIO, o desde y hacia conciliación y ubicaciones "AT", solo es posible si tu usuario tiene ese permiso especial; si no lo tienes, pídelo a Sistemas.

## Reporte de Exactitud

**Para qué sirve:** Medir qué tan exacto fue cada inventario y cada contador.

**Quién la ve:** Perfiles 100 y 1.

**Cómo llegar:** Menú › Inventario › Reporte de Exactitud.

**Paso a paso:**
1. Escribe el periodo en **Creados del** y **al**, y da clic en **Consultar**.
2. **Por inventario** muestra los renglones contados, cuántos no tienen diferencia, la exactitud, las piezas y el importe de la diferencia.
3. **Por contador (primer conteo)** muestra la exactitud del primer conteo de cada persona.

**Notas:** Exactitud = renglones sin diferencia ÷ renglones contados, con un decimal. Solo cuentan los inventarios con conteo, ajustados o abiertos; los cancelados no cuentan.

## Revisión y Ajuste de Inventario

**Para qué sirve:** Comparar el conteo contra el sistema, pedir reconteos, descargar el Excel o el acta y autorizar el ajuste del inventario.

**Quién la ve:** Perfiles 100 y 1. Para **Autorizar ajuste** el usuario necesita además el permiso **INV_AUTORIZA_AJUSTE**, que da el administrador en los permisos por usuario.

**Cómo llegar:** Menú › Inventario › Revisión y Ajuste de Inventario.

**Paso a paso:**
1. Elige el **Inventario**. Arriba sale el resumen: ubicaciones contadas, renglones, piezas e importe de la diferencia, y por qué todavía no se puede ajustar (por ejemplo "Falta 1 ubicación").
2. En **Ubicaciones** ves el estado de cada una (pendiente, segundo conteo o contada) y si algún lote **se movió** después de crear el inventario.
3. Marca las ubicaciones que quieras volver a contar y da clic en **Pedir reconteo de las marcadas**. Se guarda otra vez la existencia del sistema y regresan a **Captura de Conteo**.
4. En **Comparativo por lote** revisa la existencia del sistema, el primer y el segundo conteo, el final, la diferencia y el importe. Usa **Buscar** para filtrar por clave, lote o ubicación.
5. **Descargar Excel** baja el comparativo. **Acta para imprimir** abre el acta del inventario con espacio para firmas.
6. Cuando todo está contado y no hay movimientos pendientes, da clic en **Autorizar ajuste**, escribe el **Motivo** y **Su contraseña o PIN**, y da clic en **Aplicar ajuste**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Inventario | Inventario a revisar | Sí |
| Motivo | De 5 a 200 letras; queda en el kardex | Sí, para ajustar |
| Su contraseña o PIN | La de tu usuario | Sí, para ajustar |

**Mensajes y errores frecuentes:**
- "Elija las ubicaciones que se van a volver a contar.": marca al menos una.
- "Contraseña o PIN incorrecto. Le quedan N intentos.": vuelve a escribirla. Al tercer error no se ajusta nada y la página caduca: recárgala.
- "No se aplicó ningún ajuste…": algo cambió mientras revisabas (un lote se movió, falta contar o el inventario ya no está abierto). Recarga y revisa.
- "El inventario … no existe o ya no está abierto.": ya se ajustó o se canceló.

**Notas:**
- El ajuste se guarda en un solo documento: los faltantes como **salida 68 SALIDA AJUSTE INVENTARIO** y los sobrantes como **entrada 13 ENTRADA AJUSTE INVENTARIO**, con el motivo en el kardex. Un lote encontrado que no estaba en esa ubicación se da de alta ahí con los datos de su folio.
- Si algo falla, no se guarda ningún ajuste. Después de ajustar, el inventario queda **AJUSTADO** con su documento y ya no se puede cambiar.
- Si la diferencia está dentro de la tolerancia, vale el primer conteo; si no, vale el segundo, que hace otra persona.

## Transferencia entre Proyectos

**Para qué sirve:** Pasar piezas de un lote de un proyecto a otro, con la misma ubicación o con una nueva. Puedes transferir varias claves y lotes en una sola confirmación.

**Quién la ve:** Perfiles 100 y 1.

**Cómo llegar:** Menú › Inventario › Transferencia entre Proyectos.

**Paso a paso:**
1. En **Clave del insumo o lote**, escribe la clave o parte de la descripción, elígela de la lista y da clic en **Agregar clave**. Puedes agregar hasta 50 claves; cada una queda como etiqueta que se quita con la **×**.
2. En la tabla **Lotes con existencia** aparecen los lotes de esas claves (**Proyecto**, **Clave**, **Lote**, **Caducidad**, **Folio**, **Ubicación**, **Disponible**). Usa **Buscar en la tabla** para filtrar.
3. En el renglón del lote captura la **Cantidad**, elige el **Proyecto nuevo** y, si cambia de lugar, escribe la **Ubicación donde queda** (se propone la que ya tiene).
4. Da clic en **Agregar**. El movimiento pasa a **Transferencias por confirmar** (**De proyecto**, **A proyecto**, **Ubicación**, **Cantidad**). Con **Quitar** sacas uno; con **Vaciar lista** quitas todos sin transferir nada.
5. Da clic en **Confirmar transferencias**.
6. En la ventana **Autorizar transferencia**, escribe el **Motivo** y **Su contraseña**, y da clic en **Confirmar**.
7. Al terminar verás **Transferencia guardada** con el número de documento y los folios de lote nuevos.
8. Si prefieres hacerlo por archivo, da clic en **Carga por Excel** (aparece solo si tienes **Carga de Transferencia entre Proyectos**).

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Clave del insumo o lote | Clave o parte de la descripción; elígela de la lista | Sí, al menos una |
| Cantidad | Piezas enteras mayores a 0, sin pasar de lo disponible | Sí |
| Proyecto nuevo | Proyecto al que pasa el lote; debe ser distinto al actual | Sí |
| Ubicación donde queda | Clave o código de barras de la ubicación; si no la cambias, se queda la misma | No |
| Motivo | De 5 a 100 letras; queda en la observación del kardex | Sí |
| Su contraseña | Tu contraseña, para autorizar | Sí |

**Mensajes y errores frecuentes:**
- "Escriba una clave o un lote." / "Puede elegir hasta 50 claves a la vez.": captura la clave o quita alguna.
- "Escriba la cantidad a transferir (piezas enteras mayores a 0).": captura la cantidad.
- "La cantidad no puede ser mayor a lo disponible.": captura una cantidad menor; lo apartado en remisiones no se puede transferir.
- "Elija el proyecto nuevo.": selecciona el proyecto.
- "ya es del proyecto …: elija otro proyecto": el proyecto nuevo debe ser distinto.
- "la clave … no está en el catálogo del proyecto …": la clave primero debe darse de alta en ese proyecto.
- "… es una ubicación de otro proyecto: elija una del proyecto … o una general": cambia la **Ubicación donde queda**.
- "la ubicación … no existe", "está en crossdock": usa otra ubicación o lote.
- "Escriba el motivo (de 5 a 100 letras)." / "Escriba su contraseña.": completa el dato.
- "Contraseña incorrecta. Le quedan N intentos.": vuelve a escribirla. Al tercer error no se guarda nada y la página caduca: recárgala (la lista se conserva).
- "La página caducó. Recárguela e intente de nuevo (la lista se conserva).": recarga la pantalla.
- "No se guardó ninguna transferencia: corrija los marcados.": corrige o quita los movimientos marcados y confirma otra vez.

**Notas:** Todas las transferencias se guardan juntas: si una falla, no se guarda ninguna. Cada lote transferido recibe un **folio de lote nuevo** y queda en el kardex como salida del proyecto anterior y entrada al nuevo, con el mismo documento y el motivo. Se aplican las mismas restricciones de ubicación que en **Redistribución HH**. Máximo 50 movimientos por confirmación.

## Ubicaciones

**Para qué sirve:** Consultar dónde está cada insumo en el almacén y ver lo que falta por ubicar.

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5, 6 y 17.

**Cómo llegar:** Menú › Inventario › Ubicaciones.

**Paso a paso:**
1. Da clic en **Buscar** para consultar por clave o ubicación.
2. Usa **Por Ubicar** o **Por Ubicar Crossdock** para ver lo que aún no tiene ubicación.
3. Usa **Mostrar Todas** para ver todas las ubicaciones.
4. Revisa los totales: **Total de Piezas** y, para Modula, **Total Modula**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Clave | Clave del insumo | No |
| Lote | Lote del insumo | No |
| Ubicación | Ubicación a consultar | No |
| CB Med | Código de barras del insumo | No |

**Mensajes y errores frecuentes:** La pantalla no muestra avisos propios. Si la tabla queda vacía, no hay existencia con esos criterios.

**Notas:** La tabla muestra **Proyecto**, **CLAVE**, **Presentacion**, **Origen**, **Lote**, **Caducidad**, **Estado del lote**, **Ubicación**, **Piezas**, **Proveedor** y **Bodega**. Con **Descargar Inventario** obtienes el inventario completo en un archivo, también con el **Estado del lote**.


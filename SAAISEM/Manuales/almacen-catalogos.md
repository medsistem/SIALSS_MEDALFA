# Almacén › Catálogos

## Catálogo

**Para qué sirve:** Consultar el catálogo de insumos para clientes.

**Quién la ve:** Perfil 17.

**Cómo llegar:** Menú › Catálogos › Catálogo.

**Paso a paso:**
1. Abre la opción. Se muestra la tabla con los insumos de tu proyecto, ordenados por clave.
2. Para encontrar un insumo, escribe en el cuadro de búsqueda de la tabla (clave o parte de la descripción).
3. Si hay muchos renglones, usa la paginación al pie de la tabla.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Búsqueda de la tabla | Clave o parte de la descripción del insumo | No |

La tabla muestra las columnas **CLAVE**, **Descripción** y **Sts** (estatus del insumo).

**Mensajes y errores frecuentes:** Esta pantalla no genera mensajes. Si la tabla aparece vacía, tu perfil no tiene insumos ligados a ningún proyecto; avisa a tu supervisor.

**Notas:** Es solo de consulta: no se puede capturar ni modificar nada. Solo ves los insumos de los proyectos asignados a tu usuario.

## Catálogo de CB

**Para qué sirve:** Consultar y dar mantenimiento a los códigos de barras de los insumos.

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5 y 6. Se abre en una ventana aparte.

**Cómo llegar:** Menú › Catálogos › Catálogo de CB.

**Paso a paso:**
1. Captura la **CLAVE**, la **Descripción** o el **CB** que buscas (con uno basta).
2. Da clic en el botón de la lupa.
3. Revisa en la tabla la **Clave**, **Descripcion**, **Lote**, **Caducidad** y el código de barras impreso de cada lote.
4. Para cerrar la ventana, da clic en el botón rojo de salida.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| CLAVE | Clave del insumo (hasta 10 caracteres); al escribir se sugieren claves | No |
| Descripción | Parte de la descripción del insumo (hasta 80 caracteres); al escribir se sugieren descripciones | No |
| CB | Inicio del código de barras (hasta 14 caracteres); al escribir se sugieren códigos | No |

**Mensajes y errores frecuentes:** Esta pantalla no muestra mensajes de aviso. Si la tabla sale vacía, no hay lotes con esa clave, descripción o código de barras.

**Notas:** Es solo de consulta: no permite dar de alta ni modificar códigos de barras. Si capturas varios criterios se usa solo uno, en este orden: clave, descripción y código de barras. Sin criterios muestra los primeros 100 lotes. Los lotes con lote "X" y las claves de ajuste no aparecen.

## Catálogo de Marcas

**Para qué sirve:** Dar de alta marcas de insumos.

**Quién la ve:** Perfiles 100, 1, 2, 3, 5 y 6. Se abre en una ventana aparte.

**Cómo llegar:** Menú › Catálogos › Catálogo de Marcas.

**Paso a paso:**
1. Captura el **Nombre** de la marca.
2. Da clic en **Guardar**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Nombre | Nombre de la marca | Sí (*) |

**Mensajes y errores frecuentes:**
- "Tiene campos vacíos, verifique.": captura el **Nombre** antes de guardar.
- "Ya esta registrado ésta Marca": la marca ya existe; no se duplica.
- "Marca capturado correctamente.": la marca quedó dada de alta.

**Notas:** El nombre se guarda en mayúsculas. Abajo aparece la lista de marcas existentes, con buscador. El formulario para guardar solo lo ven los perfiles 1, 4 y 11; los demás perfiles solo consultan la lista.

## Catálogo de Medicamento

**Para qué sirve:** Buscar insumos para la salud por clave o descripción.

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5 y 6. Se abre en una ventana aparte.

**Cómo llegar:** Menú › Catálogos › Catálogo de Medicamento.

**Paso a paso:**
1. Captura la **CLAVE** o la **Descripción**.
2. Da clic en **Buscar**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| CLAVE | Clave del insumo | No |
| Descripción | Parte de la descripción | No |

**Mensajes y errores frecuentes:** Esta pantalla no muestra mensajes. Si la tabla sale vacía, no hay insumos con esa clave o descripción.

**Notas:** Muestra solo medicamento y material de curación; los equipos están en **Catálogo de Equipos**. La **CLAVE** debe ser exacta; la **Descripción** busca por cualquier parte del texto. Si capturas ambas se usa solo la descripción. Sin datos se listan todos. La tabla muestra **CLAVE**, **CLAVE SS**, **Descripción**, **Presentación**, **Sts**, **Tipo** y **Origen**. El botón **Carga por Excel** lleva a **Carga de Productos** si tienes esa opción. El perfil 1 también ve el botón **Nuevo Insumo**; los perfiles 1 y 12 ven el **Costo** y el botón de lápiz para modificar cada insumo.

## Catálogo de Origen

**Para qué sirve:** Consultar los orígenes del insumo (tabla tb_origen, que usan lotes y claves) y dar de alta uno nuevo.

**Quién la ve:** Perfiles 100, 1 y 5, o el usuario al que se le asigne la opción en **Menús por Perfil y Usuario**.

**Cómo llegar:** Menú › Catálogos › Catálogo de Origen.

**Paso a paso:**
1. Revisa la lista de la derecha o escribe en el buscador la clave, el origen o el tipo.
2. En **Nuevo origen**, captura el **Origen** y el **Tipo de origen** (al escribir se sugieren los tipos que ya existen).
3. Da clic en **Dar de alta**. El nuevo renglón queda resaltado en la lista.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Origen | Hasta 50 caracteres: letras, números, espacios y . , - / ( ) & | Sí |
| Tipo de origen | Hasta 50 caracteres, con los mismos signos | Sí |

**Mensajes y errores frecuentes:**
- "Ya existe …" (debajo del campo, mientras escribes): ese origen ya está registrado.
- "No se dio de alta "…": ya existe el origen "…".": no se repiten orígenes iguales, sin importar acentos, mayúsculas, signos ni espacios.
- "Se dio de alta el origen … con la clave N.": quedó guardado.

**Notas:** La clave la asigna el sistema: la siguiente a la mayor. Se guarda en mayúsculas. Los orígenes no se modifican ni se borran, porque los usan lotes y claves.

## Catálogo de Equipos

**Para qué sirve:** Buscar los equipos, enseres y consumibles del catálogo general (todo lo que no es medicamento ni material de curación).

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5 y 6. Se abre en una ventana aparte.

**Cómo llegar:** Menú › Catálogos › Catálogo de Equipos.

**Paso a paso:** Igual que **Catálogo de Medicamento**: captura la **CLAVE** o la **Descripción** y da clic en **Buscar**.

**Notas:** La columna **Tipo** muestra el tipo real del catálogo (por ejemplo LAPTOP/AIO/CPU o ENSERES). El botón **Carga por Excel**, arriba a la derecha, lleva a **Carga de Equipos** si tienes esa opción en tu menú.

## Catálogo por Unidad

**Para qué sirve:** Asignar a cada unidad las claves del catálogo general que maneja (su catálogo específico).

**Quién la ve:** Perfiles 100, 1 y 5.

**Cómo llegar:** Menú › Catálogos › Catálogo por Unidad.

**Paso a paso:**
1. Elige la **Unidad**. Arriba ves cuántas claves tiene asignadas.
2. Filtra por **Clave o descripción**, **Catálogo** (medicamento y material de curación, equipos o todos) y **Mostrar** (todas, solo asignadas o solo sin asignar) y da clic en **Buscar**.
3. Marca las casillas de las claves y da clic en **Asignar seleccionadas** o **Quitar seleccionadas**. La casilla del encabezado marca toda la página.
4. Para asignar de una vez todo lo que coincide con la búsqueda, da clic en **Asignar todo lo encontrado**.
5. En las claves asignadas puedes escribir una **Cantidad máxima** (0 = sin límite); se guarda al salir del campo.
6. Para empezar con el catálogo de otra unidad, elígela en **Copiar el catálogo de** y da clic en **Copiar** (las claves que ya tenía no cambian).

**Mensajes y errores frecuentes:**
- "Elija una unidad.": falta elegir la unidad.
- "La cantidad máxima debe ser un número entero de 0 en adelante": corrige la cantidad.
- "La página caducó. Recárguela e intente de nuevo.": recarga la pantalla.

**Notas:** La lista se muestra de 100 en 100 con **Anterior** y **Siguiente**. Si se borra una unidad, se borra también su catálogo.

## Catálogo de Proveedores

**Para qué sirve:** Dar de alta proveedores.

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5 y 6. Se abre en una ventana aparte.

**Cómo llegar:** Menú › Catálogos › Catálogo de Proveedores.

**Paso a paso:**
1. Captura los datos del proveedor.
2. Da clic en **Guardar**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Nombre | Nombre o razón social | Sí (*) |
| Teléfono | Teléfono | Sí (*) |
| Dirección, Colonia, C.P. | Domicilio | No |
| RFC, FAX, Mail | Datos fiscales y de contacto | No |

**Mensajes y errores frecuentes:**
- "Tiene campos vacíos, verifique.": captura **Nombre** y **Teléfono**.
- "Ya esta registrado ese proveedor": ya existe un proveedor con ese nombre.
- "Proveedor capturado correctamente.": el proveedor quedó dado de alta.

**Notas:** Los campos marcados con * son obligatorios. El teléfono y el fax se escriben con formato (XXX) XXX-XXXX y el C.P. solo acepta números (5 dígitos). Los datos se guardan en mayúsculas. Abajo aparece la lista de proveedores con **Clave**, **Nombre**, **Dirección** y **Teléfono**. El formulario para guardar solo aparece a los perfiles 1, 11 y 13; los demás solo consultan la lista.

## Catálogo de Tipo de Medicamento

**Para qué sirve:** Consultar los tipos de producto de las claves (tabla tb_tipmed: medicamento, material de curación y tipos de equipo) y dar de alta uno nuevo.

**Quién la ve:** Perfiles 100, 1 y 5, o el usuario al que se le asigne la opción en **Menús por Perfil y Usuario**.

**Cómo llegar:** Menú › Catálogos › Catálogo de Tipo de Medicamento.

**Paso a paso:**
1. Revisa la lista de la derecha o escribe en el buscador la clave o el tipo.
2. En **Nuevo tipo**, captura el **Tipo**.
3. Da clic en **Dar de alta**. El nuevo renglón queda resaltado en la lista.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Tipo | Hasta 50 caracteres: letras, números, espacios y . , - / ( ) & | Sí |

**Mensajes y errores frecuentes:**
- "No se dio de alta "…": ya existe el tipo "…"." o "se parece al tipo "…"": no se repiten tipos iguales ni con una letra distinta.
- "Se dio de alta el tipo … con la clave N.": quedó guardado.

**Notas:** La clave la asigna el sistema: la siguiente a la mayor. Se guarda en mayúsculas. Los tipos no se modifican ni se borran, porque los usan las claves. Toda clave que no sea 2504 (medicamento) ni 2505 (material de curación) se trata como equipo al dar de alta lotes, así que un tipo nuevo cuenta como equipo.

## Catálogo de Ubicaciones

**Para qué sirve:** Consultar las ubicaciones del almacén (tabla tb_ubica), dar de alta una nueva y modificar sus datos.

**Quién la ve:** Perfiles 100, 1 y 5, o el usuario al que se le asigne la opción en **Menús por Perfil y Usuario**.

**Cómo llegar:** Menú › Catálogos › Catálogo de Ubicaciones.

**Paso a paso:**
1. Revisa la lista de la derecha. Escribe en el buscador la clave, la descripción, la sección o el código de barras, o filtra por **Estatus**. La lista se muestra de 50 en 50.
2. Para dar de alta, captura los datos en **Nueva ubicación** y da clic en **Dar de alta**. Mientras escribes la clave, un aviso dice si ya existe.
3. Para modificar, da clic en **Modificar** en el renglón de la ubicación. Sus datos pasan al formulario; cambia lo necesario y da clic en **Guardar cambios**. **Limpiar** regresa a dar de alta.
4. La ubicación guardada queda resaltada en la lista.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Clave | Hasta 20 caracteres: letras, números, guion (-), guion bajo (_) o punto, sin espacios ni acentos | Sí |
| Descripción | Hasta 40 caracteres; si la dejas vacía se usa la clave | No |
| Tipo | Tipo de ubicación (almacén de medicamento, controlado, red fría, recibo, remisión…) | Sí |
| Bodega | Bodega donde está | Sí |
| Estatus | NORMAL, SUSPENDIDO, CUARENTENA, etc. Al dar de alta viene en NORMAL | No |
| Clasificación | Recibo, Almacén o Surtido. Al dar de alta viene en Recibo | No |
| Sección, Letra o pasillo | Hasta 10 y 20 caracteres | No |
| Nivel | Número de 0 a 255 | No |
| Posición en el mapa | Número entero | No |
| Ubicación temporal | Marca la casilla si es temporal | No |

**Mensajes y errores frecuentes:**
- "Ya existe la ubicación …" (debajo de la clave, mientras escribes): elígela en la lista para modificarla.
- "No se dio de alta: ya existe la ubicación …": la clave ya está registrada, sin importar mayúsculas.
- "No se guardó: la clave … solo puede llevar letras, números…", "falta el tipo de ubicación", "falta la bodega": corrige el dato.
- "Se dio de alta la ubicación …" o "Se guardaron los cambios de la ubicación …": quedó guardado.
- "Cambió el estatus y la ubicación tiene N lotes con existencia.": el cambio se guardó; revisa si esos lotes deben moverse con **Redistribución HH**.

**Notas:** La clave no se modifica y las ubicaciones no se borran, porque las usan los lotes, el kardex y las remisiones; para dejar de usar una, cambia su estatus a **SUSPENDIDO** (se ve en gris en la lista). El código de barras (CB) lo asigna el sistema y es el que imprime **Etiquetas de Ubicación**. El botón **Carga por Excel**, arriba a la derecha, lleva a **Carga de Ubicaciones** si tienes esa opción en tu menú. Cada cambio queda en el log del servidor con el usuario y los datos antes y después.

## Catálogo de Unidades

**Para qué sirve:** Dar de alta y modificar las unidades a las que se surte.

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5 y 6. Se abre en una ventana aparte.

**Cómo llegar:** Menú › Catálogos › Catálogo de Unidades.

**Paso a paso:**
1. Captura **Clave**, **Juris - Muni**, **Nombre**, **Tipo Unidad** y **Dirección** (y el **IdReporte** si lo tienes).
2. Da clic en **Guardar**. La unidad nueva queda activa y aparece en la tabla.
3. Para modificar una existente, da clic en el lápiz de su renglón. Se abre la ventana **Modificar Unidad**.
4. Cambia el **Nombre**, la **Dirección**, el **Estatus** (**Activo** o **Suspendido**) o la **Clues** y da clic en **Guardar**. Para no hacer cambios, da clic en **Cancelar**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Clave | Clave de la unidad | Sí (*) |
| Juris - Muni | Jurisdicción y municipio | Sí (*) |
| Nombre | Nombre de la unidad | Sí (*) |
| Tipo Unidad | Tipo de unidad | Sí (*) |
| Dirección | Domicilio | Sí (*) |
| IdReporte | Número entero con el identificador para reportes | No |
| Estatus | Solo al modificar: **Activo** o **Suspendido** | Sí, al modificar |
| Clues | Solo al modificar: clave CLUES de la unidad | No |

**Mensajes y errores frecuentes:**
- "Clave de la Unidad Existente": ya hay una unidad con esa clave; usa otra.
- "Seleccione Tipo Unidad": falta elegir el tipo de unidad.
- "Ingrese Datos En el campo Nombre" o "Ingrese Datos En el campo Dirección": al modificar, esos campos no pueden ir vacíos.

**Notas:** El formulario de alta y el lápiz para modificar los ven los perfiles 1 y 7 (el encabezado de la columna de modificar solo aparece al perfil 1). Los demás perfiles solo consultan la tabla (**Clave**, **Nombre**, **Sts**, **Clues**, **Dirección**, **Tipo Unidad**, **Dispensador**). La **Clave** de una unidad no se puede cambiar. En la ventana de modificar se muestra **Tipo Unidad**, pero ese dato no se guarda. Una unidad inactiva no se puede surtir en **Facturación Automática**.

# Historial de cambios del manual

## 2026-12-08 · ef06d15

Mensaje del commit: Inventario físico y cíclico: planeación, conteo, revisión y ajuste, exactitud.

- `almacen-inventario.md`: secciones **Planeación de Inventarios**, **Captura de Conteo**, **Revisión y Ajuste de Inventario** y **Reporte de Exactitud** (perfiles 100 y 1, según el menú). Se revisaron contra las pantallas y el menú del commit; el ajuste requiere el permiso especial de autorizar ajustes.
- Los demás archivos del rango (scripts de despliegue, reglas internas, hojas de estilo, encabezados, pruebas, acta imprimible) no cambian otras secciones.

## 2026-12-07 · 3139f61

Mensaje del commit: Encabezados: autor sistemas_cedis y fecha de actualización.

- Sin cambios visibles para el usuario. El commit solo agrega encabezados de comentario en clases Java y JSP (779 archivos); no se tocó ningún módulo del manual.

## 2026-12-07 · bccba80

Mensaje del commit: Permisos por usuario en la base: acopio y conciliación sin usuarios en el código.

- `almacen-inventario.md`, sección **Redistribución HH**: la nota aclara que mover ACOPIO, conciliación y ubicaciones "AT" depende de un permiso especial del usuario.
- Los demás archivos del rango (scripts de despliegue, reglas internas, **Transferencia entre Proyectos**, pruebas) no cambian lo que ve el usuario.

## 2026-12-07 · 7606ce9

Mensaje del commit: Transferencia entre Proyectos: pantalla en Inventario y carga por Excel.

- `almacen-inventario.md`: nueva sección **Transferencia entre Proyectos** (perfiles 100 y 1).
- `almacen-carga-de-archivos.md`: nueva sección **Carga de Transferencia entre Proyectos** (perfiles 100 y 1).
- El resto de los archivos del rango (versión de la hoja de estilos en las demás pantallas, scripts de despliegue, pruebas) no cambia lo que ve el usuario.

## 2026-12-07 · 4e51c25

Mensaje del commit: Redistribución: motivo y contraseña al mover a merma, destrucción, cuarentena o resguardo (el rango 27996cf..4e51c25 incluye 41eafd6: Redistribución HH con varias claves, lista por confirmar y carga por Excel; y cambios de menú: Agenda de Citas, Estado de Lote, Catálogo de Equipos, Catálogo por Unidad, módulos Configuración y Dashboard).

- `almacen-inventario.md`, sección **Redistribución HH**: nuevo apartado **Por clave de insumo** (varias claves con autocompletar, lista **Movimientos por confirmar**, confirmación conjunta, botón **Carga por Excel**); motivo y contraseña al mover a merma, destrucción, cuarentena o resguardo; campos y mensajes nuevos.
- `almacen-carga-de-archivos.md`: nueva sección **Carga de Redistribución** (columna **Motivo**, un solo proyecto por archivo).
- `almacen-pdf.md`: se quita **Marbetes Surtido Juris (APAGADO)**, ya no está en el menú.
- `compras-catalogos.md`: nueva sección **Catálogo de Equipos** (perfiles 13 y 14).
- `README.md`: el índice agrega **Configuración** y **Dashboard** de Almacén.
- Ya documentadas antes en este manual y sin cambios en esta pasada: **Agenda de Citas de Proveedores**, **Estado de Lote**, **Catálogo de Equipos** y **Catálogo por Unidad** (Almacén), módulos **Configuración** y **Dashboard**.
- El resto de los 661 archivos del rango (seguridad, respaldos, scripts de despliegue, pruebas, imágenes, estilos) no cambia lo que ve el usuario.

## 2026-11-19 · 27996cf

Mensaje del commit: Marbete Manual: el mensaje de error muestra la causa real de la base (el rango incluye bb3d690: Manual: Marbete Manual con selects encadenados y mensajes nuevos).

- `almacen-pdf.md`, sección **Marbete Manual**: el aviso "No se pudo generar el marbete" ahora muestra en **Detalle** el motivo y su causa; se indica qué hacer con ese dato.

## 2026-11-19 · 87b9de8

Mensaje del commit: Despliegue: menu_roles_tablas.sql regenerado con las 105 opciones del menú actual.

- Sin cambios visibles para el usuario: solo se regeneró el script de despliegue de las tablas del menú.

## 2026-11-19 · 270057d

Mensaje del commit: Manuales: carga de archivos e historial actualizados, PDF por perfil regenerados (el rango incluye e91891a: Marbete Manual: selects encadenados, diseño nuevo y procedimiento con F_tarima).

- `almacen-pdf.md`, sección **Marbete Manual**: las listas de **Producto** y **Lote** ahora dependen del proyecto y la clave elegidos; nuevos avisos; nota con el contenido del nuevo diseño del marbete (equipo y detalle de componentes con tarima).
- El resto de los archivos del rango (manuales y PDF ya generados, script de base de datos) no afecta lo que ve el usuario.

## 2026-11-18 · 9ab1ac5

Mensaje del commit: Cargas: vista previa de 50 en 50 con desplazamiento.

- `almacen-carga-de-archivos.md`: nuevo apartado general **Vista previa por páginas** (50 renglones por página, botones de página, tope de 5,000 renglones en la vista previa) y ajuste del paso 3 de **Carga de Inventario**.
- `compras-carga-de-archivos.md`, sección **Carga de OC**: la vista previa ya no se limita a 200 renglones; se muestra por páginas de 50.
- El resto de los archivos cambiados (versión de la hoja de estilos en las demás pantallas) no afecta lo que ve el usuario.

## 2026-11-18 · 1ca830f

Mensaje del commit: Tablas: DataTables ya no desaparece junto a columnas flotantes.

- Sin cambios visibles para el usuario en los módulos: solo se corrigió un detalle de estilos para que las tablas de consulta no desaparezcan al terminar de cargar, y se actualizó la versión de la hoja de estilos en las pantallas. No se modificó ninguna sección.

## 2026-11-18 · 9bb755d

Mensaje del commit: Manual: nombre del perfil en el selector en lugar de Perfil N.

- `almacen-usuario.md`, sección **Manual de Usuario**: la lista para elegir perfil muestra el nombre del perfil; el encabezado muestra número y nombre.
- `compras-usuario.md` y `auditoria-usuario.md`, sección **Manual de Usuario**: el encabezado muestra número y nombre del perfil.

## 2026-11-18 · 4b6ce2d

Mensaje del commit: Cargas: no aceptar archivos vacíos ni la plantilla sin llenar.

- `almacen-carga-de-archivos.md`: nuevo apartado general **Archivos vacíos y renglones de ejemplo** (archivo de 0 bytes, sin hojas, sin renglones o solo con el ejemplo de la plantilla; no se guarda nada); ajuste del aviso en **Carga de Inventario** y nota sobre los ejemplos en **Carga de Equipos**.
- `compras-carga-de-archivos.md`, sección **Carga de OC**: mismos avisos de archivo vacío y de renglón de ejemplo.
- Los cambios de versión de scripts no afectan lo que ve el usuario.

## 2026-11-18 · 78eddce

Mensaje del commit: Cargas sin repetidos, carga de catálogos y nuevo inicio.

- `almacen-carga-de-archivos.md`: aviso general de **renglones repetidos** (se omiten con aviso y lista, no son error); cambios en **Carga de Inventario**, **Carga de Requerimiento** (ya no cierra pendientes), **Carga de Caducos**, **Carga de OC** (ya no reemplaza órdenes) y **Carga de Equipos**; secciones nuevas **Carga de Marcas**, **Carga de Proveedores**, **Carga de Unidades** y **Carga de Productos** (perfiles 100, 1 y 5).
- `compras-carga-de-archivos.md`, sección **Carga de OC**: las órdenes ya no se reemplazan; los repetidos se omiten con aviso.
- `README.md`, **Cómo entrar**: nueva página de inicio con los tres accesos.
- Los demás cambios de pantallas (versión de estilos) no afectan lo que ve el usuario.

## 2026-11-18 · b4922c5

Mensaje del commit: Login con selector Almacén · Compras · Auditoría y errores claros en las cargas.

- `README.md`: sección **Cómo entrar** (selector de módulo, aviso de perfil incorrecto, Auditoría con usuarios de Almacén) y tabla de perfiles (100 y 1 también entran a Auditoría).
- `auditoria-consulta.md`, `auditoria-ordenes-de-compra.md`, `auditoria-usuario.md`: las opciones ahora las ven los perfiles 100, 1 y 28.
- `almacen-carga-de-archivos.md`: **Carga de Caducos** (lote hasta 30 caracteres) y **Carga de Equipos** (los equipos repetidos se omiten con aviso, serie o lote hasta 30 caracteres, mensajes de error claros).
- `almacen-entrada.md`, sección **Entrada de Equipos**: **No. de serie / Lote** hasta 30 caracteres y mensajes de error de guardado más claros.

## 2026-11-17 · da6c2f8

Mensaje del commit: Carga de Equipos por Excel, ubicaciones de ingreso y etiquetas de poste en 3 columnas.

- `almacen-carga-de-archivos.md`: sección nueva **Carga de Equipos** (perfiles 100, 1, 2, 3 y 5).
- `almacen-entrada.md`, sección **Entrada de Equipos**: **Ubicación** ahora es una lista de ubicaciones de ingreso que cambia según el proyecto; mensajes nuevos de ubicación.
- `almacen-inventario.md`: se quitó **Etiquetas de Ubicación**, que pasó al módulo PDF.
- `almacen-pdf.md`: sección **Etiquetas de Ubicación**, ahora con etiquetas de poste en 3 columnas por hoja.

## 2026-11-17 · 1c9c276

Mensaje del commit: Entrada de Equipos: empaque por tarimas, cajas y piezas, acuse y marbetes.

Se actualizó `almacen-entrada.md`, sección **Entrada de Equipos**: nuevo bloque **Empaque** con total calculado, campos **Orden de compra** y **No. de tarima**, serie o lote según las piezas, mensajes nuevos de empaque, botones de formatos (acuse y marbetes) y columnas **Piezas** y **Formatos** en la tabla de últimas entradas. El cambio en `pom.xml` no afecta lo que ve el usuario.

## 2026-11-17 · 16b98f5

Mensaje del commit: Carga de Archivos, Entrada de Equipos, Perfiles/Superusuario, Manual de Usuario y ajustes de pantallas.

Se comparó el catálogo del menú del rango contra el manual. Los cambios del menú ya estaban reflejados, por lo que no se modificaron los módulos:
- Perfil 100 (SUPERUSUARIO) en las opciones de Almacén.
- Módulo Carga de Archivos (Almacén y Compras), y Cargar OC fuera de Compras › Órdenes de Compra.
- Entrada de Equipos, Perfiles de Usuario y Manual de Usuario (Almacén, Compras y Auditoría).
- Ajustes de Menús por Perfil, Alta de Proyecto, Parámetro Facturación y Cambio Contraseña.

Los demás archivos del rango (ajustes internos, despliegue, estilos y pantallas sin cambio en el menú) no se revisaron pantalla por pantalla. Pendiente de confirmar: si alguna pantalla ajustada cambió campos o mensajes visibles.

## 2026-11-17 · 4659268

Mensaje del commit: no se revisó (generación completa del manual).

Se creó el manual completo a partir del catálogo del menú: `README.md` y los 18 archivos de módulos de Almacén, Compras y Auditoría. Varias secciones quedaron con "Pendiente de confirmar" porque su pantalla no se revisó en detalle.

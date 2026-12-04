# Almacén › Entrada

Opciones para registrar la mercancía que llega al almacén y para cerrar órdenes de compra.

## Agenda de Citas de Proveedores

**Para qué sirve:** Agendar el día y la hora en que el proveedor entregará cada entrega de una orden de compra, sin que se crucen las entregas de varios proveedores.

**Quién la ve:** Perfiles 100, 1, 2, 3, 5 y 6.

**Cómo llegar:** Menú › Entrada › Agenda de Citas de Proveedores.

**Paso a paso:**
1. En **Orden de compra abierta** elige la orden. Aparecen las órdenes no cerradas con piezas pendientes o con citas, de la fecha de entrega más próxima a la más lejana.
2. Revisa el resumen: proveedor, fecha de la OC, fecha de entrega, vencimiento, entregas programadas, con cita y recibidas, y piezas pendientes.
3. En **Recomendación** el sistema indica qué entrega toca, el día que le corresponde, el vehículo sugerido y la duración. Da clic en uno de los horarios propuestos; el primero es el recomendado.
4. Si hace falta, cambia **Día**, **Hora de llegada**, **Vehículo**, **Duración estimada** o **Piezas estimadas**. En la lista de horas, los que se cruzan con otra cita dicen "se cruza con…".
5. Da clic en **Agendar cita**. Si el horario se cruza con otra entrega, el sistema muestra con cuál y pregunta si quieres agendarla así; solo se guarda cruzada si das clic en **Agendar aunque se cruce**.
6. En **Citas de esta orden** puedes **Reprogramar** (cambia día u hora y da clic en **Guardar cambios**) o **Cancelar** (pide el motivo).

**Cómo calcula la recomendación:**

| Regla | Detalle |
|---|---|
| Días | Lunes a viernes, sin feriados oficiales (1 de enero, primer lunes de febrero, tercer lunes de marzo, 1 de mayo, 16 de septiembre, tercer lunes de noviembre, 25 de diciembre) ni los días inhábiles que se agreguen. |
| Horario | De 8:00 a 17:00, en bloques de 30 minutos. La cita debe terminar a más tardar a las 17:00 (un tráiler puede llegar a más tardar a las 15:00). |
| Fecha de cada entrega | Las entregas de la OC se reparten entre la fecha de la OC y su fecha de entrega; la última cae en la fecha de entrega. Si ese día no es hábil, pasa al siguiente hábil, o al anterior si con eso rebasaría el vencimiento. Si la fecha ya pasó, se propone desde hoy. |
| Duración | Por vehículo: camioneta de hasta 1 tonelada 30 min, camioneta de 3.5 toneladas 1 hora, camión rabón o tórton 1 h 30 min, tráiler 2 horas. |
| Vehículo sugerido | Por las piezas pendientes entre las entregas que faltan: hasta 1,500 piezas camioneta de 1 tonelada, hasta 5,000 camioneta de 3.5 toneladas, hasta 15,000 rabón o tórton, más de 15,000 tráiler. |
| Hora | Si la hora de entrega de la OC está libre, esa; si no, el primer horario libre del día. Si el día está lleno, el siguiente día hábil. |

**Calendario:** a la derecha está el mes con los días inhábiles en gris y, en cada día, cuántas citas tiene y una barra con qué tanto del horario está ocupado. Al dar clic en un día se ve su **Agenda del día** de 8:00 a 17:00; las citas que se cruzan se ven lado a lado y en amarillo.

**Días inhábiles:** abre **Días inhábiles** al final de la pantalla para ver los del año y agregar otros días sin recepción (por ejemplo inventario o Jueves y Viernes Santo) con su motivo. Los feriados oficiales no se pueden quitar. No se puede marcar inhábil un día que ya tiene citas: primero reprográmalas.

**Recordatorio al iniciar sesión (Recibo):** los usuarios del área RECIBO ven, al entrar a Almacén, la ventana **Citas de entrega de hoy**. Muestra el horario, el proveedor, la orden de compra, el número de entrega, el vehículo, las piezas y la situación de cada cita (**Próxima**, **En curso** o **Pasó**). Las citas canceladas no aparecen. Si no hay citas, dice "Hoy no hay citas de entrega de proveedores agendadas". El botón **Abrir Agenda de citas** lleva a esta pantalla (solo si está en tu menú). La ventana sale una vez por inicio de sesión; para verla de nuevo, abre la agenda o vuelve a iniciar sesión.

**Mensajes y errores frecuentes:**
- "El … no es día hábil": elige un día de lunes a viernes que no sea feriado ni inhábil.
- "La cita de … minutos debe empezar en punto o a la media hora y terminar a más tardar a las 17:00": elige una hora más temprana o un vehículo más chico.
- "El horario … se cruza con otra cita": elige otro horario o confirma que se agende cruzada.
- "Ya están agendadas las … entregas de la orden": la orden ya tiene una cita por cada entrega programada; reprograma o cancela una.
- "La cita queda después de la fecha de entrega (o del vencimiento) de la orden": se guardó, pero fuera del plazo de la OC.
- "Faltan las tablas de la agenda": avisa a sistemas para que ejecute despliegue/citas_entrega.sql.

**Notas:** El número de entregas es el que se capturó al crear la OC (1 a 10). Los vehículos, sus minutos y sus piezas se ajustan en la tabla tb_cita_vehiculo. Cancelar una cita no borra el registro: queda con el motivo, el usuario y la fecha. El recordatorio sale a las áreas de `CITAS_RECORDATORIO_AREAS` del `.env` (por omisión 10 = RECIBO); el área de cada usuario se elige en Usuario › Nuevo Usuario o en Usuario › Cambio Contraseña › Editar Usuario (**Guardar área**).

## Cerrar OC Manual

**Para qué sirve:** Cerrar una orden de compra que ya no recibirá más mercancía.

**Quién la ve:** Perfiles 100, 1, 2, 3, 5 y 6.

**Cómo llegar:** Menú › Entrada › Cerrar OC Manual.

**Paso a paso:**
1. Abre la opción.
2. Localiza la orden en **Ordenes de compra** (elige el número y da clic en la lupa) o en **Proveedor** (elige el proveedor y da clic en la lupa). Las órdenes aparecen en la tabla con **No. Ori**, **Fecha** y **Proveedor**.
3. Da clic en el botón rojo de la columna **Cerrar** del renglón.
4. En el aviso "Cerrar orden de compra", da clic en **Aceptar**. Al terminar aparece "Proceso exitoso".

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Ordenes de compra | Número de la orden por cerrar | Una de las dos búsquedas |
| Proveedor | Proveedor, para ver sus órdenes abiertas | Una de las dos búsquedas |

Abajo, la tabla **Ordenes cerradas** muestra las órdenes ya cerradas con **No. Ori**, **Fecha** y **Usuario** que las cerró.

**Mensajes y errores frecuentes:**
- "¿Estas seguro de cerrar esta orden de compra? Esta acción no se puede revertir": confirma solo si ya no recibirás más mercancía de esa orden.
- "Proceso exitoso – Se cerró la orden correctamente": la orden quedó cerrada.
- "Error al cerrar la orden": la orden no se cerró; avisa al departamento de sistemas.
- "Error Contactar al departamento de sistemas": falló la consulta; avisa a sistemas.

**Notas:** Cerrar una orden no se puede revertir desde esta pantalla. La pantalla solo lista las órdenes del proyecto 1 que aún no están cerradas. Para cerrar o reactivar órdenes también puedes usar **Órdenes de Compras** (módulo Consulta).

## Entrada Automática ORI

**Para qué sirve:** Registrar la recepción de una orden de compra (ORI) clave por clave y lote por lote, y después ingresarla al inventario.

**Quién la ve:** Perfiles 100, 1, 2, 3 y 5.

**Cómo llegar:** Menú › Entrada › Entrada Automática ORI.

**Paso a paso:**
1. Da clic en **Buscar** para localizar la orden de compra.
2. Elige la clave que vas a recibir (botón **CLAVE**). Mientras no elijas una clave, las pestañas **Datos del Insumo** y **Cantidades** quedan bloqueadas con el aviso "Seleccione una clave…"; Volumetría, Registro sanitario y Cartas del proveedor sí se pueden abrir.
3. Captura el lote, la caducidad, la marca, el código de barras, el folio de remisión, la orden de suministro y el costo.
4. Captura el empaque: tarimas, cajas por tarima, piezas por caja, cajas incompletas y resto. El sistema calcula cajas y piezas.
5. Elige el **Estado del lote** (entra como **VIGENTE**) y, si quieres, marca **Agregar volumetría (opcional)** y captura el peso y las medidas de pieza, caja, caja concentrada o tarima.
   En la pestaña **Registro sanitario (opcional)** marca **Agregar registro sanitario** y captura los datos que tengas (ver la tabla de campos).
6. Da clic en **Guardar Lote**.
7. Repite para cada lote. Revisa la lista de lo capturado (Remisión, Clave, Lote, Caducidad, Cantidad, Costo U., IVA, Importe).
8. En **Remisión o factura (PDF)**, abajo de la tabla, carga el PDF escaneado de cada remisión capturada: elige la **Remisión**, el **Documento** (Remisión o Factura), el **Folio** si es factura (opcional) y el **PDF escaneado** (máx. 10 MB), y da clic en **Cargar PDF**. La lista muestra cada remisión con "falta el PDF" o con su documento cargado y **Ver PDF**.
9. Da clic en **Ingresar OC** para pasar la compra a verificación, o en **Cancelar compra** para borrarla. **Ingresar OC** se habilita solo cuando todas las remisiones tienen su PDF; si falta alguno, el sistema dice de cuáles remisiones.
9. Si no vas a aceptar la entrega, da clic en **Rechazar OC**, captura las observaciones, la nueva fecha y hora de recepción y el correo del proveedor.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Folio de remisión | Folio de la remisión del proveedor | Sí |
| Código de barras | Código de barras del producto | Sí |
| Lote | Lote del producto | Sí |
| Caducidad | Fecha de caducidad | Sí |
| Marca / Nombre comercial | Marca del producto | Sí |
| Costo | Costo unitario | Sí |
| Orden de suministro | Número de la orden de suministro | Sí |
| Carta canje | Dato de carta canje, cuando aplica | Según el caso |
| Proyecto y unidad | Proyecto y unidad de destino | Sí |
| Tarimas, Cajas x Tarima, Piezas x Caja, Resto, Factor de Empaque | Datos de empaque, con confirmación | Sí |
| Estado del lote | VIGENTE por defecto; se puede elegir otro estado de medicamento | No |
| Volumetría | Peso (kg, g o t) y alto, ancho y largo (cm, mm o m) de pieza, caja, caja concentrada y tarima | No |
| Registro sanitario | Número de registro sanitario, denominación distintiva y genérica, complemento, principio activo, fabricante del medicamento, tipo de medicamento y titular del registro; cada dato es opcional | No |

**Mensajes y errores frecuentes:**
- "Falta Caducidad", "Caducidad Incorrecta", "Verifique la caducidad": revisa la fecha de caducidad.
- "Falta Orden de Suministro" o "No coinciden los datos de la orden de suministro": captura o corrige la orden de suministro.
- "Falta seleccionar unidad", "Seleccione Proyecto": elige el dato faltante.
- "Falta Folio de Remisión", "Falta Código de Barras", "Falta Lote", "Falta Marca", "Falta Costo": captura el dato.
- "Ingresar Carta Canje": captura la carta canje.
- "Excede la cantidad a recibir, favor de verificar": la cantidad es mayor a la pendiente de la orden.
- "Seleccionar nombre comercial": elige el nombre comercial.
- "Favor de llenar todos los datos": hay campos vacíos.
- "Ingrese las observaciones del rechazo", "Ingrese nueva fecha de recepción", "Ingrese nueva hora de recepción", "Ingrese correo de proveedor": completa los datos al rechazar.

**Notas:** Arriba, **Entregas** muestra cuántas remisiones de la orden ya se recibieron contra las entregas programadas en Crear OC. Si con la remisión actual se rebasan, o si ya pasó la fecha de entrega, aparece un aviso amarillo (y una ventana de aviso la primera vez); solo avisa, no impide recibir. Después de **Ingresar OC**, valida la remisión en **Verificar OC (ORI)**. La volumetría es opcional: solo se registra si marcas **Agregar volumetría** y llenas al menos un dato; los campos vacíos no se guardan. Un peso o medida negativo o que no sea número muestra "Volumetría: …" y no se guarda el lote. La volumetría capturada se ve y se corrige en **Verificar OC (ORI)**. El registro sanitario también es opcional: solo se guarda si marcas **Agregar registro sanitario** y llenas al menos un dato. Si el número de registro ya existe, el sistema lo reutiliza: conserva los datos que ya tenía y solo completa los que estaban vacíos. Un dato más largo de lo permitido muestra "Registro sanitario: …" y no se guarda el lote. Las comillas, el punto y coma y los guiones dobles se quitan al escribir.

## Entrada Manual

**Para qué sirve:** Capturar una entrada de insumo sin orden automática, con sus datos de remisión, lote y caducidad.

**Quién la ve:** Perfiles 100, 1, 2, 3 y 5.

**Cómo llegar:** Menú › Entrada › Entrada Manual.

**Paso a paso:**
1. Captura el **Folio Remisión**, la **Orden de Compra** y el **Proveedor**. Abajo aparece si la orden es nueva o si la remisión es nueva. La búsqueda del producto y las pestañas de captura aparecen solo cuando la remisión queda validada.
2. Si la remisión ya se había ingresado (en esa orden o en otra) o el proveedor no es el de la orden, aparece un aviso amarillo: elige en **Autoriza** a un administrador con PIN, que escribe su **PIN del autorizador**, y da clic en **Autorizar**. Sin esa autorización no se puede capturar.
3. Captura **Recibido por**.
4. Busca el producto por **C.B**, **CLAVE** o **Descripción**. Las pestañas **Datos del Insumo** y **Cantidades** se desbloquean cuando ya hay una clave elegida.
5. En la pestaña **Datos del Insumo** captura **Código de Barras** (y su confirmación), **Lote** y **Caducidad** (día, mes, año; y su confirmación).
6. En la pestaña **Cantidades** captura el empaque (Tarimas, Cajas x Tarima, Piezas x Caja, Resto, Factor de Empaque) y confírmalo.
7. Revisa el **Estado del lote** (pestaña Datos del Insumo): entra como **VIGENTE**; cámbialo solo si el lote llega en otro estado (por ejemplo **CUARENTENA** o **PRÓXIMO A CADUCAR**).
8. Si quieres, en la pestaña **Volumetría (opcional)** marca **Agregar volumetría** y captura el peso y las medidas de pieza, caja, caja concentrada o tarima.
   En la pestaña **Registro sanitario (opcional)** marca **Agregar registro sanitario** y captura los datos que tengas.
9. Escribe **Observaciones** si hace falta y guarda la captura.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| No. Folio MEDALFA, Fecha, Hora | Los pone el sistema | No |
| Folio Remisión | Folio de la remisión | Sí |
| Orden de Compra | Número de la orden | Sí |
| Proveedor | Proveedor que entrega | Sí |
| Recibido por | Quién recibe | Sí |
| Clave / Descripción / Marca | Producto recibido | Sí |
| Código de Barras y Confirmar Código de Barras | Mismo código dos veces | Sí |
| Lote | Lote del producto | Sí |
| Caducidad y Confirmar Caducidad | Día, mes y año, dos veces | Sí |
| Tarimas, Cajas x Tarima, Piezas x Caja, Resto, Factor de Empaque | Empaque, con confirmación | Sí |
| Estado del lote | VIGENTE por defecto; se puede elegir otro estado de medicamento | No |
| Volumetría | Peso y medidas del empaque; cada dato es opcional | No |
| Registro sanitario | Número de registro sanitario, denominación distintiva y genérica, complemento, principio activo, fabricante del medicamento, tipo de medicamento y titular del registro; cada dato es opcional. Si el número ya existe, solo se completan los datos que tenía vacíos | No |
| Observaciones | Comentarios | No |

**Mensajes y errores frecuentes:**
- "Tiene campos vacíos, verifique.": completa los campos faltantes.
- "DIA Fuera de Rango", "MES Fuera de Rango", "Año Fuera de Rango": corrige la fecha.
- "La fecha de caducidad no puede ser menor a 9 meses próximos": el producto debe caducar dentro de más de 9 meses.
- "Fecha Caduca": la fecha ya venció.
- "Falta Orden de Suministro" / "No coinciden los datos de la orden de suministro": revisa la orden de suministro.
- "Falta seleccionar unidad": elige la unidad.

**Notas:** Los datos de confirmación (código de barras, caducidad, empaque) deben coincidir con los primeros. Si al guardar falta un dato de otra pestaña, el sistema abre esa pestaña. Autorizan los perfiles 100, 1 y 5 que tienen PIN (Menú › Usuario › Mi PIN de Acceso); tres PIN incorrectos bloquean la autorización 10 minutos. Cada autorización queda registrada con quién autorizó, quién capturaba y el motivo.

## Cartas del proveedor (vicios ocultos y carta canje)

**Para qué sirve:** Registrar, si el proveedor las entrega, la **carta de vicios ocultos** (garantía contra defectos de fabricación que no se ven al recibir) y la **carta canje** (compromiso de reponer sin costo las piezas próximas a caducar), con su PDF escaneado. Es opcional.

**Dónde está:** En **Entrada Manual** y en **Entrada Automática ORI**, pestaña **Cartas del proveedor (opcional)**, junto a Datos del Insumo, Cantidades, Volumetría y Registro sanitario.

**Paso a paso:**
1. Captura primero la orden de compra, la remisión y el proveedor de la entrada (las cartas se ligan a ellos).
2. Abre la pestaña **Cartas del proveedor**.
3. **Carta de vicios ocultos:** captura el folio, la fecha de emisión, **Vigente hasta**, quién firma y observaciones; elige el **PDF escaneado** y da clic en **Guardar carta de vicios ocultos**.
4. **Carta canje:** la clave, el lote y la caducidad se toman del insumo que estás capturando (puedes cambiarlos); captura folio, fecha de emisión, **Plazo de canje (días hábiles)**, si el canje no genera costo, quién firma; elige el PDF y da clic en **Guardar carta canje**.
5. Abajo aparecen las **Cartas registradas de esta remisión**, con **Ver PDF** y **Eliminar**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Folio, fecha de emisión, firma, observaciones | Datos de la carta | No |
| Vigente hasta (vicios ocultos) | Hasta cuándo responde el proveedor; posterior a la emisión | No |
| Clave (carta canje) | Clave del insumo | Sí |
| Lote, caducidad, plazo de canje (carta canje) | Lote y caducidad del insumo; plazo de 1 a 365 días hábiles | No |
| PDF escaneado | Archivo PDF de hasta 10 MB | No |

**Mensajes y errores frecuentes:**
- "Primero capture la orden de compra, la remisión y el proveedor de la entrada.": faltan esos datos arriba.
- "La carta canje necesita la clave del insumo.": captura la clave.
- "El archivo debe ser un PDF escaneado.": el archivo no es PDF.
- "La vigencia debe ser posterior a la fecha de emisión." / "El plazo de canje debe ser de 1 a 365 días hábiles.": corrige el dato.

**Notas:** Los PDF se guardan en el servidor en la carpeta de cartas (`CARTAS_DIR`, por omisión `C:/Proyecto sialss`), en `cartas_vicios_ocultos` o `cartas_canje`, con el nombre `OC_remisión[_clave_lote]_fecha.pdf`. Eliminar una carta la quita de la lista; el PDF se conserva.

## Entrada de Equipos

**Para qué sirve:** Registrar la entrada de equipos al almacén, de una pieza con su serie o de varias piezas como lote. La cantidad sale del empaque (tarimas, cajas y piezas), igual que en la Entrada Manual.

**Quién la ve:** Perfiles 100, 1, 2, 3 y 5.

**Cómo llegar:** Menú › Entrada › Entrada de Equipos.

**Paso a paso:**
1. Busca el equipo con **Buscar por clave o descripción**.
2. Captura **Marca**, **Modelo**, **Categoría**, **Condición** y **No. de serie** (con varias piezas el campo cambia a **Lote**).
3. Captura el **Código de barras** o da clic en **Generar CB**.
4. Captura costo, **No. de tarima**, fecha de compra, garantía, accesorios y notas.
5. En **Empaque**, captura las tarimas completas, las incompletas y el resto. Si lo dejas vacío, entra una pieza. Revisa el **Total de la entrada** (Tarimas, Cajas y Piezas).
6. Elige **Proyecto**, **Origen**, **Proveedor**, **Ubicación** (lista de ubicaciones de ingreso; cambia según el proyecto) y escribe la **Orden de compra** y la **Remisión o factura**.
7. Da clic en **Guardar entrada**. Para empezar de nuevo, da clic en **Limpiar equipo**.
8. Al guardar aparecen los botones de formatos de la entrada: **Acuse de entrada**, **Marbetes tarimas completas**, **Marbetes todas las tarimas** y **Marbetes de cajas**. Se abren en una ventana aparte.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Buscar por clave o descripción | Escribe parte de la clave o la descripción y elige el equipo de la lista de resultados | Sí |
| Marca | Elige la marca; si no está, elige "Otra (escribir)" y captura el nombre de la marca nueva | Sí |
| Modelo | Elige el modelo; si no está, elige "Otra (escribir)" y captura el modelo nuevo (hasta 80 caracteres) | No |
| Categoría | Texto libre, con sugerencias de las ya usadas (hasta 80 caracteres) | No |
| Condición | Nuevo, Usado, Reacondicionado o Dañado | No |
| Estado del lote | DISPONIBLE por defecto; también OPERATIVO, MANTENIMIENTO, DAÑADO, OBSOLETO, EN TRÁMITE, CANCELADO o REVOCADO | No |
| No. de serie / Lote | Con una pieza se llama **No. de serie**; con varias, **Lote** (hasta 30 caracteres). Si lo dejas vacío, se usa el código de barras | No |
| Código de barras | Código del equipo, o da clic en **Generar CB** para que el sistema lo genere. Si lo dejas vacío, se genera uno al guardar | No |
| Costo | Costo del equipo, número sin signo negativo | No |
| No. de tarima | Tarima donde se coloca (hasta 100 caracteres) | No |
| Fecha de compra | Fecha de compra; no puede ser futura | No |
| Garantía hasta | Fecha en que termina la garantía; no puede ser anterior a la fecha de compra | No |
| Accesorios | Accesorios que incluye (hasta 500 caracteres) | No |
| Notas | Comentarios (hasta 1,000 caracteres) | No |
| Proyecto | Proyecto de la entrada | Sí |
| Origen | Origen del equipo | Sí |
| Proveedor | Proveedor que entrega | Sí |
| Ubicación | Elige una ubicación de ingreso de la lista. Salen las generales y las del **Proyecto** elegido; al cambiar el proyecto la lista se actualiza | Sí |
| Tarimas (completas) | Número de tarimas completas | No |
| Cajas por tarima | Cajas que trae cada tarima completa | Solo si hay tarimas completas |
| Piezas por caja | Piezas que trae cada caja | Solo si hay cajas |
| Tarimas (incompletas) | Número de tarimas incompletas | No |
| Cajas (total de las incompletas) | Cajas de todas las tarimas incompletas | No |
| Resto (piezas sueltas) | Piezas sueltas | No |
| Orden de compra | Número de la orden (hasta 40 caracteres). Si lo dejas vacío se usa "EQUIPOS" | No |
| Remisión o factura | Folio del documento del proveedor (hasta 40 caracteres). Si lo dejas vacío se usa "S/R" | No |

Los campos de empaque aceptan números enteros de 0 a 9,999,999. El **Total de la entrada** se calcula solo: Cajas = tarimas completas × cajas por tarima + cajas de las incompletas; Piezas = cajas × piezas por caja + resto.

**Mensajes y errores frecuentes:**
- "Indique cuántas cajas trae cada tarima completa.": captura **Cajas por tarima**.
- "Indique cuántas piezas trae cada caja.": captura **Piezas por caja**.
- "Indique las cajas o el resto de las tarimas incompletas.": captura **Cajas** o **Resto** de las incompletas.
- "La entrada debe tener al menos una pieza.": revisa el empaque.
- "La entrada pasa de 10,000,000 de piezas: revise tarimas, cajas y piezas.": corrige el empaque.
- "En … escriba un número entero de 0 a 9,999,999.": corrige el campo de empaque que menciona.
- "Falta: el equipo, la marca, proyecto, origen, proveedor, ubicación.": completa los campos que menciona.
- "Busque y elija el equipo (clave o descripción).": elige el equipo de la lista de resultados; no basta con escribir.
- "Elija la marca o escriba una nueva.": elige una marca o captura la nueva.
- "Elija proyecto, origen y proveedor.": completa los tres.
- "Elija la ubicación de ingreso.": elige una ubicación de la lista.
- "La ubicación … no es una ubicación de ingreso activa" o "… es del proyecto …, no del proyecto elegido": elige una ubicación general o del mismo proyecto.
- "El costo no es un número." / "El costo no puede ser negativo.": corrige el costo.
- "La fecha de compra no puede ser futura." / "La garantía no puede terminar antes de la fecha de compra.": corrige las fechas.
- "La serie … ya tiene existencia con la clave …": ese equipo ya está en el almacén; no se puede repetir la serie.
- "El código de barras … ya está en la clave …": el código ya lo usa otro lote; captura otro o da clic en **Generar CB**.
- "Código generado: …": se llenó el campo con el código nuevo.
- "Entrada guardada: … pieza, serie … / … piezas, lote …, CB …, folio de lote …, documento … (OC …, remisión …)": la entrada quedó registrada y aparecen los botones de formatos.
- "Su sesión terminó o no es de Almacén. Vuelva a iniciar sesión.": entra de nuevo al sistema.
- Si el guardado falla, el mensaje explica qué dato falló (por ejemplo, "Un dato es más largo de lo que admite el sistema: el lote o número de serie (hasta 30 caracteres)"), indica que no se guardó ningún cambio y da una referencia para avisar a sistemas si el problema sigue.

**Notas:** Con una sola pieza no se permite repetir la serie de un equipo que ya tiene existencia; con varias piezas se captura un lote y esa validación de serie no aplica. El código de barras no se puede repetir. Los formatos son los mismos de **Reimpresión de compras**. Abajo de la pantalla aparece la tabla **Últimas entradas de equipos** (Fecha, Clave, Equipo, Serie, CB, Marca, Modelo, Categoría, Condición, Estado, Costo, Piezas, Ubicación, Folio y Formatos). En **Formatos** de cada renglón están los vínculos **Acuse**, **Tarimas C**, **Tarimas A** y **Cajas**; si el renglón es una entrada anterior sin compra, dice "Sin compra".

## Verificar OC (ORI)

**Para qué sirve:** Validar la recepción de una orden de compra antes de que quede en el inventario.

**Quién la ve:** Perfiles 100, 1, 2, 3 y 5.

**Cómo llegar:** Menú › Entrada › Verificar OC (ORI).

**Paso a paso:**
1. En **Elegir Remisión** selecciona la remisión (se muestra proveedor, orden de compra, remisión y origen). Aparecen el folio, la remisión, el proveedor y la fecha y hora de entrega.
2. Revisa la tabla **Validación Recibo** (Remisión, Clave, Descripción, Origen, Lote, Cantidad, Costo U, IVA, Importe, Caducidad, Estado del lote, Marca, Nombre Comercial). Si necesitas el detalle en archivo, da clic en **Exportar**.
3. Si hay un error, da clic en **Editar** en el renglón, corrige los datos en la ventana (incluido el **Estado del lote**) y da clic en **Guardar** (o en **Cancelar** para salir sin cambios).
4. En **Elegir Ubicacion** selecciona la ubicación donde se guardará la mercancía.
5. Da clic en el botón de palomita (**Validar**) del renglón para validar solo ese renglón, o en **Confirmar Remisión** para validar toda la remisión. Confirma en el aviso que aparece.
6. Si la remisión no procede, da clic en **Cancelar Remisión** y confirma.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Elegir Remisión | Remisión por verificar | Sí |
| Elegir Ubicacion | Ubicación de destino de la mercancía | Sí, para validar |
| Lote | Lote corregido | Sí |
| Caducidad | Fecha de caducidad | Sí |
| Estado del lote | El que se capturó en la entrada (VIGENTE por defecto); el lote se crea con este estado | No |
| Código de Barras | Código de barras del producto | Sí |
| Orden de Suministro | Orden de suministro; solo se habilita en los orígenes que la piden | Según el origen |
| Carta Canje | Solo se habilita en insumos controlados con caducidad menor a un año | Solo en ese caso |
| Marca y Nombre Comercial | Marca del producto y su nombre comercial | Marca sí; nombre comercial según el producto |
| Unidad | Unidad destino; solo se habilita en el origen que la pide | Según el origen |
| Cantidad y Costo U | Piezas y costo unitario | Cantidad sí (mayor a 0) |
| Tarimas, Cajas x Tarima, Piezas x Caja, Cajas x Tarima Incompleta, Resto, Factor de Empaque | Empaque | Sí |

La ventana también muestra las pestañas de peso y dimensiones solo cuando el renglón ya trae esos datos.

La pestaña **Registro sanitario** aparece solo si el registro se capturó en la Entrada Manual o en la Entrada Automática. Ahí puedes consultar el número de registro, la denominación distintiva y la genérica, el complemento, el principio activo, el fabricante, el tipo de medicamento y el titular; los datos que no se capturaron se ven como "—". No se pueden editar.

Si cancelas la remisión o eliminas un renglón, la entrada deja de estar ligada a su registro sanitario. El registro sigue disponible para otras entradas con el mismo número.

**Mensajes y errores frecuentes:**
- "Seleccionar Una Ubicacion Valida": elige una ubicación antes de validar.
- "Excede la cantidad a recibir, Verificar cantidad": las piezas capturadas rebasan lo pendiente de la orden.
- "Ingresar Carta Canje": el insumo controlado caduca en menos de un año y falta la carta canje.
- "Ingresar un lote válido por favor.", "ingresar una caducidad válida por favor.", "ingresar una cantidad válida por favor.", "ingresar una cb válido por favor.", "ingresar una marca válida por favor.": completa el dato indicado.
- "ingresar Cantidad en Tarima válida por favor." y avisos parecidos para Cajas, Piezas x Cajas, Cajas x Tarimas Incompletas, Resto y Factor de Empaque: captura el dato de empaque que falta.
- "Modificación realizada con éxito": el renglón se guardó.
- "¿Seguro de Validar la Compra?": avisa que no se puede deshacer; confirma con **Continuar!** solo si la ubicación es la correcta. Al terminar aparece "Compra validada correctamente!".
- "Seguro que desea eliminar la compra?": confirma solo si quieres cancelar la remisión.
- "Error en sistema", "Error en la modificación contactar al departamento de sistemas." o "Error en la Validación contactar al departamento de sistemas.": avisa al departamento de sistemas.

**Notas:** Un renglón sin validar no entra al inventario. La validación no se puede deshacer. Los perfiles de Compras (13 y 14) solo ven sus propias remisiones y las ubicaciones de su unidad.

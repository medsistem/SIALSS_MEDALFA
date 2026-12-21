# Almacén › Usuario

## Cambio Contraseña

**Para qué sirve:** Consultar la lista de usuarios y cambiar la contraseña o el estatus de un usuario.

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5, 6 y 17.

**Cómo llegar:** Menú › Usuario › Cambio Contraseña.

**Paso a paso:**
1. Abre la opción; se muestra la lista de usuarios con **Id**, **Acceso** (Almacén o Compras), **Nombre**, **Área**, **Sts** (estatus) y **Acciones**. Los usuarios de Almacén y de Compras están en la misma lista. Si tu perfil no es 100, 1 o 5, solo ves tu propio usuario.
2. Da clic en el lápiz (**Modificar Password**) del usuario que quieres cambiar. Se abre la pantalla **Editar Usuario**.
3. Para cambiar la contraseña, captura **Ingrese Contraseña** y repítela en **Repita Contraseña**. Si hace falta, corrige el **Correo**.
4. Da clic en **Actualizar**.
5. Para cambiar el estatus del usuario (solo perfiles 100, 1 y 5), elige en **Estatus** entre **Activo**, **Suspendido**, **Baja**, **Vacaciones** o **Revisión** y da clic en **Modificar Sts**.
6. Para cambiar el área de un usuario de Almacén (solo perfiles 100, 1 y 5), elígela en **Área** y da clic en **Guardar área**. Los usuarios del área **RECIBO** ven al iniciar sesión las citas de entrega del día. Los usuarios de Compras no tienen área.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Estatus | **Activo**, **Suspendido**, **Baja**, **Vacaciones** o **Revisión** (solo perfiles 100, 1 y 5). Solo un usuario **Activo** puede iniciar sesión | No |
| Área | Área del usuario de Almacén (catálogo de áreas; solo perfiles 100, 1 y 5) | No |
| Nombre, Apellido Paterno, Apellido Materno | Solo se muestran; no se pueden cambiar | No |
| Ingrese Correo | Correo electrónico del usuario | Sí |
| Ingrese Contraseña | Contraseña nueva: de 8 a 16 caracteres, con una mayúscula y un número | Sí |
| Repita Contraseña | La misma contraseña | Sí |

**Mensajes y errores frecuentes:**
- "TE HA FALTADO INTRODUCIR LOS SIGUIENTES DATOS PARA ACTUALIZAR INFORMACIÓN…": lista los campos vacíos; complétalos y vuelve a intentar.
- El botón **Actualizar** permanece desactivado hasta que el cuadro "Requerimiento del password" marca en verde **Una Letra Mayuscula**, **Un Número**, **8 min - 16 max Caracteres** y **Contraseña Igual**.
- "Usuario Modificado Password", "Usuario Modificado Estatus" o "Usuario Modificado Área": el cambio se guardó (aparece en la lista).
- "Seleccione un área válida.": elige un área de la lista.
- "El área solo aplica a usuarios de Almacén.": el usuario es de Compras.
- "Solo puede modificar su propio usuario.": con tu perfil solo puedes cambiar tu propia contraseña y no el estatus.

**Notas:** Si cambias la contraseña de otro usuario, el sistema le pedirá cambiarla la primera vez que entre; entrégasela en persona. Si cambias la tuya, cuenta como cambio de hoy. Al regresar a un usuario a **Activo** se limpian sus intentos fallidos de entrada. La contraseña del alta de usuario lleva hasta 8 caracteres (ver **Nuevo Usuario**); aquí al cambiarla se aceptan de 8 a 16.

## Nuevo Usuario

**Para qué sirve:** Dar de alta usuarios del sistema.

**Quién la ve:** Perfiles 100, 1 y 5.

**Cómo llegar:** Menú › Usuario › Nuevo Usuario. La pantalla tiene pestañas: **Nuevo usuario**, **Perfiles de usuario** (solo perfil 100) y **Menús por perfil y usuario** (solo quien tenga esa opción); esas dos también están en Menú › Configuración.

**Paso a paso:**
1. Captura **Nombre**, **Apellido paterno**, **Apellido materno** y **Correo electrónico**. Los campos con * son obligatorios.
2. Captura el **Usuario** con el que va a entrar.
3. Captura la **Contraseña** y repítela en **Repita la contraseña**. Debajo del campo aparecen los requisitos que faltan.
4. Elige el **Tipo de usuario** (perfil).
5. Elige el **Área** (por omisión aparece la tuya). Los usuarios del área **RECIBO** ven al iniciar sesión las citas de entrega del día. En los usuarios de Compras no se guarda.
6. En **Proyectos**, elige uno o más en la lista **Agregar proyecto…**; se van sumando en el campo de la izquierda (un proyecto ya agregado no se repite).
7. Da clic en **Crear usuario**. Para borrar lo capturado, da clic en **Limpiar**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Nombre | Nombre(s) | Sí |
| Apellido paterno | Apellido paterno | Sí |
| Apellido materno | Apellido materno | Sí |
| Correo electrónico | Correo electrónico | Sí |
| Usuario | Nombre de usuario | Sí |
| Contraseña / Repita la contraseña | Máximo 8 caracteres, con una mayúscula y un número; deben ser iguales | Sí |
| Tipo de usuario | Perfil del usuario | Sí |
| Área | Área del usuario de Almacén; si no se elige, la de quien da de alta; si tampoco tiene, queda sin área | No |
| Proyectos | Proyectos a los que tendrá acceso | Sí |

**Mensajes y errores frecuentes:**
- "TE HA FALTADO INTRODUCIR LOS SIGUIENTES DATOS…": lista los campos vacíos; complétalos.
- "Usuario creado correctamente": el usuario ya quedó dado de alta.
- "Ese usuario ya existe…", "El correo no es válido", "No tiene permiso para crear usuarios con ese perfil": corrige el dato y vuelve a escribir la contraseña; lo demás se conserva.
- "No se pudo crear el usuario…": no se guardó nada. Revisa los datos (por ejemplo, demasiados proyectos) e intenta de nuevo.
- Si no tienes permiso, la pantalla marca "sin permiso".

**Notas:**
- Los perfiles **ADMINISTRADOR** y **SUPERUSUARIO** solo los asigna el superusuario.
- No aparecen perfiles suspendidos.
- Los perfiles 13, 14 y 15 crean el usuario en el acceso de **Compras**; los demás, en **Almacén**. Un mismo nombre de usuario puede existir una vez en cada acceso.
- El usuario nuevo queda con estatus **Activo**.
- El usuario solo admite letras, números, punto, guion y guion bajo (máximo 60).
- El cuadro "Requerimiento del password" te muestra qué falta (mayúscula, número, 8 caracteres, contraseña igual).

## Parámetro Facturación

**Para qué sirve:** Cambiar el parámetro de facturación, el proyecto y el tipo de remisión con los que trabaja tu usuario.

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5, 6 y 17.

**Cómo llegar:** Menú › Usuario › Parámetro Facturación.

**Paso a paso:**
1. Revisa el **Parámetro actual**, el **Proyecto actual** y el **Tipo de remisión** (abajo del campo se lee su regla).
2. Elige el **Nuevo parámetro**, el **Nuevo proyecto** y el **Tipo de remisión**. Parámetro y proyecto son obligatorios aunque no cambien: vuelve a elegir el actual si solo cambias el tipo de remisión.
3. Da clic en **ACTUALIZAR**. El sistema muestra lo que va a cambiar (antes → después) y pide confirmar; con **Cancelar** no se guarda nada.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Parámetro actual | Solo lectura | No |
| Nuevo parámetro | Parámetro de facturación (lista de ubicaciones con las que se surte) | Sí; **-- Seleccione --** no es válido |
| Proyecto actual | Solo lectura | No |
| Nuevo proyecto | Proyecto de trabajo | Sí; **-- Seleccione --** no es válido |
| Tipo de remisión | Normal, Caducados, Próximos a caducar o Para destrucción | Sí (trae **Normal** de inicio) |


**Tipo de remisión** (qué lotes se remisionan en la Facturación Automática y en la Manual; la caducidad se cuenta desde hoy):

| Tipo | Lotes que se toman |
|---|---|
| Normal (por defecto) | Caducidad mayor a 3 meses |
| Caducados | Caducidad hasta 7 días (incluye los ya caducados) |
| Próximos a caducar | Caducidad entre 1 día y 3 meses |
| Para destrucción | Sin rango de fecha; solo los lotes que están en una ubicación de destrucción |

En Normal, Caducados y Próximos nunca se toman lotes de una ubicación de destrucción. Una ubicación es de destrucción si su estatus es **DESTRUCCION** (lo marca sistemas).

**Mensajes y errores frecuentes:**
- "Datos actualizados. Tipo de remisión: …": el cambio se guardó.
- "Seleccione Proyecto" / "Seleccione el parámetro": la primera vez hay que elegir parámetro y proyecto.
- "No se pudo guardar el parámetro…": falta aplicar `despliegue/tipo_remision.sql`; avisa a sistemas.

**Notas:** Abajo de la pantalla se listan las ubicaciones que incluye el parámetro actual (con su descripción y código de barras). El cambio es solo para tu usuario.

## Mi PIN de Acceso

**Para qué sirve:** Crear, cambiar o quitar tu PIN numérico para entrar al sistema o desbloquear la pantalla sin escribir la contraseña.

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5, 6 y 17.

**Cómo llegar:** Menú › Usuario › Mi PIN de Acceso.

**Paso a paso (crear o cambiar):**
1. Captura el **PIN nuevo**.
2. Repítelo en **Repita el PIN**.
3. Captura **Su contraseña actual**.
4. Da clic en **Guardar PIN**.

**Paso a paso (quitar):**
1. En **Quitar PIN**, captura **Su contraseña actual**.
2. Da clic en **Quitar PIN**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| PIN nuevo | Solo números, la cantidad exacta que indica la pantalla | Sí |
| Repita el PIN | El mismo PIN | Sí |
| Su contraseña actual | Tu contraseña | Sí |

**Mensajes y errores frecuentes:**
- "El PIN debe tener exactamente N números.": captura la cantidad indicada.
- "Los dos PIN no son iguales.": vuelve a escribirlos.
- "Escriba su contraseña actual.": captura tu contraseña.

**Notas:** No se permiten PIN con números repetidos (111111) ni seguidos (123456). Tu contraseña sigue funcionando. Los intentos fallidos con PIN o con contraseña cuentan igual para el bloqueo.

## Manual de Usuario

**Para qué sirve:** Consultar este manual dentro del sistema, solo con los módulos y opciones que tienes en tu menú, y descargarlo en PDF.

**Quién la ve:** Perfiles 100, 1, 2, 3, 4, 5, 6 y 17.

**Cómo llegar:** Menú › Usuario › Manual de Usuario.

**Paso a paso:**
1. Abre la opción. Arriba ves tu acceso, tu perfil (número y nombre) y la versión del manual.
2. Usa el **Contenido** para ir al módulo u opción que necesitas.
3. Da clic en **Descargar PDF** para obtener el mismo manual en un archivo que puedes guardar o imprimir.
4. Si eres administrador (perfiles 100, 1 o 5), elige otro perfil en la lista de arriba para ver el manual de ese perfil. La lista muestra el nombre de cada perfil (por ejemplo, SUPERUSUARIO) y marca el tuyo con "(el mío)". Si un perfil no tiene nombre registrado, aparece como "Perfil N".

**Campos:** No tiene campos de captura.

**Mensajes y errores frecuentes:**
- "Esta opción todavía no está documentada en el manual.": la opción está en tu menú, pero aún no tiene instrucciones; avisa a sistemas.
- "Este perfil no tiene opciones en el menú, por eso el manual no tiene módulos.": tu perfil no tiene opciones asignadas.

**Notas:** El manual se actualiza solo cuando sistemas publica cambios. Si te bloquearon o te permitieron alguna opción en particular, tu manual también lo refleja.

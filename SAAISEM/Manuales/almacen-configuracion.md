# Almacén › Configuración

## Alta de Proyecto

**Para qué sirve:** Dar de alta un proyecto nuevo.

**Quién la ve:** Perfiles 100, 1 y 5.

**Cómo llegar:** Menú › Configuración › Alta de Proyecto.

**Paso a paso:**
1. Captura los datos del proyecto.
2. Revisa el recuadro **Lo que se va a crear**.
3. Da clic en **Dar de alta el proyecto**.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Nombre del proyecto | Nombre (hasta 30 caracteres) | Sí |
| Abreviatura | De 2 a 6 letras o números, sin espacios ni guiones; se sugiere sola al escribir el nombre | Sí |
| Dirección | Domicilio (hasta 255 caracteres) | Sí |
| RFC | RFC de 12 caracteres (persona moral) o 13 (persona física) | Sí |
| Encabezado | Texto del encabezado de los documentos (hasta 150 caracteres) | Sí |
| Contrato | Número o nombre del contrato (hasta 255 caracteres) | No |
| Responsable sanitario de medicamento (2504) | Nombre; viene copiado del proyecto 1 | Sí |
| Responsable sanitario de dispositivos médicos (2505) | Nombre; viene copiado del proyecto 1 | Sí |

**Mensajes y errores frecuentes:**
- El botón **Dar de alta el proyecto** está desactivado hasta que los datos estén completos y correctos. En **Lo que se va a crear**, la lista **Falta corregir** te dice qué ajustar, por ejemplo: "El nombre es obligatorio y admite hasta 30 caracteres.", "La abreviatura lleva de 2 a 6 letras o números, sin espacios ni guiones." o "El RFC no tiene formato válido (12 caracteres persona moral, 13 persona física)."
- "Ya existe el proyecto…" o "La abreviatura … ya la usa el proyecto…": cambia el nombre o la abreviatura.
- "¿Dar de alta el proyecto …?": el sistema pide confirmación; acepta solo si los datos son correctos.
- "La página caducó. Vuelva a abrirla.": entra de nuevo a la opción.
- "No tiene permiso para dar de alta proyectos.": tu usuario no tiene acceso a esta opción.
- Al terminar aparece el aviso **Proyecto dado de alta** con lo que se creó (id, nomenclatura, columna en tb_medica, índice y ubicaciones); los campos se limpian y el proyecto queda elegido en la tabla.
- Si algo falla aparece el aviso **No se pudo dar de alta el proyecto** con los motivos; no se guarda nada y lo capturado se conserva para corregirlo.

**Notas:** El recuadro **Lo que se va a crear** se actualiza mientras capturas y muestra la nomenclatura y las ubicaciones de ingreso y salida del proyecto. El alta no se puede deshacer desde esta pantalla. Abajo aparece la lista **Proyectos existentes**: al elegir uno se muestran sus **Datos del proyecto** (datos capturados y lo que tiene en la base).

## Selección de Empresa

**Para qué sirve:** Elegir la empresa de cada proyecto. El logo de esa empresa sale en las remisiones y en los marbetes (de compra, de cajas y manual) del proyecto, y en la barra superior del sistema para quien trabaja con ese proyecto.

**Quién la ve:** Perfiles 100, 1 y 5.

**Cómo llegar:** Menú › Configuración › Selección de Empresa.

**Paso a paso:**
1. En **Empresa de cada proyecto**, busca el proyecto.
2. En la columna **Empresa**, elige la empresa. Se guarda en ese momento.
3. Revisa en la columna **Logo en remisiones y marbetes** el logo que saldrá.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Empresa | Empresa del catálogo de empresas, o **Sin empresa (logo de Medalfa)** | No |

**Mensajes y errores frecuentes:**
- "El proyecto … usará el logo de … en remisiones y marbetes.": se guardó.
- "Logo de la empresa no válido: sale el de Medalfa.": el archivo del logo no es una imagen PNG, JPG o GIF que el sistema pueda usar; avisa a sistemas para cambiarlo.
- "La empresa … no está activa.": elige otra empresa.
- "Falta aplicar el script 10_empresa_por_proyecto.sql en la base…": avisa a sistemas.
- "La página caducó. Vuelva a abrirla.": entra de nuevo a la opción.

**Notas:** Abajo aparece **Empresas registradas** con el logo, la clave y el RFC de cada empresa. El cambio aplica a lo que se imprima o reimprima después; lo ya impreso no cambia.

## Menús por Perfil y Usuario

**Para qué sirve:** Definir qué opciones del menú ve cada perfil o cada usuario.

**Quién la ve:** Perfil 100.

**Cómo llegar:** Menú › Configuración › Menús por Perfil y Usuario.

**Paso a paso:**
1. Elige el **Acceso** (Almacén, Compras, etc.).
2. En la pestaña **Por perfil**, elige el **Perfil**, marca u omite las opciones (**Marcar todas**, **Quitar todas**, **Deshacer cambios**) y da clic en **Guardar menú del perfil**.
3. En la pestaña **Por usuario**, busca al usuario, ajusta sus opciones y da clic en **Guardar permisos del usuario**. **Todo según su perfil** quita los ajustes propios.
4. En **Historial de cambios** consulta qué se modificó.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Acceso | Almacén, Compras u otro | Sí |
| Perfil | Perfil a configurar | Sí (pestaña Por perfil) |
| Buscar usuario / Usuario | Usuario a configurar | Sí (pestaña Por usuario) |

**Mensajes y errores frecuentes:**
- "Se guardó el menú del perfil …" y "Se guardaron los permisos de …": el cambio quedó registrado.
- "No había cambios que guardar.": no modificaste nada.
- "Hay cambios sin guardar. ¿Descartarlos?": confirma solo si quieres perder lo marcado.
- "No puede quitarle a su propio perfil la opción "Menús por Perfil y Usuario"" y "No puede bloquearse a sí mismo la opción "Menús por Perfil y Usuario".": el sistema evita que te quedes sin esta pantalla.
- "La página caducó. Vuelva a abrirla.": recarga la pantalla y repite el cambio.
- "No se pudo guardar. No se cambió nada.": inténtalo de nuevo; si persiste, avisa a sistemas.
- Aviso "Todavía no se pueden guardar cambios.": el menú se toma del archivo del sistema porque faltan las tablas de menú en la base; pide al administrador de la base que las cree.

**Notas:** Una opción bloqueada a un usuario tampoco se puede abrir escribiendo su dirección. El menú se lee al abrir cada pantalla; pide a la persona afectada que recargue o vuelva a entrar para ver el cambio. Pendiente de confirmar: no se encontró en el código si una sesión ya abierta conserva el menú anterior.

## Perfiles de Usuario

**Para qué sirve:** Dar de alta perfiles nuevos y suspender o reactivar los existentes.

**Quién la ve:** Perfil 100 (SUPERUSUARIO).

**Cómo llegar:** Menú › Configuración › Perfiles de Usuario.

**Paso a paso:**
1. Captura el **Nombre del perfil**.
2. Da clic en **Dar de alta**.
3. En la lista **Perfiles** puedes suspender o reactivar un perfil.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Nombre del perfil | De 3 a 30 caracteres: letras, números, espacios, punto y guion | Sí |

**Mensajes y errores frecuentes:**
- "El nombre del perfil debe tener de 3 a 30 caracteres."
- "El nombre solo puede llevar letras, números, espacios, punto y guion."
- "Ya existe el perfil …": usa otro nombre.
- "El perfil SUPERUSUARIO no se puede suspender."
- "No puede suspender su propio perfil."

**Notas:** Un perfil suspendido no puede iniciar sesión y no se ofrece al dar de alta usuarios. El nombre se guarda en mayúsculas.

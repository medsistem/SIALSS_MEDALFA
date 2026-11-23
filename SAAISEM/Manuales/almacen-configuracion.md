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

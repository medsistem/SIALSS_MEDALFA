# Almacén › Procesar

Los requerimientos de las unidades que se suben en **Carga de Archivos › Carga de Requerimiento** quedan como
**CARGADO XLX**. Antes de remisionarlos hay que procesarlos aquí: al procesarlos pasan a **PROCESADO** y ya salen en
la remisión y en **Generar Concentrado**.

| Estatus | Qué significa |
|---|---|
| CARGADO XLX | Se subió en la Carga de Requerimiento; falta procesarlo |
| RECIBIDO | Llegó de la farmacia; falta procesarlo |
| PROCESADO | Listo para remisionar |
| REMISIONADO | Ya se remisionó |

## Procesar Farmacia

**Para qué sirve:** Revisar los requerimientos cargados por unidad, fecha de entrega y tipo de insumo, y procesarlos para que se puedan remisionar.

**Quién la ve:** Perfiles 100, 1, 2, 3 y 7 (Documento y Tráfico).

**Cómo llegar:** Menú › Procesar › Procesar Farmacia.

**Paso a paso:**
1. Elige los filtros (de inicio salen los pendientes de procesar de todas las unidades) y da clic en **Mostrar**.
2. Cada renglón es un grupo: unidad, fecha de entrega y tipo de insumo (Normal, Red fría, APE o Controlado). Revisa las claves y las piezas.
3. Para ver el detalle por clave, da clic en **Excel** y se descarga el requerimiento de ese grupo.
4. Da clic en **Procesar** y confirma en la ventana. El grupo pasa a PROCESADO y desaparece de los pendientes.

**Campos:**

| Campo | Qué capturar | Obligatorio |
|---|---|---|
| Estatus | Pendientes de procesar, Procesados o Todos | Sí |
| Unidad | Una unidad o todas | No |
| Fecha de entrega | Desde y hasta (las dos o ninguna) | No |
| Fecha de carga | Desde y hasta (las dos o ninguna) | No |

**Mensajes y errores frecuentes:**
- "Indique las dos fechas del rango (desde y hasta) o déjelas vacías.": llena las dos fechas del rango o bórralas.
- "Ese requerimiento ya no está pendiente: otro usuario lo procesó o cambió. Actualice la lista.": alguien más lo procesó; da clic en **Mostrar**.
- "Solo se procesa lo que está CARGADO XLX o RECIBIDO.": lo procesado ya no se vuelve a procesar.
- "La página caducó. Vuelva a abrirla.": recarga la pantalla.

**Notas:** Procesar no se deshace desde la pantalla. Los insumos controlados, de APE y de red fría salen en su propio grupo según los catálogos de controlados, APE y red fría.

## Generar Concentrado

**Para qué sirve:** Juntar por fecha de entrega lo ya procesado y pendiente de remisionar, por clave, contra la existencia, para imprimirlo, exportarlo o enviarlo por correo.

**Quién la ve:** Perfiles 100, 1, 2, 3 y 7 (Documento y Tráfico).

**Cómo llegar:** Menú › Procesar › Generar Concentrado.

**Paso a paso:**
1. La pantalla muestra las fechas de entrega con requerimientos procesados; la **Ruta** es el día del mes.
2. Da clic en **Ver** para revisar el concentrado por clave (unidades, requerido, existencia y faltante en rojo). Puedes buscar por clave o descripción.
3. **PDF** abre el concentrado para imprimir (Imprimir global).
4. **Excel** descarga el concentrado.
5. **Correo**: escribe hasta 10 correos separados por coma y da clic en **Enviar**; se manda el concentrado en Excel adjunto.

**Mensajes y errores frecuentes:**
- "No hay requerimientos procesados pendientes de remisionar. Procéselos en Procesar Farmacia.": primero procesa los requerimientos.
- "El correo "…" no es válido.": corrige el correo.
- "No está configurada la cuenta de correo del sistema (CORREO_USUARIO y CORREO_CONTRASENA en el .env). Avise a sistemas.": falta configurar la cuenta de correo en el servidor.
- "El servidor de correo rechazó el envío. Revise los correos o intente más tarde.": vuelve a intentarlo o revisa los correos.

**Notas:** La existencia es la suma de los lotes con existencia de la clave en todo el almacén.

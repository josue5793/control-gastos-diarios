# Control Gastos Diarios

App Android nativa, simple y personal para registrar ingresos y egresos diarios,
ver el balance y analizar en qué se va el dinero. Tema claro con colores vivos personalizables, iconos visuales,
**sin animaciones**, sin servidor propio y sin analítica: los datos viven
solo en el teléfono (SQLite local). Salidas a red: el actualizador contra
GitHub Releases y, solo si inicias sesión, el perfil de Google (nombre/foto).

- **Repositorio:** https://github.com/josue5793/control-gastos-diarios (público, solo código; nunca datos)
- **Descargas:** https://github.com/josue5793/control-gastos-diarios/releases
- **Paquete:** `com.josue.gastos` · Android 8.0+ (API 26) · Java 17, sin Gradle, sin Kotlin, sin AndroidX
- **Versión actual:** v2.2 (versionCode 13), ver `version.properties` · **Release Latest:** https://github.com/josue5793/control-gastos-diarios/releases/tag/v2.2

## Documentación

- [PLAN.md](PLAN.md) — propósito, filosofía, flujo de trabajo, decisiones y pendientes.
- [INFORME-TECNICO.md](INFORME-TECNICO.md) — informe técnico vigente (hasta v2.2): arquitectura, datos, seguridad, actualizador, tests y limitaciones.
- [INFORME-TECNICO-v1.2.md](INFORME-TECNICO-v1.2.md) — informe histórico de la v1.2 (foto de ese momento; varias limitaciones ahí ya se corrigieron en v1.3).

## Historial de versiones

Todas las versiones comparten la **misma llave de firma** (custodia fuera del
repo, en `privado/` local): cada una instala encima de la anterior conservando
los datos, sin desinstalar.

| Versión | versionCode | Fecha | Qué trae | Release |
|---|---|---|---|---|
| v1.0 | — (MVP) | 1 ene 2027 | Registro ingreso/egreso, balance hoy/mes, historial editable, análisis 7 días/mes/categoría, CSV | [v1.0](https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.0) |
| v1.1 | 2 | 1 ene 2027 | Configuración, bloqueo huella/PIN, actualizador automático desde GitHub Releases | [v1.1](https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.1) |
| v1.2 | 3 | 1 ene 2027 | Visual: tarjeta bancaria clara, botones ingreso/egreso, categorías con color, dona/barras, sin animaciones | [v1.2](https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.2) |
| v1.3 | 4 | 1 ene 2027 | Montos sin ambigüedad, separador de miles, selector de fecha, backoff de PIN, respaldo sin datos, versión única | [v1.3](https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.3) |
| v1.4 | 5 | 1 ene 2027 | Nuevo icono de Josué (moneda dorada `$` sobre azul), todas las densidades + adaptativo | [v1.4](https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.4) |
| v1.5 | 6 | 1 ene 2027 | Capturas permitidas (bloqueo opcional en Ajustes), contraste de categorías, fecha dd/mm/aa, novedades en Actualizaciones, LOGS copiar/enviar | [v1.5](https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.5) |
| v1.6 | 7 | 1 ene 2027 | Tarjetas de categorías corregidas: 3 columnas, icono y nombre completos sin recortes | [v1.6](https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.6) |
| v1.7 | 8 | 1 ene 2027 | Personalización en Configuración, tarjetas desplegables por categoría, ojo mostrar/ocultar saldo | [v1.7](https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.7) |
| v1.8 | 9 | 1 ene 2027 | Categorías propias de ingresos separadas de egresos, migración automática de datos, análisis de ingresos por categoría | [v1.8](https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.8) |
| v1.9 | 10 | 1 ene 2027 | Nueva carátula profesional elegante con colores vivos; 6 temas/paletas en Personalización, persistentes y con contraste AA | [v1.9](https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.9) |
| v2.0 | 11 | 1 ene 2027 | Visualización EER de SQLite dentro de la app, solo lectura y sin exponer montos/notas | [v2.0](https://github.com/josue5793/control-gastos-diarios/releases/tag/v2.0) |
| v2.1 | 12 | 1 ene 2027 | Presupuestos con alerta, meta de ahorro, recurrentes, búsqueda/filtros, importar/restaurar CSV, PDF mensual y categorías personalizadas | [v2.1](https://github.com/josue5793/control-gastos-diarios/releases/tag/v2.1) |
| v2.2 | 13 | 1 ene 2027 | Perfil Google (nombre/foto al principio), menú aparte de Ahorro, saldo con fuente/máscara ajustada, encabezado sin leyenda | [v2.2 Latest](https://github.com/josue5793/control-gastos-diarios/releases/tag/v2.2) |

## MVP 1.0 (1 ene 2027)
- Inicio: balance de hoy y del mes, ingresos/egresos, movimientos de hoy.
- Registrar: ingreso/egreso, monto, categoría con icono, nota y fecha.
- Historial: todos los movimientos, tocar para editar o borrar.
- Análisis: últimos 7 días, mes y egresos por categoría con barras.
- Datos locales (SQLite), sin cuenta ni servidor. Exportar CSV (botón CSV).
- APK firmada con llave propia (custodia fuera del repo); futuras versiones con la misma llave instalan encima.

## v1.1 (1 ene 2027)
- ⚙️ Zona de **Configuración**: seguridad, actualizaciones, datos/CSV y versión.
- 🔐 **Bloqueo con huella / PIN**: PIN propio de 4–6 dígitos (guardado con sal + SHA-256 estirado, nunca en claro); huella o credencial del equipo cuando el teléfono lo permite; se bloquea al salir de la app y la pantalla queda protegida (FLAG_SECURE).
- ⬆️ **Actualizador automático**: revisa GitHub Releases al abrir (máx. 1 vez al día, configurable) o con el botón «Buscar actualización ahora»; si hay versión nueva ofrece descargar, verifica paquete, versión y **misma firma** antes de instalar encima. Android pedirá confirmar la instalación y, la primera vez, permitir instalar desde la app.
- 🌐 El repositorio se hizo **público** (solo código, sin datos) para que la app pueda descargar la actualización sin sesión de GitHub: con repo privado, GitHub responde 404 a quien no tiene sesión (comprobado en esta versión).
- Misma llave de firma que la 1.0: instala encima sin desinstalar y conserva los datos.

## v1.2 (1 ene 2027) — Visual
- 💳 Inicio tipo **tarjeta bancaria clara** con balance del mes grande, ingresos/egresos y balance de hoy.
- Botones grandes **⬇ Egreso / ⬆ Ingreso** en inicio: registro en 3 toques (tipo → monto → categoría/guardar).
- 🎨 **Categorías con color propio** en historial, chips del formulario, barras y gráfica.
- 📊 Análisis con **gráfica de dona** de egresos del mes + barras de colores por categoría.
- **Sin animaciones**, por decisión de Josué.
- Flujo: huella/PIN → balance → registro rápido → historial/análisis → ajustes.
- Misma llave de firma: instala encima de 1.0/1.1 conservando datos.

## v1.3 (1 ene 2027) — Montos, fecha y seguridad práctica
- 💵 **Montos sin ambigüedad**: `150,50` es ciento cincuenta con cincuenta (antes se volvía 15050); `1,500` sigue siendo mil quinientos y `$1,234.50` se acepta. Formatos ambiguos se rechazan con aviso, nunca se adivinan. Cálculo interno en centavos (`long`).
- 🔢 **Separador de miles** en toda la app: `$1,234.50` / `-$1,234.50`.
- 📅 **Selector de fecha** (DatePicker) al registrar/editar, con validación ISO `AAAA-MM-DD` antes de guardar: ya no hay movimientos que desaparezcan por fecha mal escrita.
- 🔐 **Backoff de PIN**: tras 2 intentos fallidos, espera creciente (30 s → 15 min), persistida en el equipo; cerrar la app no la reinicia. La huella sigue disponible.
- 🛡️ **Respaldo**: `allowBackup` explícito con reglas que excluyen `gastos.db` y `ajustes.xml` (PIN) del respaldo en la nube y de la transferencia entre equipos.
- 🏷️ **Versión única**: `version.properties` manda; `compilar.sh` sincroniza manifiesto, constantes y nombre del APK, corre los tests y verifica firma + SHA-256.
- Misma llave de firma, mismo SQLite `gastos.db`: instala encima de v1.2 conservando datos. Sin Gradle, sin Kotlin, sin AndroidX, sin animaciones.

## v1.4 (1 ene 2027) — Icono de Josué
- 🚀 **Release Latest publicada:** https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.4 (asset único `gastos-diarios-1.4.apk`).
- 🪙 **Nuevo icono**: cuadrado azul con moneda dorada `$` (imagen de Josué), en todas las densidades (legacy 48–192 px) y **adaptativo** API 26+ (fondo azul `#214E78` + moneda centrada en zona segura, también `roundIcon`).
- Fuente reproducible en el repo: `app/icono-fuente.png.b64` (PNG 512×512 en base64); `herramientas/generar_icono.py` regenera los PNG al compilar (`compilar.sh`), sin binarios sueltos ni datos.
- Misma llave de firma, mismo SQLite `gastos.db`: instala encima de v1.3 conservando datos. Sin Gradle, sin Kotlin, sin AndroidX, sin animaciones.

## v1.5 (1 ene 2027) — Capturas, contraste, fecha y LOGS
- 📸 **Capturas de pantalla permitidas por defecto.** En Ajustes → Seguridad está el interruptor «Bloquear capturas de pantalla» (apagado por defecto); solo si lo activas se aplica `FLAG_SECURE`. El bloqueo huella/PIN ya no fuerza el bloqueo de capturas.
- 🎨 **Contraste al registrar**: las opciones de colores (chips de categoría) ahora llevan fondo pastel de su color, **texto oscuro legible**, borde de su color y ✓ en la seleccionada (antes texto blanco sobre colores claros, ilegible).
- 📅 **Fecha visible `dd/mm/aa`** en el formulario y el historial, con **hoy por defecto** y selector de fecha; por dentro se sigue guardando ISO `AAAA-MM-DD` en SQLite (compatibilidad total con datos anteriores) y el CSV sigue en ISO.
- ⬆️ **Zona de actualizaciones con resumen**: Ajustes → Actualizaciones muestra «Novedades de esta versión» con lo que hace la app en la versión instalada.
- 🧾 **LOGS de errores** en Ajustes: captura errores no capturados y errores clave (guardar, biometría, buscar/descargar/verificar/instalar actualización) en un archivo local con fecha `dd/mm/aa`, hora, versión y detalle; botones **Ver / Copiar / Enviar / Borrar**. Tope ~100 KB (se conserva lo reciente) y fuera del respaldo. No registra montos, notas ni PIN.
- Misma llave de firma, mismo SQLite `gastos.db`: instala encima de v1.4 conservando datos. Sin Gradle, sin Kotlin, sin AndroidX, sin animaciones. Tests 41/41.

## v1.6 (1 ene 2027) — Tarjetas de categorías legibles
- 🎨 Corrección desde la captura en teléfono de Josué: en v1.5 las tarjetas de colores iban 5 por fila (44 dp de alto, icono y nombre en una línea) y los nombres salían recortados.
- Ahora van **3 columnas × 3 filas**, tarjetas de **68 dp** con el **icono en la primera línea y el nombre completo en la segunda**, texto oscuro en negrita de 13 sp con autoajuste (mínimo 10 sp en pantallas estrechas o fuente grande) y sin elipsis.
- El formulario del diálogo ahora tiene desplazamiento vertical para que las tarjetas más altas no empujen nota, fecha ni botones fuera de pantallas pequeñas.
- Misma llave de firma, mismo SQLite `gastos.db`: instala encima de v1.5 conservando datos. Sin Gradle, sin Kotlin, sin AndroidX, sin animaciones. Tests 41/41.

## v1.7 (1 ene 2027) — Personalización, desplegables y ojo de saldo
- 🎨 Nueva zona **Personalización** en Configuración: mostrar/ocultar el saldo de la ventana principal y elegir si al ocultarlo también se ocultan ingresos, egresos y balance de hoy.
- 🗂️ **Configuración en tarjetas desplegables** por categoría: Personalización, Seguridad, Actualizaciones, LOGS de errores y Datos. Toca el encabezado (▸/▾) para abrir o cerrar; la app recuerda qué tarjetas dejaste abiertas.
- 👁️ **Ojo en la ventana principal** junto a «Balance del mes»: un toque oculta el saldo (`$••••••`, sin revelar monto ni signo) y otro lo muestra. La elección es **persistente** (se recuerda al cerrar y reabrir) y es la misma del interruptor en Personalización.
- Misma llave de firma, mismo SQLite `gastos.db`: instala encima de v1.6 conservando datos. Sin Gradle, sin Kotlin, sin AndroidX, sin animaciones. Tests 44/44.

## v1.8 (1 ene 2027) — Categorías propias de ingresos
- 💰 **Ingresos con sus propias categorías**: Sueldo, Ventas, Honorarios, Beca, Reembolso, Intereses, Renta, Capital inicial y Otro ingreso. Ya no comparten la lista con los egresos.
- 🧾 **Egresos** conservan: Comida, Transporte, Casa, Salud, Escuela, Trabajo y Otro.
- 🔄 Al registrar/editar, cambiar Egreso/Ingreso reconstruye las tarjetas de categorías de ese tipo; no se puede guardar una categoría del otro tipo.
- 🗂️ **Migración automática e idempotente** al abrir: Sueldo/Ventas se conservan, Trabajo (ingreso) pasa a Honorarios, Otro (ingreso) a Otro ingreso y cualquier categoría del otro tipo cae en Otro/Otro ingreso conservando la original en la nota («Antes: …»). Sin perder movimientos ni montos.
- 📊 **Análisis** muestra dona + barras de **ingresos del mes por categoría** y de egresos por categoría. Historial y CSV compatibles (mismo formato, categorías nuevas en texto).
- Misma llave de firma, mismo SQLite `gastos.db`: instala encima de v1.7 conservando datos. Sin Gradle, sin Kotlin, sin AndroidX, sin animaciones. Tests 78/78.

## v1.9 (1 ene 2027) — Nueva carátula y temas de colores
- 💳 **Nueva carátula** profesional y elegante con **colores vivos**: tarjeta de balance con degradado del tema (primario → acento), texto blanco, balance protagonista y mini-tarjetas de ingresos, egresos y hoy. El ojo mostrar/ocultar saldo sigue en su sitio.
- 🎨 **Cambiar los colores de la app** en Configuración → **Personalización**: 6 temas — **Azul dorado** (por defecto), **Esmeralda**, **Coral vivo**, **Violeta**, **Turquesa** y **Rojo vino** — cada uno con botón en degradado de su paleta y ✓ en el elegido.
- El tema se **aplica al instante en toda la app** (carátula, fondo, tarjetas, navegación con pestaña activa en color, botones y pantalla de bloqueo) y **se recuerda** al cerrar y reabrir (`tema` en ajustes).
- **Contraste AA verificado por tests**: las 6 paletas cumplen ≥ 4.5:1 en blanco sobre primario/acento y en texto/gris sobre fondo y superficie. Los colores semánticos ingreso verde / egreso rojo se conservan.
- Sin animaciones, misma llave de firma, mismo SQLite `gastos.db`: instala encima de v1.8 conservando datos y preferencias. Sin Gradle, sin Kotlin, sin AndroidX. Tests 131/131.

## v2.0 (1 ene 2027) — Diagrama EER de la base de datos
- 🗄️ En **Configuración → Datos → Ver diagrama EER de la BD** se muestra la estructura de SQLite (`gastos.db`) dentro de la app.
- El diagrama presenta **TIPO**, **CATEGORIA** y **MOVIMIENTO**, relaciones **1:N**, campos físicos de `movimientos` (`id`, `tipo`, `monto`, `categoria`, `nota`, `fecha`), PK y tabla interna `sqlite_sequence`.
- 🔒 **Solo lectura y seguro**: consulta metadatos con `sqlite_master` y `PRAGMA table_info(movimientos)`; muestra conteo total, pero **no montos, notas ni fechas** de movimientos.
- Aclara la realidad del diseño: la única tabla física de negocio es `movimientos`; tipo y categoría son catálogos conceptuales en código, guardados desnormalizados y **sin llaves foráneas físicas**.
- Sin animaciones, misma llave de firma, mismo SQLite `gastos.db`: instala encima de v1.9 conservando datos y preferencias. Sin Gradle, sin Kotlin, sin AndroidX. Tests 145/145.

## v2.1 (1 ene 2027) — Presupuestos, ahorro, recurrentes y más
- 🎯 **Presupuestos por categoría** de egreso (Configuración → Presupuestos): límite mensual, barra de progreso en Análisis, alerta en Inicio y al guardar cuando va al **80%** o alcanza el **100%**.
- 🐷 **Meta de ahorro mensual** con apartado desde ingresos: tarjeta en Inicio y Análisis con progreso, faltante y balance del mes tras el apartado. El apartado vive en la tabla `ahorros` y no altera el balance de movimientos.
- 🔁 **Recurrentes** semanales, quincenales o mensuales (Configuración → Recurrentes): al abrir la app se registran solos los vencidos y avanza la próxima fecha, en transacción.
- 🔎 **Historial con búsqueda y filtros** por texto (nota/categoría/fecha dd/mm/aa), tipo y categoría, con conteo de resultados.
- 📥 **Importar CSV** (agrega sin duplicar iguales) y **Restaurar CSV** (reemplaza todo, con confirmación) desde Configuración → Datos; formato `fecha,tipo,categoria,nota,monto`, con reporte de líneas con error. Categorías desconocidas del CSV se crean como personalizadas.
- 📄 **Resumen mensual en PDF** (Análisis o Datos): totales, ahorro, presupuestos, categorías y movimientos del mes, guardado donde elijas.
- 🏷️ **Categorías personalizadas** de ingreso/egreso con icono y color (Configuración → Categorías personalizadas); aparecen al registrar y en análisis/filtros. No se puede borrar una en uso.
- 🗄️ Migración **aditiva y segura**: tablas nuevas `presupuestos`, `recurrentes`, `categorias_personalizadas` y `ahorros` con `CREATE TABLE IF NOT EXISTS`; `movimientos` no se toca. Misma llave de firma: instala encima de v2.0 conservando datos. Sin Gradle, sin Kotlin, sin AndroidX, sin animaciones. Tests 187/187.

## v2.2 (1 ene 2027) — Perfil Google, menú Ahorro y saldo ajustado
- 👤 **Iniciar sesión con Google**: elige tu cuenta Google del equipo y autoriza el perfil; tu **nombre y foto aparecen al principio** de la app. También está en Configuración → **Cuenta Google** (cambiar cuenta / cerrar sesión).
- 🔒 Solo identidad para mostrar: nombre/correo/foto se guardan **en este teléfono** (preferencias + foto local, fuera del respaldo). **No se suben movimientos**, no hay servidor propio y la app sigue funcionando **offline** con el perfil guardado; cerrar sesión no toca tus datos.
- 🐷 **Ahorro en menú aparte**: nuevo botón **🐷 Ahorro** en la navegación con meta, apartado y lista de apartados del mes. La tarjeta ya no ocupa la ventana principal ni Análisis.
- 👁️ **Saldo con fuente ajustada**: balance principal a 36 sp con autoajuste en una línea y máscara compacta `$•••.••`; mostrar/ocultar ya no dispara el tamaño ni parte los mini-datos en dos líneas.
- Encabezado limpio: se quitó la leyenda «Tu dinero, claro cada día · <tema>».
- Misma llave de firma, mismo SQLite `gastos.db`: instala encima de v2.1 conservando datos. Sin Gradle, sin Kotlin, sin AndroidX, sin animaciones. Tests 198/198.

## Privacidad y seguridad (resumen)

- Sin servidor propio, sin analítica, sin publicidad, sin rastreadores. La sesión de Google (v2.2) es opcional y solo trae nombre/foto para mostrar; no sincroniza ni sube movimientos.
- El dinero se guarda en **centavos enteros** en SQLite local (`gastos.db`); el repo público contiene solo código, jamás movimientos.
- Bloqueo huella/PIN con PIN hasheado con sal, backoff de intentos y re-bloqueo al salir. Capturas permitidas por defecto; `FLAG_SECURE` solo si activas «Bloquear capturas de pantalla» en Ajustes (v1.5).
- `gastos.db` y las preferencias del PIN quedan **fuera** del respaldo en la nube y de la transferencia entre equipos (reglas en `app/res/xml/`).
- La base de datos **no está cifrada**: el bloqueo protege la entrada por la interfaz, no una extracción de archivos del teléfono. Detalle y limitaciones en [INFORME-TECNICO.md](INFORME-TECNICO.md).
- La llave de firma vive fuera del repo (`privado/`, en `.gitignore`). **Perderla impediría actualizar encima para siempre**: es el activo más crítico del proyecto.

## Compilar, firmar y verificar

Requiere JDK 17 + Android build-tools 34 (en `~/workspace/android-tools`) y la
llave local en `privado/` (nunca en el repo).

```bash
cd ~/workspace/control-gastos
./compilar.sh   # tests + manifiesto/constantes desde version.properties
                # + icono + firma con privado/ + apksigner verify + SHA-256

# Verificación manual opcional:
export PATH=$HOME/workspace/android-tools/jdk17/bin:$PATH
BT=~/workspace/android-tools/sdk/build-tools/34.0.0
$BT/apksigner verify --verbose --print-certs gastos-diarios-2.2.apk
$BT/aapt2 dump badging gastos-diarios-2.2.apk | head -1
sha256sum gastos-diarios-2.2.apk
```

Tests: `tests/TestCalculos.java` (198/198 en v2.2; los ejecuta `compilar.sh`).

## Publicación (disciplina de release)

1. Cambiar solo `version.properties` (`VERSION` y `VERSION_CODE` siempre creciente).
2. `./compilar.sh` en verde (tests + firma + SHA-256).
3. Push a `main` con README/PLAN/informe actualizados en la misma versión.
4. Release `vX.Y` marcada **Latest** con **un solo** APK asset (`gastos-diarios-X.Y.apk`) y notas de novedades.
5. Prueba en el teléfono de Josué instalando **encima** de la versión anterior, conservando datos.

## Pendiente

- Prueba en teléfono de v2.2: actualizar encima, iniciar sesión con Google y ver nombre/foto al principio, cerrar/reabrir sin conexión, abrir el menú 🐷 Ahorro y apartar, y mostrar/ocultar el saldo sin cambio de tamaño.
- Mejoras candidatas (sin construir hasta que Josué lo pida): confirmación + deshacer al borrar, cifrado de la BD con AndroidKeyStore. Ver [PLAN.md](PLAN.md).

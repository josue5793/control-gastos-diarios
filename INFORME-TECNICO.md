# Informe técnico — Control Gastos Diarios (v1.0–v2.2)

**Fecha:** 1 de enero de 2027 · **Versión vigente del código:** 2.2 (versionCode 13) · **Paquete:** `com.josue.gastos`
**Repositorio:** https://github.com/josue5793/control-gastos-diarios (público, solo código)
**Releases:** https://github.com/josue5793/control-gastos-diarios/releases · **Latest v2.2:** https://github.com/josue5793/control-gastos-diarios/releases/tag/v2.2

Informe elaborado leyendo el código fuente real, verificando los APK y
re-ejecutando los tests. Sustituye como documento vigente al
[INFORME-TECNICO-v1.2.md](INFORME-TECNICO-v1.2.md), que queda como foto
histórica de la v1.2. Lo no probado en el teléfono de Josué se marca como
pendiente de prueba en campo.

---

## 1. Resumen ejecutivo

App Android nativa, mínima y local, para registrar ingresos y egresos
diarios, ver balance (hoy/mes), historial editable, análisis por categoría
y exportar CSV. Sin cuenta, sin servidor propio, sin analítica: los datos
viven solo en el teléfono. La única salida a red es el actualizador, que
consulta GitHub Releases. Propósito, filosofía y prioridades en
[PLAN.md](PLAN.md).

| Dato | Valor |
|---|---|
| APK v2.2 | `gastos-diarios-2.2.apk`, 443,979 bytes |
| SHA-256 del APK v2.2 | `0c183ee9dfb151531cfd4684a214c0b1ece720836a12a96b029efa6904cbeea0` |
| Certificado de firma (SHA-256) | `32a21b695368d6498d36c571f9e1b3629cccee6edb468bc951abfba1b70bbb92` (idéntico en v1.0–v2.2) |
| Titular del certificado | CN=Josue Hernandez, O=Personal, C=MX (autofirmado) |
| Android mínimo / objetivo / compilación | API 26 (Android 8.0) / API 34 / API 34 |
| Lenguaje | Java 17, sin Kotlin, sin AndroidX, sin Gradle, sin dependencias |
| Código propio | 1,351 líneas Java (6 clases) + 114 de tests + script de build e icono |
| Permisos | 3: `INTERNET`, `REQUEST_INSTALL_PACKAGES`, `USE_BIOMETRIC` |
| Tests | 145/145 (los ejecuta `compilar.sh`) |
| Animaciones | Ninguna (por decisión de Josué desde v1.2) |

### Historial completo

| Versión | versionCode | APK (bytes) | SHA-256 del APK | Contenido |
|---|---|---|---|---|
| v1.0 | — (MVP) | 20,986 | `cb42799847f5f62ae92e73d24d04a5596442bd0494fab1b9220905d456156184` | Registro, balance hoy/mes, historial, análisis, CSV |
| v1.1 | 2 | 33,274 | `9ac8f3920003e16cbb96030cca2acb7a9f1ad396edd990e4dffaab9ab284e651` | Configuración, bloqueo huella/PIN, actualizador automático |
| v1.2 | 3 | 33,274 | `f3a0b1d7dd8fea9ab849ccf7b83be1612760bd21091ea0872efd6cf53fcb4617` | Visual: tarjeta bancaria, botones ingreso/egreso, colores, dona |
| v1.3 | 4 | 37,519 | `79a06c9514ce015c32df460914553f0484b05b6f0bc39f4c9d8c2a09f95e32ad` | Montos, fecha, backoff PIN, respaldo sin datos, versión única |
| v1.4 | 5 | 407,115 | `04e47eb4ea22f171d1c9a971780e0f7c6cceeee2c51dbcf06ddb3e1647db5f88` | Icono de Josué, todas las densidades + adaptativo |
| v1.5 | 6 | 411,211 | `88c5a84615861eb118620ee59e4661f9f0a91e6dccd2a5bcc5247ba8e9e35a25` | Capturas permitidas/bloqueo opcional, contraste chips, fecha dd/mm/aa, novedades, LOGS |
| v1.6 | 7 | 411,211 | `23151d35041d3e71fc06a724cb7b7d4c4f23c58ef60f5e78e73c7028461625d3` | Tarjetas de categorías 3×3, icono y nombre completos sin recortes |
| v1.7 | 8 | 415,307 | `b4388a002190657124fb06df93f674feb9d570c2698a6036ab56e9d0f4456073` | Personalización, tarjetas desplegables de Configuración, ojo de saldo persistente |
| v1.8 | 9 | 415,307 | `2efa75969967d14e14a51347b6a2f615658eb30a8c77763725cb13b6237dde7f` | Categorías propias de ingresos separadas de egresos, migración de datos, análisis de ingresos por categoría |
| v1.9 | 10 | 419,403 | `ad361c4a5ddcbf8bd989de781764396a936d6d0bef966159a12e37afdf371b4e` | Nueva carátula profesional con colores vivos, 6 temas/paletas persistentes con contraste AA |
| v2.0 | 11 | 423,499 | `6904fc93932a1bb94d518ff7c0d45a740ed45715dfecf595e922346a95399d43` | Visualización EER de SQLite en la app, solo lectura, sin montos/notas |
| v2.1 | 12 | 439,883 | `fa47a62a18cbf7347689f124822ad4ef82cf67502ae2572744c33f113d49365d` | Presupuestos/alerta, meta de ahorro, recurrentes, búsqueda/filtros, importar/restaurar CSV, PDF mensual, categorías personalizadas |
| v2.2 | 13 | 443,979 | `0c183ee9dfb151531cfd4684a214c0b1ece720836a12a96b029efa6904cbeea0` | Perfil Google nombre/foto, menú Ahorro, saldo ajustado, sin leyenda |

Las diez comparten certificado de firma (verificado por digest en cada
APK): cada versión instala encima de la anterior conservando datos.

Releases publicadas: v1.0–v2.2 (Latest en su momento, un APK por release).
La v2.2 es la **Release Latest**
(https://github.com/josue5793/control-gastos-diarios/releases/tag/v2.2),
con asset único `gastos-diarios-2.2.apk`. Solo queda pendiente la prueba
en el teléfono de Josué del diagrama EER (y de paso carátula/temas v1.9).

---

## 2. Arquitectura

### 2.1 Estructura del código

```
version.properties            ÚNICA fuente de versión (VERSION / VERSION_CODE)
compilar.sh                   tests + build + firma + verificación, sin Gradle
app/
  AndroidManifest.xml         plantilla (@VERSION@/@VERSION_CODE@ los pone compilar.sh)
  icono-fuente.png.b64        fuente del icono (PNG 512×512 en base64, v1.4)
  res/values/                 tema claro, colores (fondo del icono adaptativo)
  res/mipmap-*/               icono legacy y foreground por densidad (generados)
  res/mipmap-anydpi-v26/      icono adaptativo + roundIcon (v1.4)
  res/xml/                    backup_rules / data_extraction_rules (v1.3)
  src/com/josue/gastos/
    MainActivity.java (998 líneas)  TODA la UI y la lógica de pantallas
    Calculos.java     (163 líneas)  dinero, montos, categorías por tipo/migración, CSV, fecha
    Seguridad.java    ( 48 líneas)  PIN: sal, hash, backoff de intentos
    VersionUtil.java  ( 23 líneas)  comparación de versiones del actualizador
    Temas.java        ( 52 líneas)  paletas y contraste AA (v1.9)
    EsquemaBd.java    ( 67 líneas)  modelo EER SQLite solo lectura (v2.0)
tests/TestCalculos.java (114 líneas) tests de lógica pura, sin framework
herramientas/generar_icono.py       regenera los PNG del icono al compilar
privado/                             llave de firma (fuera del repo, en .gitignore)
```

### 2.2 Decisiones de arquitectura

- **Una sola Activity** (`MainActivity`, exportada como launcher). Sin
  fragments ni librería de navegación: un `ScrollView` central cuyo contenido
  se reconstruye en cada cambio de pestaña (`mostrar()` → `inicio()` /
  `historial()` / `analisis()` / `ajustes()`), con barra inferior construida
  a mano (Inicio, Historial, ＋ Registrar, Análisis, Ajustes).
- **UI 100% programática**: sin layouts XML; helpers propios (`texto()`,
  `boton()`, `tarjeta()`, `dp()`). Ventaja: cero dependencias y APK pequeño.
  Costo: `MainActivity` concentra UI, base de datos, bloqueo y actualizador;
  es el primer candidato a dividir si la app crece.
- **Sin dependencias externas**: solo APIs del sistema Android y `org.json`.
  Nada que actualizar por vulnerabilidades de terceros.
- **Hilos**: red y descarga en `new Thread(...)` con retorno a UI vía
  `runOnUiThread`. Sin servicios en segundo plano: el actualizador solo
  trabaja con la app abierta.
- **Estado en memoria**: banderas `desbloqueado`, `autenticando`,
  `omitirBloqueo`, `interfazCreada`. Al rotar, la actividad se recrea y, con
  bloqueo activo, vuelve a pedir huella/PIN (seguro, aunque molesto).

### 2.3 Flujo de trabajo (UX)

```
Abrir app → (si bloqueo activo) huella/PIN → Inicio (tarjeta de balance)
  → ⬇ Egreso / ⬆ Ingreso (tipo preseleccionado) → monto → categoría → Guardar
  → Historial (tocar fila = editar/borrar) · Análisis (7 días, mes, dona, barras)
  → Ajustes (seguridad, actualizaciones, datos/CSV, versión)
  → Salir de la app → se re-bloquea automáticamente
```

Registro rápido en 3 toques desde Inicio. El formulario es un diálogo con
tipo, monto, chips de categoría con color e icono, nota y fecha con
selector (DatePicker desde v1.3).

---

## 3. Datos

### 3.1 Base de datos local (SQLite)

Archivo `gastos.db` en el almacenamiento privado de la app, una sola tabla,
creada con `CREATE TABLE IF NOT EXISTS` al arrancar:

```sql
CREATE TABLE movimientos(
  id        INTEGER PRIMARY KEY AUTOINCREMENT,
  tipo      INTEGER,   -- 0 = egreso, 1 = ingreso
  monto     INTEGER,   -- CENTAVOS (15050 = $150.50), nunca flotante
  categoria TEXT,      -- una de 9 categorías fijas
  nota      TEXT,
  fecha     TEXT       -- 'AAAA-MM-DD'
);
```

- **Dinero en centavos enteros** (`long`): los balances nunca acumulan error
  de redondeo. Desde v1.3 el parseo de entrada también es entero, sin
  `double` (ver §6).
- **Fecha como texto ISO** `AAAA-MM-DD`: filtrar hoy (`fecha = ?`), mes
  (`substr(fecha,1,7) = ?`) y últimos 7 días (`fecha >= ?`) con comparaciones
  de texto y orden cronológico directo.
- Consultas parametrizadas (`?` + argumentos): sin inyección SQL desde nota
  o categoría.
- Totales en memoria sumando la lista leída; suficiente para una persona.
- Sin migraciones versionadas ni índices: cambiar la tabla en el futuro
  exige migración manual cuidadosa para no perder datos al actualizar.

### 3.2 Preferencias (SharedPreferences `ajustes`)

| Clave | Uso |
|---|---|
| `bloqueo` | bloqueo huella/PIN activado |
| `pin_sal` / `pin_hash` | sal aleatoria y hash del PIN (nunca el PIN) |
| `pin_intentos` / `pin_bloqueo_hasta_ms` | backoff de intentos fallidos (v1.3) |
| `auto_actualizar` | buscar actualización al abrir (def. sí) |
| `ultimo_chequeo_ms` / `ultimo_chequeo` | última revisión (tope 1/día automática) |

### 3.3 Categorías

Nueve fijas en código, con icono emoji y color propio en historial, chips,
barras y dona: Comida 🍔, Transporte 🚗, Casa 🏠, Salud 💊, Escuela 🎓,
Trabajo 💼, Ventas 🛒, Sueldo 💵, Otro 📌. No editables por el usuario.

### 3.4 Exportación CSV

Botón CSV (cabecera y Ajustes): genera `fecha,tipo,categoria,nota,monto`
con escape de comillas y lo comparte como texto (`ACTION_SEND`, `text/csv`).
No es un archivo adjunto real y no hay importación/restauración: si se
pierde el teléfono sin CSV reciente, se pierden los datos (riesgo asumido,
ver PLAN.md).

### 3.5 Privacidad de datos

- Sin cuenta, sin servidor, sin analítica, sin publicidad, sin rastreadores.
- El repo público contiene solo código; ningún dato financiero sale del
  teléfono salvo el CSV que el usuario comparta y la consulta del
  actualizador a GitHub (sin datos del usuario, `User-Agent` genérico).
- Desde v1.3, `gastos.db` y `ajustes.xml` están excluidos del respaldo en la
  nube y de la transferencia entre equipos (`app/res/xml/backup_rules.xml`
  y `data_extraction_rules.xml`, con `allowBackup` explícito en el manifiesto).

---

## 4. Seguridad

### 4.1 Bloqueo con huella / PIN (v1.1, reforzado en v1.3)

- **PIN propio de 4 a 6 dígitos**, obligatorio antes de activar el bloqueo.
  Nunca en claro: `SHA-256` con **sal aleatoria de 16 bytes**
  (`SecureRandom`) y **10,000 iteraciones**; comparación en tiempo constante
  (`MessageDigest.isEqual`).
- **Backoff de intentos (v1.3)**: 2 intentos libres y luego espera creciente
  30 s → 1 → 2 → 5 → 15 min, persistida en `ajustes`; cerrar la app no la
  reinicia. La huella sigue disponible y un desbloqueo correcto resetea el
  contador.
- **Huella / credencial del equipo**: `BiometricPrompt` del sistema. En
  API 30+ acepta biometría fuerte o el bloqueo del equipo; en API 28–29 solo
  biometría con botón «Usar PIN»; en API 26–27 solo PIN de la app.
- **Re-bloqueo al salir**: `onStop()` bloquea y `onResume()` muestra la
  pantalla de bloqueo antes que cualquier dato, con excepciones controladas
  (`omitirBloqueo`) para CSV, permiso de instalación y actualización.
- **`FLAG_SECURE` solo opcional (v1.5)**: capturas permitidas por defecto; el interruptor «Bloquear capturas de pantalla» en Ajustes → Seguridad lo activa. El bloqueo huella/PIN ya no lo fuerza.

### 4.2 Firma e instalación encima

- APK firmado con llave propia fuera del repo (`privado/`, excluido por
  `.gitignore` junto con `build/`, `*.apk` y `*.idsig`). Certificado
  autofirmado, normal en distribución directa Android.
- **Regla de oro cumplida en v1.0–v1.4**: mismo certificado (digest
  verificado en cada APK), actualización encima sin desinstalar ni perder datos.
- Si la llave se perdiera, no habría actualizaciones encima nunca: su
  custodia/respaldo fuera de este equipo es el activo más crítico.

### 4.3 Superficie de ataque

- Una sola actividad exportada (launcher). Sin receptores, proveedores,
  deep links ni WebViews.
- Red solo hacia `api.github.com` y la URL del asset (HTTPS).
- Permisos mínimos: Internet (actualizador), instalar paquetes
  (actualizador), biometría (bloqueo). Sin contactos, ubicación,
  almacenamiento ni cámara.

### 4.4 Debilidades conocidas

1. **Base de datos sin cifrar** (SQLite en claro en el sandbox). El bloqueo
   protege la interfaz; quien extraiga los archivos (root, respaldo sin
   cifrar) puede leer los movimientos. Desde v1.3 el respaldo en la nube ya
   no incluye la BD ni el PIN, pero eso no es cifrado.
2. **PIN corto por diseño** (4–6 dígitos), ahora con backoff (v1.3): el
   tecleo en pantalla ya no es ilimitado, pero un PIN débil sigue siendo débil.
3. La biometría **no está ligada a una llave criptográfica** (sin
   `CryptoObject` ni AndroidKeyStore): desbloquea la interfaz, no descifra
   datos. Es una cerradura de pantalla, no cifrado real.

---

## 5. Actualizador automático (v1.1)

1. Al abrir (tras desbloquear, máx. 1 vez al día) o con «Buscar
   actualización ahora» en Ajustes, consulta
   `GET https://api.github.com/repos/josue5793/control-gastos-diarios/releases/latest`
   (timeouts 10 s / 15 s).
2. Lee `tag_name`, notas (`body`, hasta 400 caracteres) y el primer asset `.apk`.
3. Compara la etiqueta con la versión instalada (`VersionUtil`: entiende
   `v1.10 > 1.9`). Sin novedad, en modo manual avisa «Ya tienes la última».
4. Descarga a la caché privada con progreso (timeouts 15 s / 30 s).
5. **Verificación antes de instalar**: APK válido, **mismo paquete**
   `com.josue.gastos`, **versionCode mayor** y **conjunto de firmas idéntico**
   al instalado. Si algo no coincide, no instala y explica por qué.
6. Instala con `PackageInstaller`; Android pide confirmación y, la primera
   vez, el permiso de instalar desde la app.

**Por qué el repo es público:** con repo privado, la API sin sesión responde
404 (comprobado en v1.1) y la app no puede descargar sola. Josué decidió
hacerlo público: se expone solo código, nunca datos.

**Límites:** depende de GitHub y de su límite sin autenticar (60 peticiones/
hora por IP); toma el **primer** asset `.apk` (una release = un APK, siempre);
sin checksum aparte (la garantía es la firma); sin reanudación ni segundo
plano; la barrera real contra retrocesos es el `versionCode` verificado.

---

## 6. Montos y fecha (v1.3)

- **Parseo en centavos `long`, sin `double`**: `150,50` = 15050 centavos
  (antes se volvía 15050 pesos), `1,500` = 150000, `150.50` = 15050,
  `$1,234.50` = 123450, `1.500,50` también se acepta.
- **Ambiguos rechazados con aviso**, nunca adivinados: `150.500`,
  `1,23,456`, `1.2.3`, `12,3456`, etc.
- **Formato con separador de miles** en toda la app: `$1,234.50`,
  `-$1,234.50`.
- **Fecha con DatePicker** (arranca en hoy o en la fecha existente al editar,
  campo no editable a mano) y **validación ISO estricta `AAAA-MM-DD`** real
  antes de guardar, con el motivo exacto si falla. Esto cerró el defecto
  funcional nº 1 del informe v1.2 (movimientos que desaparecían por fecha
  mal escrita).

---

## 7. Interfaz (v1.2) e icono (v1.4)

- **Inicio tipo tarjeta bancaria clara**: degradado celeste, balance del mes
  grande (rojo si negativo), ingresos/egresos del mes y balance de hoy;
  botones grandes **⬇ Egreso** (rojo) / **⬆ Ingreso** (verde) de 60dp con
  tipo preseleccionado; movimientos de hoy debajo.
- **Categorías con color**: círculo pastel con icono en cada fila, chips de
  color, barras y dona con el mismo color por categoría.
- **Análisis**: últimos 7 días, mes, **dona** dibujada con `Canvas`
  (`DonaView`, gris si no hay egresos) y barras proporcionales al máximo.
- **Tema claro** (`Material.Light.NoActionBar`, fondo `#F4F8FF`, acento
  `#2E6BC4`, texto `#16324F`). Sin tema oscuro ni personalización.
- **Sin animaciones** desde v1.2, por decisión de Josué.
- **Icono v1.4**: imagen de Josué (cuadrado azul, moneda dorada `$`) en
  legacy 48/72/96/144/192 px con esquinas transparentes y **adaptativo**
  API 26+ (fondo `#214E78` + moneda en zona segura, `roundIcon` incluido).
  Reproducible desde `app/icono-fuente.png.b64` +
  `herramientas/generar_icono.py` en cada compilación, sin binarios sueltos.

---

## 8. Compilación y publicación

`./compilar.sh` compila **sin Gradle** (JDK 17 + build-tools 34):

```
version.properties → manifiesto generado + Version.java + nombre del APK
→ generar_icono.py (PNG por densidad) → aapt2 compile/link → javac
→ tests (TestCalculos) → d8 (min-api 26) → zipalign
→ apksigner sign (llave en privado/) → apksigner verify + SHA-256
```

- **Versión única (v1.3)**: solo se edita `version.properties`; manifiesto,
  constantes y nombre del APK se sincronizan solos. Cerró el riesgo de
  versión duplicada a mano señalado en el informe v1.2.
- Publicación: push a `main` (código + README/PLAN/informe en la misma
  versión) y Release `vX.Y` Latest con un solo APK asset, desde Oficina.
- Sin CI: compilar, probar y publicar es manual (script + navegador).
- Comandos exactos en el README, sección «Compilar, firmar y verificar».

---

## 8.1 Novedades v1.5

- **Capturas**: `bloquear_capturas` en SharedPreferences `ajustes`, `false` por
  defecto; `aplicarCapturas()` añade/limpia `FLAG_SECURE` al crear la actividad
  y al cambiar el interruptor en Ajustes → Seguridad.
- **Contraste**: chips de categoría con fondo pastel (color mezclado 1:3 con
  blanco), texto oscuro `TEXTO` en negrita, borde del color de la categoría
  (3 dp + ✓ si está seleccionada); se repintan al tocar chip o cambiar el spinner.
- **Fecha**: visible `dd/mm/aa` (formulario e historial), hoy por defecto,
  selector `DatePickerDialog`; el campo guarda el ISO en su `tag` y SQLite/CSV
  siguen en `AAAA-MM-DD`. Conversión y validación puras en `Calculos`
  (`fechaVisible`, `fechaIsoDesdeVisible`, `fechaIsoValida`, con bisiestos).
- **Actualizaciones**: la tarjeta muestra «Novedades de esta versión» (constante
  `NOVEDADES`) además de versión instalada y última revisión (`dd/MM/yy HH:mm`).
- **LOGS**: `files/logs.txt` local (excluido del respaldo), tope ~100 KB con
  recorte de lo antiguo. Handler de errores no capturados (encadena el previo)
  + registro de errores clave capturados (guardar movimiento, biometría,
  buscar/descargar/verificar/instalar actualización) con fecha `dd/mm/aa`,
  hora, versión, contexto y stack trace. Ajustes → LOGS: Ver (seleccionable),
  Copiar (portapapeles), Enviar (share text/plain) y Borrar. Sin montos,
  notas ni PIN en el log.

## 8.2 Corrección v1.6 — tarjetas de categorías

La captura real de Josué en v1.5 mostró el defecto: 5 tarjetas por fila,
44 dp de alto e icono + nombre en una sola línea; en su teléfono cada
tarjeta quedaba de unos 54–64 dp de ancho y los nombres (Comida,
Transporte, Casa…) salían recortados vertical y horizontalmente.

Corrección en `MainActivity.formulario()` / `pintarChips()`:
- **3 columnas × 3 filas** (antes 5 + 4): en un teléfono de 360 dp cada
  tarjeta mide ~90 dp de ancho; en 411 dp, ~107 dp.
- **68 dp de alto** (antes 44), icono (con ✓ si está seleccionada) en la
  primera línea y **nombre completo en la segunda**, centrado, sin elipsis.
- Texto 13 sp en negrita con autoajuste uniforme 10–13 sp para pantallas
  estrechas o fuente del sistema grande; padding mínimo y sin alturas/
  anchos mínimos de `Button` que recorten.
- Descripción de accesibilidad por tarjeta (nombre + «seleccionada»).
- El formulario del diálogo va en `ScrollView`: las tarjetas más altas no
  empujan nota, fecha ni botones fuera de pantallas pequeñas.
- Sin cambios de datos, firma ni flujo: instala encima de v1.5.

## 8.3 v1.7 — Personalización, desplegables y ojo de saldo

- **Personalización** (nueva primera categoría de Configuración):
  interruptor «Mostrar saldo en la ventana principal» e interruptor
  «Al ocultar el saldo, ocultar también ingresos, egresos y hoy»
  (activado por defecto). Preferencias `saldo_visible` (defecto `true`) y
  `ocultar_detalle_saldo` (defecto `true`) en SharedPreferences `ajustes`.
- **Tarjetas desplegables**: `MainActivity.tarjetaDesplegable(clave, título,
  abiertaPorDefecto)` crea encabezado tocable con chevron ▸/▾ y cuerpo
  `VISIBLE/GONE` sin animación. Categorías: Personalización y Seguridad
  abiertas por defecto; Actualizaciones, LOGS y Datos cerradas. El estado
  se persiste por categoría (`ajustes_abierto_<clave>`).
- **Ojo en Inicio**: botón 👁️/🙈 junto a «Balance del mes» con descripción
  de accesibilidad; alterna `saldo_visible` y repinta. Oculto, el balance
  se muestra `$••••••` vía `Calculos.dineroVisible(centavos, visible)`
  (sin monto ni signo; con tests) y el detalle ingresos/egresos/hoy se
  enmascara igual si `ocultar_detalle_saldo` está activo. La lista de
  movimientos de hoy no cambia.
- Sin cambios de datos ni firma: instala encima de v1.6.

## 8.4 v1.8 — Categorías propias de ingresos

- **Listas separadas por tipo** en `Calculos`: `CATEGORIAS_EGRESO`
  (Comida, Transporte, Casa, Salud, Escuela, Trabajo, Otro) y
  `CATEGORIAS_INGRESO` (Sueldo, Ventas, Honorarios, Beca, Reembolso,
  Intereses, Renta, Capital inicial, Otro ingreso), sin solape entre
  ambas. Icono y color propios por categoría nueva.
- **Formulario**: al cambiar Egreso/Ingreso se reconstruyen selector y
  tarjetas de ese tipo (3 columnas, 68 dp); al guardar se valida que la
  categoría sea del tipo elegido. Editar arranca en el tipo y categoría
  (ya migrada) del movimiento.
- **Migración de datos existentes** (`MainActivity.migrarCategorias()`,
  al abrir, en transacción, idempotente): `Calculos.categoriaMigrada`
  conserva Sueldo/Ventas, Trabajo (ingreso) → Honorarios, Otro (ingreso)
  → Otro ingreso, y cualquier categoría del otro tipo o desconocida →
  Otro/Otro ingreso. Si la categoría cambia, la original se conserva en
  la nota («Antes: …», sin duplicar la marca). No se tocan montos,
  fechas ni tipos; mismo `gastos.db`, sin cambio de esquema.
- **Análisis compatible**: dona + barras de ingresos del mes por su
  categoría y de egresos por la suya (`seccionCategoriasMes`); agrupa
  por categoría migrada aunque quedara algún dato viejo. Historial y
  CSV sin cambio de formato.
- Sin cambio de firma: instala encima de v1.7 conservando datos.

## 8.5 v1.9 — Nueva carátula y temas de colores

- **Paletas** (`Temas.java`, lógica pura sin Android): 6 temas con
  primario, acento, fondo, superficie, texto, gris y borde — Azul dorado
  (defecto), Esmeralda, Coral vivo, Violeta, Turquesa y Rojo vino.
  `Temas.porClave(clave)` cae en Azul dorado si la clave guardada no existe.
- **Contraste AA por tests**: `Temas.contraste` implementa la razón WCAG;
  los tests exigen ≥ 4.5:1 en blanco/primario, blanco/acento,
  texto/fondo, texto/superficie, gris/fondo, gris/superficie,
  primario/superficie y acento/superficie para las 6 paletas.
- **Carátula**: tarjeta de balance con degradado diagonal primario→acento,
  texto blanco, chip de versión, balance a 42 sp y mini-tarjetas
  translúcidas de ingresos/egresos/hoy con autoajuste. Ojo de saldo intacto.
- **Aplicación global**: `MainActivity.cargarTema()` lee `tema` de
  SharedPreferences `ajustes` al abrir (también pantalla de bloqueo);
  fondo, tarjetas, encabezado, navegación (pestaña activa en primario con
  texto blanco), botón Registrar en acento y botones principales siguen
  la paleta. Ingreso verde / egreso rojo semánticos se conservan
  (oscurecidos a contraste AA sobre blanco).
- **Selector** en Configuración → Personalización: botones en degradado
  de cada paleta con ✓ en el elegido; al tocar, guarda `tema`, recarga la
  paleta y reconstruye la interfaz al instante, sin animación.
- Sin cambios de datos ni firma: instala encima de v1.8.

## 8.6 v2.0 — Visualización EER de SQLite

- **Acceso**: Configuración → Datos → «Ver diagrama EER de la BD».
- **Modelo puro** (`EsquemaBd.java`): entidades TIPO, CATEGORIA y
  MOVIMIENTO; relaciones 1:N tipo→categoría, tipo→movimiento y
  categoría→movimiento; campos físicos y descripción accesible.
- **Dibujo** (`MainActivity.EerView`, Canvas sin animaciones): cajas de
  entidades con campos, líneas punteadas 1:N y caja de
  `sqlite_sequence` como tabla interna de AUTOINCREMENT.
- **Solo lectura**: `sqlite_master` para tablas, `PRAGMA
  table_info(movimientos)` para verificar campos y `COUNT(*)` para el
  total. No lee ni muestra montos, notas ni fechas de filas.
- **Honestidad del modelo**: `movimientos` es la única tabla física de
  negocio; tipo/categoría son catálogos conceptuales en código,
  desnormalizados en `tipo INTEGER`/`categoria TEXT`, sin FK físicas.
  Preferencias (tema/PIN/saldo) viven en SharedPreferences, fuera de BD.
- Sin cambios de esquema ni firma: instala encima de v1.9.

## 8.7 v2.1 — Presupuestos, ahorro, recurrentes, CSV, PDF y categorías

- **Migración aditiva**: `crearTablas21()` crea con `IF NOT EXISTS`
  `presupuestos(categoria PK, limite)`,
  `recurrentes(id, tipo, monto, categoria, nota, frecuencia, proxima, activo)`,
  `categorias_personalizadas(nombre, tipo, icono, color, PK(nombre,tipo))`
  y `ahorros(id, mes, monto, nota, fecha)`. `movimientos` no se altera;
  la migración de categorías v1.8 ahora conserva las personalizadas.
- **Lógica pura** en `Funciones21.java`: porcentaje/nivel de alerta
  (80/100%), faltante/progreso de ahorro, siguiente fecha recurrente
  (semanal +7, quincenal +15, mensual con fin de mes), validación de
  nombre de categoría, filtro de historial y parser CSV con comillas
  (encabezado opcional, fecha ISO o dd/mm/aa, tipo texto o 0/1, errores
  por línea). Cubierta por tests.
- **Presupuestos**: límite mensual por categoría de egreso; barras en
  Análisis, tarjetas de alerta en Inicio y aviso al guardar un egreso
  que cruza 80/100%.
- **Ahorro**: meta en preferencias (`meta_ahorro_centavos`), apartados
  en `ahorros` por mes; progreso, faltante y balance tras apartado.
  Apartar no crea movimiento ni cambia el balance.
- **Recurrentes**: al abrir, `generarRecurrentesVencidos()` inserta en
  transacción cada ocurrencia vencida (tope 60 por recurrente) y avanza
  `proxima`. Sin servicio en segundo plano: si la app no se abre, se
  generan al abrirla.
- **Historial**: búsqueda por texto + filtros tipo/categoría en memoria
  sobre la lista completa (sin paginación todavía).
- **CSV**: importar agrega omitiendo duplicados exactos
  (fecha|tipo|monto|categoría|nota); restaurar reemplaza todo tras
  confirmación con conteo; ambos en transacción y creando categorías
  personalizadas desconocidas. Selector con `ACTION_OPEN_DOCUMENT`.
- **PDF mensual**: `PdfDocument` nativo, varias páginas, totales,
  ahorro, presupuestos, categorías y movimientos; guardado con
  `ACTION_CREATE_DOCUMENT` donde elija Josué (sin permisos nuevos).
- **Categorías personalizadas**: icono/color elegidos, visibles en
  registro/análisis/filtros/presupuestos; borrar solo si no está en uso.
- Misma firma y datos: instala encima de v2.0. Sin animaciones.


## 8.8 v2.2 — Perfil Google, menú Ahorro y saldo ajustado

- **Login Google sin dependencias**: selector de cuenta del sistema
  (`AccountManager.newChooseAccountIntent`, solo `com.google`) + token de
  perfil (`oauth2:…userinfo.profile …userinfo.email`, con pantalla de
  consentimiento si Google la pide) + `GET oauth2/v3/userinfo`. Sin Gradle,
  Kotlin, AndroidX ni Play Services empaquetado. El token **no se guarda**.
- **Solo mostrar**: nombre/correo en preferencias `ajustes` y foto en
  `files/perfil_google.jpg` (descargada solo de hosts `*.googleusercontent.com`
  / `*.google.com` por HTTPS, máx. 2 MB, validada como imagen). Foto y
  preferencias quedan **fuera del respaldo** (reglas `app/res/xml/`).
  Encabezado con foto circular + nombre al principio; Configuración →
  Cuenta Google para cambiar/cerrar sesión. Cerrar sesión borra perfil y
  foto, **nunca** movimientos. Sin sesión u offline la app funciona igual
  con el perfil cacheado; ningún dato financiero sale del teléfono.
- **Menú 🐷 Ahorro** propio en la navegación (6 pestañas, etiquetas 11 sp):
  meta/apartado y apartados del mes desde la tabla `ahorros`. La tarjeta
  salió de Inicio y Análisis.
- **Saldo ajustado**: principal 36 sp (antes 42) en una línea con
  autoajuste 22–36 sp; mini-datos 14 sp una línea; máscara compacta
  `$•••.••` (antes `$••••••`) para que mostrar/ocultar no cambie el
  tamaño ni parta líneas. Sigue sin revelar monto ni signo.
- Encabezado sin la leyenda «Tu dinero, claro cada día · <tema>».
- APK v2.2: 443,979 bytes, SHA-256 `0c183ee9dfb151531cfd4684a214c0b1ece720836a12a96b029efa6904cbeea0`, misma firma que v2.1
  (certificado idéntico), instala encima conservando `gastos.db`.
  Tests **198/198** (+11: máscara compacta y perfil Google puro en
  `PerfilGoogle.java`).

## 9. Tests y verificación

- `tests/TestCalculos.java`: **198/198** en v2.2 (187/187 en v2.1 (145/145 en v2.0; +42 de presupuestos/ahorro/recurrentes/categorías/filtro/CSV/mes; 131/131 en v1.9; +14
  del modelo EER: tabla/campos/PK, coincidencia PRAGMA, entidades,
  cardinalidades y descripción sin datos), ejecutados
  por `compilar.sh`. Cubren balance, formato con miles (positivo/negativo),
  parseo (`1,500`, `150,50`, `150.50`, `$1,234.50`, `-$1,234.50`) y rechazos
  ambiguos, escape CSV, comparación de versiones, PIN (validez, hash) y
  backoff (`Seguridad.esperaPinSegundos()`).
- Verificado sobre los APK v2.1 y v2.2 (y en su momento v1.0–v2.0): paquete, versionCode/Name (desde
  v1.1), firma válida y certificado idéntico; SHA-256 de la tabla §1.
- **No hay** tests de interfaz, base de datos, biometría ni actualizador:
  esas rutas solo se validan en el teléfono real.
- **Pendiente de prueba en campo (Josué)**: v2.2 encima de v2.1 (o vía
  actualizador): meta/apartado, presupuesto con alerta, recurrente
  vencido, búsqueda/filtros, importar CSV de prueba, PDF mensual y
  categoría personalizada.
  Hasta esa prueba
  «construida y publicada» no es «verificada en su teléfono».

---

## 10. Limitaciones conocidas (código v2.2)

### Funcionales
1. **Borrar sin confirmación ni deshacer**: un toque en «Borrar» elimina al instante.
2. Hay búsqueda/filtros (v2.1) pero sin paginación: el Historial carga
   **todos** los movimientos en memoria (con miles se volverá lento).
3. Sin cuentas múltiples (efectivo/tarjeta) ni adjuntos de recibos.
4. Exportar CSV sigue como texto compartido; importar/restaurar ya lee
   archivo real (v2.1).
5. Una categoría desconocida en BD que no sea personalizada se migra a
   Otro/Otro ingreso al abrir, conservando la original en la nota.
6. Recurrentes se generan al abrir la app, no en segundo plano; el PDF
   es texto simple sin gráficas.

### Técnicas
7. `MainActivity` monolítica (creció con v2.1): UI + BD + seguridad + actualizador.
8. Sin migraciones de BD versionadas ni índices (tablas v2.1 aditivas) (irrelevante al volumen actual).
9. Rotación recrea la actividad: con bloqueo activo exige re-autenticar y el
   formulario abierto se pierde.
10. Accesibilidad básica: varios iconos emoji sin descripción para lector
   de pantalla (las tarjetas de categoría sí la tienen desde v1.6).
11. Sin CI; publicación manual con disciplina de release (README).

### Seguridad (resumen de §4.4)
12. BD sin cifrar; PIN corto (con backoff desde v1.3); biometría sin llave
    criptográfica. Respaldo en la nube ya excluye BD y PIN (v1.3).

### Corregido desde el informe v1.2
- Fecha sin validar → DatePicker + validación ISO (v1.3).
- Parseo `150,50` → 15050 pesos → centavos sin ambigüedad (v1.3).
- Sin separador de miles → `$1,234.50` en toda la app (v1.3).
- PIN sin límite de intentos → backoff persistido (v1.3).
- `allowBackup` con BD incluida → reglas de exclusión explícitas (v1.3).
- Versión duplicada a mano → `version.properties` única (v1.3).
- Icono provisional una densidad → icono de Josué, todas + adaptativo (v1.4).
- Textos de categorías recortados (5 por fila) → tarjetas 3×3 de 68 dp
  con icono y nombre completos (v1.6, desde captura real en teléfono).

---

## 11. Recomendaciones priorizadas

**Corto plazo (cambios pequeños y seguros):**
1. Confirmación al borrar + «Deshacer» temporal.
2. Respaldo seguro y probado de la llave de firma fuera de este equipo.
3. Prueba en teléfono de cada release instalando encima, antes de darla por verificada.

**Mediano plazo:**
4. Exportar CSV como archivo adjunto real (hoy texto compartido).
5. Carga de historial por páginas si crece.
6. Cifrar la BD con llave en AndroidKeyStore desbloqueada por biometría
   (convierte el bloqueo en cifrado real; cambio mayor, planear con calma).
7. Dividir `MainActivity` (UI, datos, actualizador, bloqueo) y tests
   instrumentados mínimos antes de funciones grandes.

**Operación:**
8. Mantener la disciplina: una release = un APK, etiqueta `vX.Y` =
   versionName, versionCode creciente, README/PLAN/informe al día en el
   mismo push que el código.

---

## 12. Conclusión

De v1.0 a v1.6, Control Gastos Diarios creció de MVP local a app personal
completa sin perder su filosofía: 1,015 líneas de Java sin dependencias, datos
locales en centavos enteros, bloqueo huella/PIN con backoff, actualizador
que verifica paquete, versión y firma, visual claro sin animaciones e icono
propio. Las debilidades del informe v1.2 más importantes (fecha, montos,
PIN, respaldo, versión duplicada) se cerraron en v1.3; quedan conocidas y
acotadas el borrado sin confirmación, la BD sin cifrar y el monolito. La
siguiente validación real es la prueba de Josué en su teléfono con v1.6
instalada encima, revisando las tarjetas de categorías.

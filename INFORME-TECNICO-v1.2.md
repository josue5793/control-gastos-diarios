# Informe técnico — Control Gastos Diarios v1.2

**Fecha:** 1 de enero de 2027 · **Versión analizada:** 1.2 (versionCode 3) · **Paquete:** `com.josue.gastos`
**Repositorio:** https://github.com/josue5793/control-gastos-diarios (público, solo código)
**Release:** https://github.com/josue5793/control-gastos-diarios/releases/tag/v1.2 (Latest)

Este informe se elaboró leyendo el código fuente real de la v1.2, verificando el APK
publicado y re-ejecutando los tests. Lo que no se ha probado en el teléfono de Josué
se marca explícitamente como pendiente de prueba en campo.

---

## 1. Resumen ejecutivo

App Android nativa, mínima y local, para registrar ingresos y egresos diarios,
ver balance (hoy/mes), historial editable, análisis por categoría y exportar CSV.
Sin cuenta, sin servidor propio, sin analítica: los datos viven solo en el teléfono.
La única salida a red es el actualizador, que consulta GitHub Releases.

| Dato | Valor |
|---|---|
| APK v1.2 | `gastos-diarios-1.2.apk`, 33,274 bytes (~32.5 KB) |
| SHA-256 del APK | `f3a0b1d7dd8fea9ab849ccf7b83be1612760bd21091ea0872efd6cf53fcb4617` |
| Certificado de firma (SHA-256) | `32a21b695368d6498d36c571f9e1b3629cccee6edb468bc951abfba1b70bbb92` |
| Titular del certificado | CN=Josue Hernandez, O=Personal, C=MX (autofirmado) |
| Android mínimo / objetivo / compilación | API 26 (Android 8.0) / API 34 / API 34 |
| Lenguaje | Java 17, sin Kotlin, sin AndroidX, sin Gradle |
| Código propio | 546 líneas Java (4 clases) + 12 de tests |
| Permisos | 3: `INTERNET`, `REQUEST_INSTALL_PACKAGES`, `USE_BIOMETRIC` |
| Tests | 10/10 (re-ejecutados para este informe) |
| Animaciones | Ninguna (verificado: sin código de animación, por decisión de Josué) |

Historial: **v1.0** MVP (registro, balance, historial, análisis, CSV) →
**v1.1** configuración, bloqueo huella/PIN y actualizador automático →
**v1.2** rediseño visual (tarjeta bancaria clara, botones ingreso/egreso,
categorías con color, gráfica de dona, sin animaciones). Las tres comparten la
misma llave de firma: cada versión instala encima de la anterior conservando datos.

---

## 2. Arquitectura

### 2.1 Estructura del código

```
app/
  AndroidManifest.xml          paquete, versión, permisos, 1 actividad
  res/values/styles.xml        tema claro Material (sin ActionBar)
  res/mipmap-xxxhdpi/          icono launcher (única densidad, Android escala)
  src/com/josue/gastos/
    MainActivity.java  (478 líneas)  TODA la UI y la lógica de pantallas
    Calculos.java      ( 15 líneas)  dinero, parseo de monto, escape CSV
    Seguridad.java     ( 30 líneas)  PIN: validación, sal, hash
    VersionUtil.java   ( 23 líneas)  comparación de versiones del actualizador
tests/TestCalculos.java (12 líneas)  tests de lógica pura, sin framework
compilar.sh                          compilación y firma sin Gradle
privado/                             llave de firma (fuera del repo, en .gitignore)
```

### 2.2 Decisiones de arquitectura

- **Una sola Activity** (`MainActivity`, exportada como launcher). No hay
  fragments, navegación por librería ni pantallas separadas: un `ScrollView`
  central cuyo contenido se reconstruye por completo en cada cambio de pestaña
  (`mostrar()` → `inicio()` / `historial()` / `analisis()` / `ajustes()`),
  con barra de navegación inferior construida a mano (Inicio, Historial,
  ＋ Registrar, Análisis, Ajustes).
- **UI 100% programática**: no hay layouts XML. Cada vista se crea en Java con
  helpers propios (`texto()`, `boton()`, `tarjeta()`, `dp()`). Ventaja: cero
  dependencias y APK diminuto. Costo: `MainActivity` concentra UI, base de
  datos, bloqueo y actualizador en 478 líneas; es el primer candidato a
  dividir si la app crece.
- **Sin dependencias externas**: solo APIs del sistema Android y `org.json`
  (incluido en Android). Nada que actualizar por vulnerabilidades de terceros,
  nada que rompa por una librería abandonada.
- **Hilos**: red y descarga corren en `new Thread(...)` con retorno a UI vía
  `runOnUiThread`. No hay corrutinas, `WorkManager` ni servicios en segundo
  plano: el actualizador solo trabaja con la app abierta.
- **Estado en memoria**: banderas `desbloqueado`, `autenticando`,
  `omitirBloqueo`, `interfazCreada` gobiernan el ciclo bloqueo/desbloqueo.
  No se guarda estado de pantalla al rotar: la actividad se recrea y, si el
  bloqueo está activo, vuelve a pedir huella/PIN (comportamiento seguro,
  aunque puede resultar molesto al girar el teléfono).

### 2.3 Flujo de trabajo (UX)

```
Abrir app → (si bloqueo activo) huella/PIN → Inicio (tarjeta de balance)
  → ⬇ Egreso / ⬆ Ingreso (tipo preseleccionado) → monto → chip de categoría → Guardar
  → Historial (tocar fila = editar/borrar) · Análisis (7 días, mes, dona, barras)
  → Ajustes (seguridad, actualizaciones, datos/CSV, versión)
  → Salir de la app → se re-bloquea automáticamente
```

El registro rápido son 3 toques desde Inicio. El formulario es un diálogo
(`AlertDialog`) con tipo, monto, chips de categoría con color e icono,
spinner de categoría, nota y fecha editable.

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

Decisiones correctas a destacar:

- **El dinero se guarda en centavos enteros** (`long`), no en `double`:
  los balances nunca acumulan error de redondeo. El parseo de entrada sí usa
  `double` y redondea a centavos al guardar (`Math.round(d*100)`).
- **Fecha como texto ISO** `AAAA-MM-DD`: permite filtrar hoy
  (`fecha = ?`), mes (`substr(fecha,1,7) = ?`) y últimos 7 días
  (`fecha >= ?`) con comparaciones de texto simples y orden cronológico
  directo (`ORDER BY fecha DESC, id DESC`).
- Consultas parametrizadas (`?` + argumentos) en todas las lecturas:
  sin riesgo de inyección SQL desde la nota o la categoría.
- Totales calculados en memoria sumando la lista leída (`totales()`),
  suficiente para el volumen de una persona; no hay `SUM()` en SQL.

### 3.2 Preferencias (SharedPreferences `ajustes`)

| Clave | Tipo | Uso |
|---|---|---|
| `bloqueo` | boolean | bloqueo huella/PIN activado |
| `pin_sal` / `pin_hash` | String | sal aleatoria y hash del PIN (nunca el PIN) |
| `auto_actualizar` | boolean | buscar actualización al abrir (def. sí) |
| `ultimo_chequeo_ms` / `ultimo_chequeo` | long/String | última revisión (tope 1/día automática) |

### 3.3 Categorías

Nueve fijas en código, cada una con icono emoji y color propio usados en
historial, chips, barras y dona: Comida 🍔, Transporte 🚗, Casa 🏠, Salud 💊,
Escuela 🎓, Trabajo 💼, Ventas 🛒, Sueldo 💵, Otro 📌. No son editables por
el usuario en esta versión.

### 3.4 Exportación CSV

Botón CSV (cabecera y Ajustes): genera `fecha,tipo,categoria,nota,monto`
con escape de comillas en categoría/nota y lo comparte como texto
(`ACTION_SEND`, tipo `text/csv`) vía el selector de Android. No es un archivo
adjunto real: según la app destino puede llegar como texto pegado. No hay
importación ni restauración desde CSV.

### 3.5 Privacidad de datos

- Sin cuenta, sin servidor, sin analítica, sin publicidad, sin rastreadores.
- El repositorio público contiene solo código: ningún dato financiero sale
  del teléfono salvo el CSV que el usuario comparta manualmente y la
  consulta del actualizador a GitHub (que no envía datos del usuario, solo
  pide la última release con un `User-Agent` genérico de la app).

---

## 4. Seguridad

### 4.1 Bloqueo con huella / PIN (v1.1)

- **PIN propio de 4 a 6 dígitos**, obligatorio antes de poder activar el
  bloqueo. Nunca se guarda en claro: se guarda `SHA-256` con **sal aleatoria
  de 16 bytes** (`SecureRandom`) y **10,000 iteraciones** de estiramiento
  para encarecer la fuerza bruta. La comparación usa `MessageDigest.isEqual`
  (tiempo constante, no filtra por temporización).
- **Huella / credencial del equipo**: `BiometricPrompt` del sistema.
  En Android 11+ (API 30+) acepta biometría fuerte **o** el bloqueo del
  equipo (PIN/patrón/contraseña de Android); en API 28–29 solo biometría
  con botón «Usar PIN» (el de la app). En API 26–27 no hay prompt biométrico
  del sistema usable aquí: solo PIN de la app.
- **Re-bloqueo al salir**: `onStop()` marca la app como bloqueada y
  `onResume()` vuelve a mostrar la pantalla de bloqueo antes que cualquier
  dato. Excepciones controladas (`omitirBloqueo`) para no re-bloquear al
  volver del selector de CSV, del permiso de instalación o de la
  confirmación de actualización.
- **`FLAG_SECURE`** mientras el bloqueo está activo: bloquea capturas de
  pantalla y oculta el contenido en Recientes.
- La pantalla de bloqueo se muestra **antes** de construir la interfaz con
  datos; no hay balance visible tras el prompt.

### 4.2 Firma e instalación encima

- APK firmado con llave propia guardada **fuera del repo** (`privado/`,
  excluido por `.gitignore` junto con `build/` y los APK). El certificado
  es autofirmado (normal en Android para distribución directa).
- **Regla de oro cumplida**: 1.0, 1.1 y 1.2 comparten el mismo certificado
  (verificado por digest), así que cada actualización instala encima sin
  desinstalar y sin perder datos.
- Si la llave se perdiera, sería imposible publicar actualizaciones que
  instalen encima: habría que desinstalar (perdiendo datos sin CSV previo).
  La custodia/respaldo de `privado/` es el activo más crítico del proyecto.

### 4.3 Superficie de ataque

- Una sola actividad exportada (el launcher). Sin receptores, proveedores de
  contenido, deep links ni WebViews.
- Red solo hacia `api.github.com` y la URL de descarga del asset (HTTPS).
- Permisos mínimos y justificados: Internet (actualizador), instalar
  paquetes (actualizador), biometría (bloqueo). Sin contactos, ubicación,
  almacenamiento ni cámara.

### 4.4 Debilidades de seguridad conocidas

1. **La base de datos no está cifrada** (SQLite en claro dentro del sandbox
   de la app). El bloqueo huella/PIN protege la entrada por la interfaz,
   pero quien extraiga los archivos del teléfono (root, respaldo sin cifrar)
   puede leer los movimientos. `android:allowBackup="true"` permite además
   que el respaldo automático de Android incluya la BD y las preferencias.
2. **Sin límite de intentos de PIN**: se puede probar PIN tras PIN sin
   espera ni bloqueo temporal. Un PIN de 4 dígitos tiene solo 10,000
   combinaciones; el estiramiento del hash protege el archivo robado, no
   el tecleo en pantalla.
3. **PIN corto por diseño** (4–6 dígitos): cómodo, pero débil si el teléfono
   cae en manos ajenas con la app instalada.
4. La biometría **no está ligada a una llave criptográfica** (no hay
   `CryptoObject` ni AndroidKeyStore): desbloquea la interfaz, no descifra
   datos. Coherente con el punto 1: hoy es una cerradura de pantalla, no
   cifrado real.

---

## 5. Actualizador automático

### 5.1 Cómo funciona

1. Al abrir (tras desbloquear) y como máximo **1 vez al día**, o al tocar
   «Buscar actualización ahora» en Ajustes (sin tope), consulta
   `GET https://api.github.com/repos/josue5793/control-gastos-diarios/releases/latest`
   (timeouts: 10 s conexión / 15 s lectura).
2. Lee `tag_name`, notas (`body`, se muestran hasta 400 caracteres) y busca
   el primer asset terminado en `.apk`.
3. Compara la etiqueta con la versión instalada (`VersionUtil`: entiende
   `v1.10 > 1.9`, ignora sufijos). Si no hay nada nuevo, en modo manual
   avisa «Ya tienes la última versión».
4. Si hay versión nueva, ofrece **Descargar e instalar**. Descarga a la
   caché privada de la app (`gastos-actualizacion.apk`) con barra de
   progreso (timeouts 15 s / 30 s).
5. **Verificación antes de instalar** (`verificarApk`): el archivo debe ser
   un APK válido, del **mismo paquete** `com.josue.gastos`, con
   **versionCode mayor** que el instalado y con **conjunto de firmas
   idéntico** al de la app instalada (digest SHA-256 de cada certificado).
   Si algo no coincide, no instala y explica por qué.
6. Instala con `PackageInstaller` (sesión `MODE_FULL_INSTALL`). Android
   pide confirmación al usuario (`STATUS_PENDING_USER_ACTION`) y, la
   primera vez, el permiso de «instalar apps desde Gastos Diarios»
   (`REQUEST_INSTALL_PACKAGES` + pantalla del sistema). El resultado
   (éxito/error) se reporta en la propia app.

### 5.2 Por qué el repositorio es público

Con el repo privado, la API de GitHub sin sesión responde **404** (comprobado
en la v1.1) y la app no puede descargar sola. Josué decidió hacerlo público:
se expone solo el código fuente, nunca los datos. La app conserva el mensaje
de error específico para 404 por si el repo volviera a privado.

### 5.3 Límites del actualizador

- Depende de GitHub: sin internet, con GitHub caído o con el límite de la
  API sin autenticar (60 peticiones/hora por IP) la revisión falla con
  mensaje claro; la app sigue funcionando igual.
- Toma el **primer** asset `.apk` de la release: publicar dos APK en una
  release podría descargar el equivocado (la verificación de firma/paquete
  lo frenaría solo si no fuera de esta app).
- No verifica un checksum publicado aparte: la garantía de integridad es la
  firma del APK (suficiente: Android tampoco instalaría encima con otra firma).
- Sin reanudación de descarga ni actualización en segundo plano: si se corta
  la red, se reintenta desde cero tocando el botón.
- La comparación de «¿hay versión nueva?» usa la etiqueta de texto; la
  barrera real contra retrocesos es el `versionCode` en la verificación.

---

## 6. Interfaz v1.2 (visual, sin animaciones)

- **Inicio tipo tarjeta bancaria clara**: degradado celeste, «Balance del
  mes» grande (38sp, rojo si negativo), ingresos/egresos del mes y balance
  de hoy en una línea; debajo, botones grandes **⬇ Egreso** (rojo) /
  **⬆ Ingreso** (verde) de 60dp con tipo preseleccionado, y movimientos
  de hoy.
- **Categorías con color**: círculo pastel con icono en cada fila, chips de
  color en el formulario, barras y dona con el mismo color por categoría.
- **Análisis**: tarjetas de últimos 7 días y mes, **gráfica de dona**
  dibujada a mano con `Canvas` (`DonaView`, arcos proporcionales al gasto
  por categoría, gris si no hay egresos) y barras proporcionales al máximo.
- **Tema claro** (`Material.Light.NoActionBar`, fondo `#F4F8FF`, acento
  azul `#2E6BC4`, texto `#16324F`). Sin tema oscuro ni personalización.
- **Sin animaciones**: ni transiciones, ni entrada escalonada, ni
  interpolaciones; verificado en código. Decisión explícita de Josué.
- Formato de dinero simple: `$1234.50` (sin separador de miles), negativo
  `-$1.23`. Montos de 7+ cifras se leen peor; es una mejora visual pendiente.

---

## 7. Compilación y publicación

`./compilar.sh` compila **sin Gradle** con JDK 17 y build-tools 34:

```
aapt2 compile/link (recursos + manifiesto) → javac (Java 17)
→ d8 (DEX, min-api 26) → zip classes.dex → zipalign
→ apksigner sign (llave en privado/) → apksigner verify
```

- El icono launcher se genera con Python/PIL solo si falta (círculo azul,
  centro dorado, «$»): una sola densidad xxxhdpi; Android escala para el resto.
- La versión vive **duplicada** en tres sitios que deben coincidir a mano:
  `AndroidManifest.xml` (versionCode/Name), constantes `VERSION` /
  `VERSION_CODE` en `MainActivity` y el nombre del APK en `compilar.sh`.
  Un olvido aquí haría que el actualizador ofreciera o rechazara mal.
- Publicación: push a `main` + Release `vX.Y` marcada Latest con el APK como
  asset (desde Oficina/Chrome). README y PLAN se actualizan en cada versión.
- No hay CI: compilar, probar y publicar es manual (script + navegador).

---

## 8. Tests y verificación

- `tests/TestCalculos.java`: 10 aserciones de lógica pura sin framework —
  balance, formato de dinero (positivo/negativo), parseo de monto, escape
  CSV, comparación de versiones (`v1.2>1.1`, igualdad, `1.10>1.9`),
  validez de PIN y hash correcto/incorrecto. **Re-ejecutados para este
  informe: 10/10** (`TESTS_OK 10/10`).
- Verificado sobre el APK v1.2 publicado: paquete, versionCode 3,
  versionName 1.2, permisos, firma válida y certificado idéntico al de
  versiones anteriores; SHA-256 coincide con el anunciado.
- **No hay** tests de interfaz, de base de datos, del bloqueo biométrico ni
  del actualizador: esas rutas solo se validan en el teléfono real.
- **Pendiente de prueba en campo (Josué)**: actualizar encima de 1.1 (o vía
  actualizador ahora que el repo es público), tarjeta/botones/dona en
  pantalla, registro rápido de egreso e ingreso, huella/PIN tras actualizar.
  Hasta esa prueba, la v1.2 está «construida y publicada», no «verificada
  en su teléfono».

---

## 9. Limitaciones conocidas (código v1.2)

### Funcionales
1. **Fecha sin validar**: el campo fecha es texto libre; guardar
   `2027-13-40` o `ayer` crea un movimiento que no aparece en hoy/mes/7 días
   (solo en Historial) y descuadra el análisis. Es el defecto funcional
   más importante hoy.
2. **Borrar sin confirmación ni deshacer**: un toque en «Borrar» elimina
   el movimiento al instante.
3. Sin búsqueda, filtros por mes/categoría ni paginación: el Historial carga
   **todos** los movimientos siempre (con miles de registros, abrir la
   pestaña se volverá lento; cada fila es una tarjeta completa).
4. Categorías fijas, sin presupuestos, sin movimientos recurrentes, sin
   cuentas múltiples (efectivo/tarjeta), sin adjuntos/fotos de recibos.
5. CSV solo de salida y como texto compartido; sin importar/restaurar.
   Si se pierde el teléfono sin CSV reciente, se pierden los datos
   (mitigado solo por el respaldo automático de Android si está activo).
6. Monto: el parseo quita `$` y comas, así que `1,500` = 1500 pero
   `150,50` (coma decimal) se interpreta como 15050. Sin separador de
   miles al mostrar.
7. Una categoría desconocida en BD (p. ej. tras editar datos a mano) dejaría
   el spinner sin selección al editar ese movimiento.

### Técnicas
8. `MainActivity` monolítica (478 líneas): UI + BD + seguridad +
   actualizador. Funciona, pero cada función nueva aumenta el riesgo de
   tocar otra.
9. Sin migraciones de BD versionadas: cambiar la tabla en el futuro exige
   código de migración manual y cuidadoso para no perder datos al actualizar.
10. Sin índices en BD (irrelevante al volumen actual; relevante si crece).
11. Rotación de pantalla recrea la actividad y, con bloqueo activo, exige
    re-autenticar; el formulario abierto se pierde al rotar.
12. Accesibilidad básica: iconos emoji sin descripción para lector de
    pantalla, contraste de algunos colores de categoría sobre blanco justo,
    tamaños de texto fijos en sp (respetan el ajuste del sistema).

### Seguridad (resumen de §4.4)
13. BD sin cifrar + `allowBackup=true`; PIN sin límite de intentos;
    biometría sin llave criptográfica.

---

## 10. Recomendaciones priorizadas

**Corto plazo (v1.3 sugerida, cambios pequeños y seguros):**
1. Validar la fecha al guardar (formato y fecha real) y ofrecer selector
   de fecha del sistema en vez de texto libre.
2. Confirmación al borrar + «Deshacer» temporal.
3. Límite de intentos de PIN (espera creciente tras fallos).
4. Formato de dinero con separador de miles.
5. `allowBackup=false` o reglas de respaldo que excluyan la BD, decidiendo
   conscientemente entre comodidad de restauración y privacidad.

**Mediano plazo:**
6. Cifrar la BD con llave en AndroidKeyStore desbloqueada por biometría
   (convierte el bloqueo en cifrado real) — cambio mayor, planear con calma.
7. Importar/restaurar CSV y respaldo a archivo real (adjunto, no texto).
8. Filtros de historial por mes/categoría y carga por páginas.
9. Dividir `MainActivity` en clases (UI, datos, actualizador, bloqueo) y
   unificar la versión en un solo sitio del build.
10. Tests instrumentados mínimos (BD y formulario) antes de funciones grandes.

**Operación:**
11. Respaldo seguro y probado de la llave de firma (`privado/`) fuera de
    este equipo: sin ella no hay actualizaciones encima, nunca.
12. Mantener la disciplina de release: una release = un APK, etiqueta
    `vX.Y` = versionName, versionCode siempre creciente, README al día.

---

## 11. Conclusión

La v1.2 es una app pequeña, honesta y bien acotada: 546 líneas de Java sin
dependencias, datos locales en centavos enteros, bloqueo huella/PIN con PIN
hasheado con sal, actualizador que verifica paquete, versión y firma antes
de instalar, y un visual claro sin animaciones como pidió Josué. Sus
debilidades son conocidas y acotadas: fecha sin validar, borrado sin
confirmación, BD sin cifrar y un monolito que convendrá dividir si crece.
Nada de eso bloquea su uso diario; la siguiente validación real es la prueba
de Josué en su teléfono actualizando encima de la 1.1.

# Control Gastos Diarios
App Android simple (tema claro, iconos visuales) para registrar ingresos y egresos diarios, ver balance y analizar.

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
- ⚠️ **Limitación actual**: el repositorio es **privado**, y GitHub responde 404 a quien no tiene sesión, así que la app no puede descargar la actualización sola todavía. Para que funcione sin intervención: hacer público el repositorio (solo código, sin datos) o publicar el APK en un canal público. La app avisa este motivo en pantalla.
- Misma llave de firma que la 1.0: instala encima sin desinstalar y conserva los datos.

## Compilar
`./compilar.sh` (JDK 17 + Android build-tools 34 en ~/workspace/android-tools). La llave vive en `privado/` local, nunca en el repo.
Tests: `tests/TestCalculos.java` (10/10).

## v1.2 (1 ene 2027) — Visual
- 💳 Inicio tipo **tarjeta bancaria clara** con balance del mes grande, ingresos/egresos y balance de hoy.
- Botones grandes **⬇ Egreso / ⬆ Ingreso** en inicio: registro en 3 toques (tipo → monto → categoría/guardar).
- 🎨 **Categorías con color propio** en historial, chips del formulario, barras y gráfica.
- 📊 Análisis con **gráfica de dona** de egresos del mes + barras de colores por categoría.
- **Sin animaciones**, por decisión de Josué.
- Flujo: huella/PIN → balance → registro rápido → historial/análisis → ajustes.
- Repositorio público (solo código) para que el actualizador descargue solo.
- Misma llave de firma: instala encima de 1.0/1.1 conservando datos.

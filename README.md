# Control Gastos Diarios
App Android simple (tema claro, iconos visuales) para registrar ingresos y egresos diarios, ver balance y analizar.

## MVP 1.0 (1 ene 2027)
- Inicio: balance de hoy y del mes, ingresos/egresos, movimientos de hoy.
- Registrar: ingreso/egreso, monto, categoría con icono, nota y fecha.
- Historial: todos los movimientos, tocar para editar o borrar.
- Análisis: últimos 7 días, mes y egresos por categoría con barras.
- Datos locales (SQLite), sin cuenta ni servidor. Exportar CSV (botón CSV).
- APK firmada con llave propia (custodia fuera del repo); futuras versiones con la misma llave instalan encima.

## Compilar
`./compilar.sh` (JDK 17 + Android build-tools 34 en ~/workspace/android-tools). La llave vive en `privado/` local, nunca en el repo.
Tests: `tests/TestCalculos.java` (5/5).

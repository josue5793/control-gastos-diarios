# Plan — Control Gastos Diarios

Documento de propósito, decisiones y estado. El detalle técnico vive en
[INFORME-TECNICO.md](INFORME-TECNICO.md) y el historial por versión en
[README.md](README.md).

## Propósito y audiencia

Herramienta **personal** de Josué para registrar ingresos y egresos diarios,
ver el balance (hoy/mes) y analizar gastos por categoría. No es una app
comercial ni está pensada para alumnos o terceros: se juzga por utilidad
diaria, no por estándares de tienda.

## Filosofía (lo que se dejó fuera a propósito)

- **Cero nube de datos, cero servidor propio**: los movimientos viven solo
  en el teléfono (SQLite local). Sin analítica ni publicidad. Excepción
  v2.2: sesión de Google opcional solo para nombre/foto de perfil.
- **Cero complejidad innecesaria**: sin Gradle, sin Kotlin, sin AndroidX,
  sin dependencias externas; Java 17 y APIs del sistema.
- **Sin animaciones** (decisión de Josué, v1.2): visual claro y directo.
- La red es el actualizador contra GitHub Releases y el perfil de Google
  al iniciar sesión; por eso el repo es
  **público** (solo código, nunca datos: con repo privado GitHub responde
  404 sin sesión y la app no puede descargar sola).

## Prioridad de diseño

Cuando hay conflicto, manda en este orden:

1. **Velocidad de captura**: registrar en 3 toques desde Inicio
   (⬇ Egreso / ⬆ Ingreso → monto → categoría/guardar).
2. **Simplicidad**: código pequeño y entendible, aunque `MainActivity`
   concentre pantallas, datos, bloqueo y actualizador.
3. **Seguridad práctica**: bloqueo huella/PIN con hash con sal, backoff de
   intentos, re-bloqueo al salir, respaldo sin datos. Todavía **no** cifrado
   total de la base de datos (ver riesgos).

## Flujo de trabajo

```
Abrir app → (si bloqueo activo) huella/PIN → Inicio (tarjeta de balance)
  → ⬇ Egreso / ⬆ Ingreso (tipo preseleccionado) → monto → categoría → Guardar
  → Historial (tocar fila = editar/borrar) · Análisis (7 días, mes, dona, barras)
  → Ajustes (seguridad, actualizaciones, datos/CSV, versión)
  → Salir de la app → se re-bloquea automáticamente
```

## Estado por versión (1 ene 2027)

| Versión | Estado | Contenido |
|---|---|---|
| v1.0 | Publicada (Release Latest en su momento) | MVP: registro, balance hoy/mes, historial editable, análisis, exportar CSV, datos locales |
| v1.1 | Publicada | Configuración, bloqueo huella/PIN, actualizador automático; repo hecho público para el actualizador |
| v1.2 | Publicada | Visual: tarjeta bancaria clara, botones ingreso/egreso, categorías con color, dona/barras, sin animaciones |
| v1.3 | Publicada | Montos sin ambigüedad (`150,50`), separador de miles, selector de fecha + validación ISO, backoff de PIN, respaldo sin datos, versión única (`version.properties`) |
| v1.4 | Publicada; prueba en teléfono pendiente | Icono de Josué (moneda dorada `$` sobre azul) en todas las densidades + adaptativo |
| v1.5 | Publicada; captura en teléfono confirmó textos de categorías recortados | Capturas permitidas por defecto (bloqueo opcional en Ajustes), contraste de categorías, fecha visible dd/mm/aa con hoy por defecto (ISO interno), novedades en Actualizaciones, LOGS ver/copiar/enviar |
| v1.6 | Publicada; prueba en teléfono pendiente | Tarjetas de categorías en 3 columnas × 3 filas, 68 dp, icono y nombre completos en dos líneas, autoajuste de texto y formulario desplazable |

| v1.7 | Publicada; prueba en teléfono pendiente | Zona Personalización en Configuración, opciones en tarjetas desplegables categorizadas (estado recordado) y ojo mostrar/ocultar saldo principal persistente |

| v1.8 | Publicada; prueba en teléfono pendiente | Categorías propias de ingresos (Sueldo, Ventas, Honorarios, Beca, Reembolso, Intereses, Renta, Capital inicial, Otro ingreso) separadas de egresos, migración automática idempotente de datos existentes y análisis de ingresos por categoría |

| v1.9 | Publicada; prueba en teléfono pendiente | Nueva carátula profesional elegante con colores vivos (degradado primario→acento) y 6 temas/paletas en Personalización, persistentes, aplicación inmediata y contraste AA verificado por tests, sin animaciones |

| v2.0 | Publicada; prueba en teléfono pendiente | Visualización EER de SQLite dentro de la app (Configuración → Datos), solo lectura: entidades TIPO/CATEGORIA/MOVIMIENTO, relaciones 1:N, campos físicos y aclaración de que tipo/categoría son catálogos conceptuales sin FK físicas; sin mostrar montos ni notas |

| v2.1 | Publicada como [Release Latest](https://github.com/josue5793/control-gastos-diarios/releases/tag/v2.1); prueba en teléfono pendiente | Presupuestos por categoría con alerta 80/100%, meta de ahorro mensual con apartado/progreso/faltante, recurrentes semanales/quincenales/mensuales automáticos al abrir, búsqueda y filtros en Historial, importar (sin duplicar) y restaurar (reemplaza, con confirmación) CSV, resumen mensual PDF y categorías personalizadas con icono/color; tablas aditivas sin tocar `movimientos` |

| v2.2 | Publicada como [Release Latest](https://github.com/josue5793/control-gastos-diarios/releases/tag/v2.2); prueba en teléfono pendiente | Perfil Google opcional (nombre/foto al principio, cacheado offline, sin subir datos), menú aparte 🐷 Ahorro con apartados del mes, saldo 36 sp/máscara compacta sin disparidad al mostrar/ocultar y encabezado sin leyenda |

Todas comparten la **misma llave de firma**: cada versión instala encima de
la anterior conservando `gastos.db`. Nunca publicar una actualización firmada
con una llave distinta ni pedir desinstalar para actualizar.

## Decisiones tomadas

- **Dinero en centavos enteros** (`long`), nunca flotante, para que los
  balances no acumulen error de redondeo.
- **Fecha ISO `AAAA-MM-DD`** con selector (DatePicker) y validación antes de
  guardar (v1.3): nada de texto libre que haga desaparecer movimientos.
- **Montos ambiguos se rechazan con aviso**, nunca se adivinan (v1.3).
- **Categorías por tipo** (v1.8 base + v2.1 personalizadas): egresos
  Comida, Transporte, Casa, Salud, Escuela, Trabajo, Otro; ingresos
  Sueldo, Ventas, Honorarios, Beca, Reembolso, Intereses, Renta, Capital
  inicial, Otro ingreso; más las personalizadas de Josué con icono/color.
  La migración de datos conserva las personalizadas y no borra una en uso.
- **Temas de colores** (v1.9): 6 paletas vivas en Personalización
  (Azul dorado por defecto, Esmeralda, Coral vivo, Violeta, Turquesa,
  Rojo vino), persistentes y aplicadas al instante; toda paleta nueva
  debe pasar contraste AA ≥ 4.5:1 en tests antes de publicarse.
- **EER honesto y solo lectura** (v2.0): el diagrama distingue tabla
  física (`movimientos`) de entidades conceptuales (tipo/categoría en
  código) y no inventa FK que SQLite no impone; solo metadatos y conteo,
  nunca montos/notas.
- **CSV completo** (v2.1): exportar, importar sin duplicar y restaurar
  reemplazando todo con confirmación; mismo formato en los tres sentidos.
- **Presupuestos y ahorro** (v2.1): alerta al 80/100% por categoría;
  meta mensual con apartado en tabla propia (no altera el balance).
  Desde v2.2 el ahorro vive en su propio menú 🐷, fuera de Inicio.
- **Perfil Google** (v2.2): identidad solo para mostrar (nombre/foto),
  cacheada en el teléfono y fuera del respaldo; nunca sincroniza datos
  ni es requisito para usar la app offline.
- **Recurrentes** (v2.1): se generan al abrir la app los vencidos, en
  transacción y avanzando la próxima fecha; sin servicio en segundo plano.
- **Versión única** en `version.properties`; `compilar.sh` sincroniza
  manifiesto, constantes y nombre del APK, corre tests y verifica firma.
- **Repo público = solo código**: sin `privado/`, sin keystores, sin APKs,
  sin datos ni capturas con movimientos.

## Riesgos asumidos e innegociables

- **Aceptable**: perder el historial si se pierde el teléfono sin un CSV
  exportado reciente (es local por diseño; el respaldo en la nube excluye
  `gastos.db` a propósito, v1.3).
- **Aceptable por ahora**: base de datos sin cifrar; el bloqueo huella/PIN
  protege la interfaz, no una extracción de archivos.
- **Innegociable**: perder la **llave de firma** (`privado/`, fuera del repo):
  sin ella no hay actualizaciones encima, nunca. Requiere respaldo seguro y
  probado fuera de este equipo.
- **Innegociable**: exponer movimientos en el repo público o en una release.

## Ciclo de vida

Producto personal estable con mejoras puntuales; también laboratorio de
Android nativo ligero. Deuda técnica interna aceptable mientras se mantengan
tres cosas: **registro rápido, actualización encima y no perder datos al
actualizar**. Cada fase se cierra documentada (README/PLAN/informe en la
misma versión que el código) y con Release Latest de un solo APK.

## Pendientes y candidatas (sin construir hasta que Josué lo pida)

1. Prueba en teléfono de v2.2: login Google con nombre/foto, reapertura
   offline, menú Ahorro y ojo de saldo sin disparidad de fuente.
2. Confirmación al borrar + «Deshacer» temporal.
3. Carga de historial por páginas si crece mucho.
5. Cifrado de la BD con llave en AndroidKeyStore desbloqueada por biometría
   (cambio mayor: planear con calma).
6. Dividir `MainActivity` si la app crece; tests instrumentados mínimos.
7. Respaldo probado de la llave de firma fuera de este equipo.

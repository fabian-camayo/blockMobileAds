# 03 · Specs funcionales por módulo

> Trazabilidad: REGLAS §3, §6, §8, §10, §11.
> Convenciones de UI comunes (heredadas de GarageApp): tema oscuro fijo `Theme.Shield`, fondo `shield_bg #0E1116`, superficie `shield_surface #161B22`, acento `shield_primary #5EC8B8`; semáforo `shield_ok` (activo), `shield_warn` (atención), `shield_bad` (inactivo/error); tarjetas `Widget.Shield.Card`; iconos Material Symbols Rounded; Snackbar abajo; confirmación para acciones destructivas; todo texto en `strings.xml` es/en.

---

## M1 · Escudo (pantalla principal)

**Flujo.** Abrir app → `ShieldActivity`. Barra superior: título «Escudo», subtítulo con el estado; botones `bar_chart` (estadísticas) y `list` (listas).

**Contenido, de arriba abajo.**

1. **Tarjeta maestra.** Icono de escudo grande (verde activo / gris pausado), texto «Protegido» / «Pausado», `MaterialSwitch` «Activar escudo». Debajo, «N dominios en la lista».
2. **Aviso de DNS privado** (solo si está en modo estricto): tarjeta ámbar «El DNS privado está en modo estricto (host). Cámbialo a Automático para que el filtro DNS funcione.» con botón «Abrir ajustes de red».
3. **Servicios.** Dos filas:
   - «Filtro DNS (VPN local)»: chip «Activo» / «Inactivo»; botón «Permitir» si nunca se dio el consentimiento (`VpnService.prepare != null`); botón «Ajustes VPN» abre `Settings.ACTION_VPN_SETTINGS` (para siempre activa).
   - «Filtro en pantalla (Accesibilidad)»: chip «Activo» / «Inactivo»; botón «Activar» abre `Settings.ACTION_ACCESSIBILITY_SETTINGS` tras un diálogo que explica qué lee el servicio.
   - Si `POST_NOTIFICATIONS` no está concedido, fila «Notificación del escudo» con botón «Permitir».
4. **Plataformas.** Cuatro filas (icono, nombre, «N hoy», `MaterialSwitch`).
5. **Hoy.** Métrica grande con los bloqueos de hoy y total; tocar abre estadísticas.
6. Pie: texto del límite técnico (REGLAS §1).

| Estado | Qué se ve |
|---|---|
| Loading | `LinearProgressIndicator` bajo la barra. |
| Success | Lo descrito. |
| Error | Snackbar «No se pudo leer el estado» + reintentar. |

**Casos borde.** El usuario cancela el diálogo VPN → el interruptor vuelve a apagado y Snackbar «Sin permiso VPN el filtro DNS no puede activarse». Otra VPN activa: Android la desconecta al aceptar; el texto del diálogo del sistema lo indica. Pausar con la accesibilidad activa: el servicio sigue habilitado en ajustes pero no actúa (se muestra «En pausa»).

```gherkin
Escenario: Activar el escudo por primera vez
  Dado que nunca acepté el permiso VPN
  Cuando enciendo "Activar escudo"
  Entonces veo el diálogo del sistema de conexión VPN
  Y al aceptarlo el estado cambia a "Protegido" y el filtro DNS a "Activo"

Escenario: Cancelar el permiso VPN
  Cuando enciendo "Activar escudo" y cancelo el diálogo del sistema
  Entonces el interruptor queda apagado
  Y veo "Sin permiso VPN el filtro DNS no puede activarse"

Escenario: Apagar una plataforma con el escudo activo
  Dado el escudo activo
  Cuando apago "YouTube"
  Entonces la VPN recarga la lista sin desconectarse
  Y el filtro en pantalla deja de actuar en YouTube
```

---

## M2 · Estadísticas

**Contenido.** Dos métricas (Hoy, Total). Lista de las cinco agrupaciones (YouTube, Instagram, Facebook, TikTok, Otros) con hoy / total y una línea «Anuncios DNS · Rastreadores · En pantalla». Nota: «El filtro DNS atribuye cada bloqueo a la lista que contiene el dominio». Menú ⋮ → «Reiniciar estadísticas» con confirmación.

| Estado | Qué se ve |
|---|---|
| Empty | Total 0: «Aún no hay bloqueos. Activa el escudo y usa tus apps.» |

```gherkin
Escenario: Reiniciar
  Dado 120 bloqueos totales
  Cuando elijo "Reiniciar estadísticas" y confirmo
  Entonces hoy y total muestran 0
```

---

## M3 · Listas personalizadas

**Contenido.** Pestañas «Bloquear» / «Permitir» (`TabLayout`). Lista de dominios con fecha y botón eliminar. FAB `add` → diálogo con campo «Dominio» (acepta `https://x.com/ruta`, lo normaliza). Menú ⋮ → «Importar archivo (hosts)» abre el selector de documentos del sistema (`OpenDocument`, `text/*`) e importa en la pestaña activa.

**Validación.** Dominio vacío o inválido → error en el campo «Escribe un dominio válido, por ejemplo ads.ejemplo.com». Mismo dominio en la otra lista → se mueve a la lista activa (Snackbar «tracker.example.com en la lista Permitir»).

**Efecto.** Tras guardar, borrar o importar se envía `ACTION_RELOAD` a la VPN si está activa.

```gherkin
Escenario: Añadir con URL
  Cuando añado "https://Tracker.Example.com/pixel?id=1" en "Bloquear"
  Entonces la lista muestra "tracker.example.com"

Escenario: Importar hosts
  Dado un archivo con "0.0.0.0 a.com", "# comentario", "b.com", "localhost", "no válido"
  Cuando lo importo en "Bloquear"
  Entonces veo "2 dominios añadidos, 2 descartados"
```

---

## M4 · Servicio VPN (`ShieldVpnService`)

- `onStartCommand` con `ACTION_START`: establece la interfaz, publica una notificación persistente (canal «Escudo», importancia baja) con acción «Pausar» y construye la lista en `io()`. No es servicio en primer plano: el sistema mantiene enlazado el `VpnService` mientras la VPN está activa.
  - `addAddress(10.111.222.1, 32)`, `addDnsServer(10.111.222.2)`, `addRoute(10.111.222.2, 32)`, `addDisallowedApplication(propia)`, `setBlocking(false)` (el lector usa `Os.poll` con una tubería para poder detenerse), `setMtu(1500)`, `setSession("Escudo")`, `setMetered(false)`, `setUnderlyingNetworks(null)` (sigue a la red por defecto).
- `ACTION_RELOAD`: reconstruye y publica la lista sin cerrar el TUN.
- `ACTION_STOP` / acción «Pausar» de la notificación / `onRevoke`: vuelca contadores, cierra el TUN, guarda escudo pausado, quita la notificación, `stopSelf`.
- Declarado con `android.net.VpnService` y `supports_always_on`. Si el sistema lo arranca por «VPN siempre activa» (intent sin acción), se comporta como `ACTION_START` y guarda el escudo como activo.

## M5 · Servicio de accesibilidad (`ShieldAccessibilityService`)

- `accessibility_service_config.xml`: `packageNames` de `PlatformCatalog`, eventos `typeWindowStateChanged|typeWindowContentChanged|typeViewScrolled`, `canRetrieveWindowContent=true`, `canPerformGestures=true`, `flagReportViewIds` (único flag: el botón «Omitir» se reconoce por su id), `notificationTimeout=200`.
- Por cada evento: plataforma por paquete, limitador, aplanado, decisión, acción, estadística.
- `SWIPE`: gesto de 250 ms del 75 % al 25 % de la altura de pantalla, centrado.
- No guarda texto, no lo registra en el log y no lo envía.

```gherkin
Escenario: Omitir anuncio en YouTube
  Dado el escudo activo y YouTube encendido
  Cuando aparece un nodo clicable con texto "Omitir anuncio"
  Entonces el servicio lo pulsa
  Y se suma 1 a "En pantalla" de YouTube

Escenario: Palabra dentro de una frase
  Cuando aparece un nodo con texto "Mi publicidad favorita"
  Entonces no se realiza ninguna acción
```

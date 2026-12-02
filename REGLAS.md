# Reglas de desarrollo — Escudo

Aplicación Android nativa, en Java, que bloquea anuncios y rastreadores en YouTube, Instagram, Facebook y TikTok sin root. Estas reglas fijan el alcance, la plataforma y la forma de construirla. Si una decisión no está aquí, se elige la opción más simple que cumpla lo descrito y no se añade nada más.

## 1. Qué es la app

El nombre visible es **Escudo**. Combina dos mecanismos que corren en el propio teléfono:

1. **Filtro DNS local** con `VpnService`. La app crea una interfaz TUN que solo recibe el tráfico DNS del sistema. Cada consulta se compara contra listas locales de dominios de anuncios y telemetría; si coincide, se responde `NXDOMAIN` sin salir del teléfono. Si no coincide, la consulta se reenvía tal cual al servidor DNS de la red activa (el del operador o el router), no a un servidor de la app ni de terceros.
2. **Filtro de interfaz** con `AccessibilityService`. Lee los textos visibles de las cuatro apps objetivo y, cuando aparece un rótulo de contenido patrocinado («Publicidad», «Patrocinado», «Sponsored»…) o un botón «Omitir anuncio», desplaza el feed al siguiente elemento o pulsa el botón.

No hay cuenta, no hay servidor propio, no hay analítica y ningún dato sale del teléfono por un mecanismo de la app.

### Límite técnico declarado

YouTube, Instagram, Facebook y TikTok sirven parte de sus anuncios desde los mismos dominios que el contenido y con *certificate pinning*. Un filtro DNS no puede separarlos sin romper la app. Por eso:

- El filtro DNS bloquea **telemetría, SDK de anuncios y redes publicitarias** (`doubleclick.net`, `googlesyndication.com`, `an.facebook.com`, `ads.tiktok.com`, Pangle…).
- Los anuncios **dentro del feed** y los **pre-roll de YouTube** se tratan con el filtro de interfaz (desplazar u omitir), no se descargan menos.
- La app no descifra HTTPS, no instala certificados y no hace MITM.

La interfaz y el README lo explican con estas mismas palabras; no se promete un bloqueo total.

### Instalación

Un solo APK con los dos filtros. La protección mejorada contra fraude de Play Protect bloquea las apps instaladas desde fuentes de internet (navegador, mensajería, gestor de archivos) que declaran `BIND_ACCESSIBILITY_SERVICE`. Escudo lo declara abiertamente para el filtro en pantalla, así que se instala por USB con `adb install`, a lo que esa protección no se aplica. No se oculta, ofusca ni carga en tiempo de ejecución ningún componente para esquivar ese control.

## 2. Plataforma elegida

| Decisión | Valor | Motivo |
|---|---|---|
| Mínimo | Android 13, `minSdk 33` | Igual que el proyecto base: permiso de notificaciones separado; `ConnectivityManager` con `LinkProperties.isPrivateDnsActive()`. |
| Compilación | Android 16, `compileSdk 36` | Plataforma más alta instalada. |
| Destino | Android 16, `targetSdk 36` | Requisito de Google Play desde el 31/08/2026. |
| Idioma | Java 17 | Igual que el proyecto base. |
| Dispositivos | Teléfono, vertical | Sin tablet, reloj, TV ni Auto. |

## 3. Alcance

- Interruptor maestro «Activar / Pausar escudo». Activar pide el consentimiento VPN del sistema la primera vez y arranca el servicio; pausar lo detiene.
- Estado del servicio VPN y del servicio de accesibilidad, con acceso directo a la pantalla del sistema correspondiente.
- Aviso si el DNS privado del sistema está en modo estricto (en ese modo el sistema no usa el DNS de la VPN y el filtro DNS no actúa).
- Interruptor por plataforma: YouTube, Instagram, Facebook, TikTok. Apagar una plataforma quita su lista del filtro DNS y desactiva el filtro de interfaz en su app.
- Estadísticas locales: bloqueos de hoy y totales, desglosados por plataforma y por tipo (anuncio DNS, rastreador DNS, anuncio en pantalla). Se pueden reiniciar con confirmación.
- Listas personalizadas: lista negra (bloquear) y lista blanca (permitir siempre) de dominios. Añadir, borrar e importar un archivo en formato *hosts* o un dominio por línea.

## 4. Fuera de alcance

No se implementa, no se deja preparado y no se añade una dependencia «por si luego»:

- Root, módulos Xposed/LSPosed, parches de APK o versiones modificadas de las apps.
- Descifrado de HTTPS, proxy MITM, instalación de certificados de usuario.
- Túnel completo de todo el tráfico, cortafuegos por app, VPN remota.
- Descarga automática de listas desde internet. Las listas viajan en el APK y el usuario puede importar un archivo local.
- Cuentas, nube, sincronización, analítica, informes de fallos propios.
- Kotlin, NDK, Flutter, React Native, Capacitor.

## 5. Stack permitido

- Un módulo Gradle `:app`.
- AndroidX: AppCompat, Material 3, Activity, RecyclerView, ConstraintLayout, Lifecycle (`ViewModel` y `LiveData`).
- Room, con entidades y DAO en Java.
- `VpnService`, `AccessibilityService`, `NotificationManager`, `ConnectivityManager` del SDK.
- `ExecutorService` propios. Sin RxJava, sin corrutinas y sin framework de inyección.
- Pruebas unitarias JUnit en la JVM, sin emulador.

Identificador: `com.blockmobileads.col`. Nombre visible en español e inglés: `Escudo`.

## Idioma de la interfaz

Español (por defecto, `res/values`) e inglés (`res/values-en`), con las mismas claves. Ninguna frase visible se escribe en Java ni en un layout. El manifiesto declara `android:localeConfig` con `es` y `en`. Los nombres de paquetes, clases, métodos y columnas están en inglés.

## Arquitectura

Hexagonal, igual que el proyecto base. El dominio y los casos de uso no importan Android, Room ni el SDK de red.

```
com.blockmobileads.col
  domain/
    model/        Platform, BlockKind, RuleType, CustomRule, BlockDecision, ScreenNode, ScreenAction…
    rules/        HostsParser, DomainNames, DomainMatcher, SponsoredLabelPolicy, PlatformCatalog
    port/         puertos de salida
  application/    casos de uso
  adapter/
    persistence/  Room
    vpn/          ShieldVpnService, paquetes IPv4/UDP/DNS, reenvío
    accessibility/ShieldAccessibilityService
    ui/           actividades, ViewModel, listas
```

Dependencias: `domain` no depende de nadie; `application` solo de `domain`; `adapter` de ambos. El ensamblado es manual en `AppGraph`, creado desde `ShieldApplication`.

Puertos de salida, los únicos interfaces del dominio:

- `CustomRuleRepository` persiste y consulta la lista negra y blanca del usuario.
- `StatsRepository` suma y consulta contadores diarios por plataforma y tipo.
- `BuiltInListSource` entrega las líneas de las listas incluidas en el APK por plataforma.
- `PreferencesStore` guarda los interruptores.
- `TimeSource` da la fecha actual, para que el test fije «hoy».

Casos de uso (una clase cada uno): `BuildBlocklistUseCase`, `EvaluateDnsQueryUseCase`, `RecordBlocksUseCase`, `ComputeStatsUseCase`, `ResetStatsUseCase`, `SaveCustomRuleUseCase`, `DeleteCustomRuleUseCase`, `ImportHostsUseCase`, `ShieldSettingsUseCase`, `EvaluateScreenUseCase`.

El análisis y la construcción de paquetes IPv4/UDP/DNS son Java puro en `adapter/vpn` y tienen pruebas JVM. El servicio de accesibilidad aplana el árbol de nodos a una lista de `ScreenNode` y delega la decisión a `EvaluateScreenUseCase`; solo ejecuta la acción.

## SOLID, patrones y código limpio

Se aplican las mismas reglas del proyecto base: una clase, un motivo de cambio; puertos pequeños; repositorio como puerto; traductor entre fila Room y modelo; `AppGraph` como única raíz de composición; `LiveData` solo en la UI. Sin código muerto, sin `catch` vacío, sin bloques comentados. Los números (tiempos de espera, límites de nodos, intervalos de volcado) viven en `domain/rules/ShieldLimits`.

## Pruebas unitarias

Cubren como mínimo:

- `HostsParser`: formato *hosts* (`0.0.0.0 dominio`, `127.0.0.1 dominio`), un dominio por línea, comentarios `#`, líneas vacías, `localhost` descartado, mayúsculas normalizadas, comodines `*.` y `||dominio^` aceptados.
- `DomainNames`: validación (etiquetas 1–63, total ≤ 253, al menos un punto, solo `a-z0-9-_`, TLD no numérico), normalización (minúsculas, sin punto final, sin esquema ni ruta).
- `DomainMatcher`: coincide el dominio y cualquier subdominio; no coincide un sufijo parcial (`notdoubleclick.net`); la lista blanca gana siempre.
- `BuildBlocklistUseCase`: una plataforma apagada no aporta su lista; la lista general siempre entra; las reglas del usuario entran con plataforma `OTHER`.
- `EvaluateDnsQueryUseCase`: con escudo pausado todo pasa.
- `RecordBlocksUseCase` / `ComputeStatsUseCase`: suma por día, plataforma y tipo; hoy frente a total.
- `SaveCustomRuleUseCase`: dominio inválido da error de validación; duplicado actualiza el tipo; se guarda normalizado.
- `ImportHostsUseCase`: cuenta añadidos y descartados.
- `SponsoredLabelPolicy` / `EvaluateScreenUseCase`: botón omitir → pulsar; rótulo patrocinado → desplazar el contenedor desplazable más cercano; texto que solo contiene la palabra dentro de una frase no dispara; plataforma apagada → nada.
- `DnsMessage` e `Ipv4UdpPacket`: lectura del nombre consultado, respuesta `NXDOMAIN` con el mismo id y pregunta, paquete de respuesta con direcciones y puertos invertidos y suma de verificación IPv4 válida.

`./gradlew test` tiene que pasar antes de dar la versión por buena.

## 6. Estructura de pantallas

- `ShieldActivity` (lanzador): interruptor maestro, estado de VPN y accesibilidad, aviso de DNS privado, interruptores por plataforma, resumen de hoy.
- `StatsActivity`: hoy y total, desglose por plataforma y tipo, reiniciar.
- `RulesActivity`: listas negra y blanca, añadir, borrar, importar.

## 7. Datos

| Tabla | Columnas |
|---|---|
| `custom_rules` | `domain TEXT PK`, `type TEXT` (`block`/`allow`), `created_at TEXT` ISO-8601 |
| `daily_stats` | `day TEXT` (`yyyy-MM-dd`), `platform TEXT`, `kind TEXT`, `count INTEGER`; PK (`day`, `platform`, `kind`) |

No hay más tablas. Los interruptores van en `SharedPreferences` (`shield_prefs`).

Valores: `platform` ∈ `youtube`, `instagram`, `facebook`, `tiktok`, `other`. `kind` ∈ `dns_ad`, `dns_tracker`, `screen_ad`.

## 8. Reglas de dominio

- Coincidencia por sufijo de etiqueta completa: `ads.tiktok.com` bloquea `x.ads.tiktok.com`, no `myads.tiktok.com`.
- Prioridad: escudo pausado → permitir; lista blanca del usuario → permitir; lista negra del usuario → bloquear (`other`, `dns_ad`); listas incluidas de plataformas encendidas → bloquear con su plataforma y tipo; lista general → bloquear (`other`, tipo de la entrada).
- Respuesta a un dominio bloqueado: `NXDOMAIN`, mismo id y pregunta, `RA=1`, sin respuestas.
- Reenvío: al primer servidor DNS de la red subyacente (no VPN) con internet; socket protegido con `VpnService.protect`; espera máxima 5 s; si falla, se prueba el siguiente; si no hay ninguno, la consulta se descarta (la app consultante reintenta).
- Estadísticas: los contadores se acumulan en memoria y se vuelcan a Room cada 10 s y al detener el servicio.
- Filtro de interfaz: se procesa como mucho un evento cada 400 ms por app; se recorren como mucho 600 nodos; tras una acción se ignora ese mismo rótulo 2 s. Un rótulo dispara solo si el texto completo del nodo (minúsculas, sin «·» ni espacios repetidos) coincide con una etiqueta, nunca por contener la palabra.

## 9. Permisos y privacidad

El manifiesto declara solo:

- `INTERNET`: reenviar las consultas DNS permitidas al resolutor de la red.
- `ACCESS_NETWORK_STATE`: conocer los servidores DNS de la red subyacente y detectar el DNS privado en modo estricto.
- `POST_NOTIFICATIONS`: notificación persistente del escudo con la acción «Pausar».

No se usa servicio en primer plano: mientras la VPN está establecida el sistema mantiene enlazado el `VpnService` con prioridad de primer plano.
- `BIND_VPN_SERVICE` y `BIND_ACCESSIBILITY_SERVICE`, como permisos de protección de los servicios.

No pide almacenamiento, ubicación, contactos, `QUERY_ALL_PACKAGES` ni lectura de SMS. El servicio de accesibilidad se limita por `packageNames` a las cinco apps objetivo, no guarda ni envía el texto que lee y lo declara en su descripción. Sin copia de seguridad en la nube (`data_extraction_rules`).

## 10. Interfaz

Misma estética del proyecto base: tema oscuro fijo Material 3, paleta carbón/grafito con acento verde azulado, tarjetas con contorno, borde a borde, atrás predictivo, vertical, área táctil ≥ 48 dp, iconos *Material Symbols Rounded* como vector drawables, avisos en Snackbar, confirmación en acciones destructivas.

## 11. Comprobación mínima

En un dispositivo Android 13 y otro 16:

- Activar el escudo, aceptar el diálogo VPN y ver la llave en la barra de estado y la notificación.
- Con el escudo activo, `adb shell nslookup doubleclick.net` (o abrir `http://doubleclick.net` en el navegador) falla; `google.com` resuelve.
- Apagar YouTube y comprobar que `doubleclick.net` sigue bloqueado (lista general) pero las estadísticas no suman a YouTube.
- Añadir `example.com` a la lista negra con el escudo activo: deja de resolver sin reiniciar. Añadirlo a la blanca: vuelve a resolver.
- Activar la accesibilidad, abrir Instagram y ver que el feed salta una publicación con «Publicidad»; abrir YouTube con un anuncio saltable y ver que se pulsa «Omitir».
- Las estadísticas de hoy suben; al cambiar de día «hoy» empieza en cero y el total se conserva.
- Pausar el escudo: la VPN se cierra y el filtro de interfaz deja de actuar.
- Con DNS privado en modo estricto aparece el aviso.

## Regla de mantenimiento

Revisar este documento antes de publicar si aparece: descarga de listas por red, un servidor DNS propio o de terceros, descifrado de tráfico, analítica, un permiso sensible nuevo o cualquier envío de datos fuera del teléfono.

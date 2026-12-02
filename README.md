# Escudo (Android nativo)

Aplicación Android nativa (Java 17) que bloquea anuncios y rastreadores en **YouTube, Instagram, Facebook y TikTok** sin root. Todo ocurre en el teléfono: no hay cuenta, servidor propio ni analítica.

## Cómo funciona

| Capa | Mecanismo | Qué bloquea |
|---|---|---|
| Filtro DNS | `VpnService` local que **solo enruta la IP de un DNS virtual** (`10.111.222.2`). Cada consulta se compara con listas locales; si coincide se responde `NXDOMAIN`, si no se reenvía al DNS de la red activa (router u operador). | Telemetría, SDK de anuncios y redes publicitarias: `doubleclick.net`, `googlesyndication.com`, `an.facebook.com`, `ads.tiktok.com`, Pangle, AppLovin, etc. |
| Filtro en pantalla | `AccessibilityService` limitado a las apps objetivo. Lee los textos visibles y, si ve un rótulo exacto («Publicidad», «Patrocinado», «Sponsored», «Omitir anuncio»…), pulsa el botón o desplaza el feed. | Publicaciones patrocinadas del feed, Reels y TikTok; botón «Omitir» de YouTube. |

### Límite técnico

Estas apps sirven parte de sus anuncios desde los mismos dominios que el contenido y usan *certificate pinning*. Sin root ni MITM no se pueden separar por DNS sin romper la app. Por eso los anuncios del feed y los pre-roll de YouTube se **omiten o se pasan en pantalla**; no se dejan de descargar. Escudo no descifra tráfico ni instala certificados.

Tampoco filtra cuando:

- el **DNS privado** del sistema está en modo estricto (la app lo detecta y avisa), o
- una app o un navegador usa su propio **DNS sobre HTTPS** (p. ej. Chrome con «DNS seguro» explícito).

## Stack

Mismo stack y estructura que `GarageApp`:

- **Lenguaje:** Java 17, un solo módulo `:app`
- **SDK:** `minSdk 33`, `compileSdk 36`, `targetSdk 36`; AGP 8.13.0; Gradle 8.14.3 (wrapper)
- **UI:** Material Components 3, tema oscuro fijo, vertical, borde a borde
- **Persistencia:** Room (listas del usuario y contadores diarios) + `SharedPreferences` (interruptores)
- **Arquitectura:** hexagonal: `domain` (modelo, reglas y puertos), `application` (casos de uso), `adapter` (Room, VPN, accesibilidad, UI)
- **Concurrencia:** `ExecutorService` propios + `LiveData`, sin framework de DI (`AppGraph`)

```
app/src/main/java/com/blockmobileads/col/
├── domain/
│   ├── model/        # Platform, BlockKind, Blocklist, ScreenNode, ScreenAction…
│   ├── rules/        # HostsParser, DomainNames, DomainMatcher, SponsoredLabelPolicy, PlatformCatalog, ShieldLimits
│   └── port/         # CustomRuleRepository, StatsRepository, BuiltInListSource, PreferencesStore, TimeSource
├── application/      # BuildBlocklist, EvaluateDnsQuery, EvaluateScreen, RecordBlocks, ComputeStats…
└── adapter/
    ├── persistence/  # Room
    ├── vpn/          # ShieldVpnService, DnsPacketLoop, UpstreamResolver, Ipv4UdpPacket, DnsMessage
    ├── accessibility/# ShieldAccessibilityService, NodeFlattener
    └── ui/           # ShieldActivity, StatsActivity, RulesActivity y sus ViewModel
app/src/main/assets/blocklists/   # youtube · instagram · facebook · tiktok · general (formato hosts)
```

Las reglas del proyecto están en [`REGLAS.md`](REGLAS.md) y las especificaciones en [`docs/specs/`](docs/specs/).

## Listas

- Las listas incluidas están en `app/src/main/assets/blocklists/*.txt`, en formato *hosts* o con un dominio por línea. La directiva `# kind: ad` / `# kind: tracker` fija el tipo de las líneas siguientes.
- Son conservadoras a propósito: no incluyen `googlevideo.com`, `youtubei.googleapis.com`, `i.instagram.com`, `graph.facebook.com`, `fbcdn.net` ni los CDN de TikTok, porque bloquearlos rompería las apps.
- Desde la app (pantalla **Listas**) se añaden dominios a la lista negra o blanca, o se importa un archivo *hosts* local. La lista blanca gana siempre.

## Compilar y probar

Todo compila **sin conexión** con las dependencias ya presentes en la caché de Gradle:

```bash
./gradlew --offline assembleDebug
```

```bash
./gradlew --offline testDebugUnitTest
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

### Firma local de pruebas

`debug` y `release` se firman con una clave propia (`release-test.jks`, alias `escudo-test`) en lugar del `debug.keystore` genérico. La clave y su contraseña (`keystore.properties`) están en la raíz del proyecto y en `.gitignore`. Sin `keystore.properties` la compilación vuelve a la firma de depuración. Para regenerarla con el `keytool` del JDK:

```bash
keytool -genkeypair -keystore release-test.jks -storetype PKCS12 -alias escudo-test -keyalg RSA -keysize 3072 -validity 10000
```

y escribe `storeFile`, `storePassword`, `keyAlias` y `keyPassword` en `keystore.properties`.

```bash
./gradlew --offline assembleRelease
```

El APK firmado queda en `app/build/outputs/apk/release/app-release.apk`.

## Instalar en el teléfono

Escudo usa un servicio de **accesibilidad** para el filtro en pantalla. Por eso Play Protect bloquea su instalación desde el navegador, WhatsApp o el gestor de archivos con el mensaje *«Esta app puede solicitar acceso a datos sensibles…»*: es la protección mejorada contra fraude, que se aplica a toda app con accesibilidad instalada desde internet. Esa protección **no** se aplica a la instalación por USB con `adb`, que es la forma de instalarla.

### 1. Activar la depuración USB (solo la primera vez)

1. *Ajustes › Acerca del teléfono*: toca 7 veces **Número de compilación** hasta ver «Ya eres desarrollador».
2. *Ajustes › Sistema › Opciones de desarrollador*: activa **Depuración USB**.

### 2. Conectar el teléfono

Conéctalo al PC con un cable USB de datos, desbloquéalo y acepta **¿Permitir depuración USB?** (marca «Permitir siempre desde este equipo»). Comprueba que aparece:

```bash
adb devices
```

Debe salir una línea terminada en `device`. Si dice `unauthorized`, desbloquea el teléfono y acepta el aviso. Si no sale nada, prueba con otro cable o puerto.

Sin cable (Android 11+): en *Opciones de desarrollador › Depuración inalámbrica › Vincular con código* obtienes una IP, un puerto y un código. Ejecuta `adb pair IP:PUERTO`, escribe el código y después `adb connect IP:PUERTO_DE_CONEXIÓN`.

### 3. Compilar e instalar

```bash
./gradlew --offline assembleDebug
```

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Si Play Protect muestra un aviso durante la instalación, pulsa **Más detalles › Instalar de todos modos**. Si `adb` responde `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, ya hay una versión con otra firma: desinstálala con `adb uninstall com.blockmobileads.col` y repite.

### 4. Primer uso

1. Abre **Escudo** y enciende **Activar escudo**. Acepta el diálogo de conexión VPN del sistema. Aparece una llave en la barra de estado.
2. Pulsa **Permitir** en «Notificación del escudo» para ver el estado y la acción Pausar.
3. Filtro en pantalla (Android 13+): primero *Ajustes › Apps › Escudo › ⋮ › Permitir ajustes restringidos*. Luego, en la app, pulsa **Activar** en «Filtro en pantalla» y habilita *Escudo · filtro en pantalla* en Accesibilidad.
4. Opcional: *Ajustes › Red › VPN › Escudo ›* **VPN siempre activa**, para que arranque sola tras reiniciar.

### Comprobar que bloquea

Con el escudo activo y el teléfono conectado:

```bash
adb shell ping -c1 doubleclick.net
```

Debe responder `unknown host`, mientras que `adb shell ping -c1 google.com` resuelve. La pantalla **Estadísticas** suma el bloqueo a los pocos segundos.

## Privacidad y distribución

- Permisos: `INTERNET` (reenviar las consultas permitidas al DNS de la red), `ACCESS_NETWORK_STATE` (conocer ese DNS y detectar el DNS privado estricto) y `POST_NOTIFICATIONS`. Los servicios VPN y de accesibilidad están protegidos con `BIND_VPN_SERVICE` y `BIND_ACCESSIBILITY_SERVICE`.
- Las estadísticas son contadores agregados por día, plataforma y tipo; no se guarda qué dominio se bloqueó ni el texto de la pantalla.
- Bloquear anuncios de otras apps choca con la política de Google Play («interferir con otras apps») y el uso de la API de accesibilidad requiere una declaración aparte. La distribución prevista es por APK o F-Droid.

# 01 · Arquitectura y estructura

> Trazabilidad: REGLAS › Arquitectura, §5, §6, §8.

## 1. Restricciones de plataforma

| Ítem | Valor |
|---|---|
| Lenguaje | Java 17, cero archivos Kotlin |
| SDK | `minSdk 33`, `compileSdk 36`, `targetSdk 36` |
| Módulos | Solo `:app` |
| Dependencias | Las mismas versiones que `GarageApp/app/build.gradle` (AppCompat 1.7.0, Material 1.12.0, Activity 1.9.3, Core 1.13.1, RecyclerView 1.3.2, ConstraintLayout 2.2.0, Lifecycle 2.8.7, Room 2.6.1, JUnit 4.13.2) |
| Compilación | `./gradlew --offline assembleDebug testDebugUnitTest` con la caché local |

## 2. Árbol de directorios

```
blockMobileAds/
├── REGLAS.md
├── README.md
├── build.gradle · settings.gradle · gradle.properties · gradlew · gradle/wrapper/
├── docs/specs/00…05
└── app/
    ├── build.gradle
    ├── schemas/                      esquema Room exportado
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── assets/blocklists/    youtube.txt · instagram.txt · facebook.txt · tiktok.txt · general.txt
        │   ├── java/com/blockmobileads/col/
        │   │   ├── domain/
        │   │   │   ├── model/        Platform · BlockKind · RuleType · CustomRule · BlockDecision
        │   │   │   │                 BlocklistEntry · Blocklist · PlatformStats · StatsSummary
        │   │   │   │                 ScreenNode · ScreenAction · ShieldSettings
        │   │   │   │                 ValidationError · ValidationException · ImportResult
        │   │   │   ├── rules/        ShieldLimits · DomainNames · HostsParser · DomainMatcher
        │   │   │   │                 SponsoredLabelPolicy · PlatformCatalog
        │   │   │   └── port/         CustomRuleRepository · StatsRepository · BuiltInListSource
        │   │   │                     PreferencesStore · TimeSource
        │   │   ├── application/      BuildBlocklistUseCase · EvaluateDnsQueryUseCase · RecordBlocksUseCase
        │   │   │                     ComputeStatsUseCase · ResetStatsUseCase · SaveCustomRuleUseCase
        │   │   │                     DeleteCustomRuleUseCase · ImportHostsUseCase · ShieldSettingsUseCase
        │   │   │                     EvaluateScreenUseCase
        │   │   └── adapter/
        │   │       ├── AppGraph · PreferencesStoreAdapter · SystemTimeSource · AssetListSource
        │   │       ├── persistence/  ShieldDatabase · entity/ · dao/ · RoomCustomRuleRepository · RoomStatsRepository
        │   │       ├── vpn/          ShieldVpnService · DnsPacketLoop · UpstreamResolver · BlockCounter
        │   │       │                 Ipv4UdpPacket · DnsMessage · VpnNotifications · ShieldControl
        │   │       ├── accessibility/ShieldAccessibilityService · NodeFlattener · AccessibilityStatus
        │   │       └── ui/           ShieldApplication · BaseActivity · UiState · ShieldActivity · ShieldViewModel
        │   │                         StatsActivity · StatsViewModel · RulesActivity · RulesViewModel · RuleAdapter
        │   │                         PlatformLabels · Formats
        │   └── res/                  values · values-en · layout · drawable · xml (accessibility_service_config…)
        └── test/java/com/blockmobileads/col/
            ├── domain/ · application/ · adapter/vpn/ · fakes/
```

## 3. Flujo de una consulta DNS

```
App X ──DNS UDP──▶ 10.111.222.2:53 (TUN)
                     │
          DnsPacketLoop (hilo lector)
                     │ Ipv4UdpPacket.parse → DnsMessage.questionName
                     ▼
     EvaluateDnsQueryUseCase.evaluate(host)  ← Blocklist en memoria (volatile)
          │BLOCK                         │ALLOW
          ▼                              ▼
  DnsMessage.nxdomain(query)   pool de reenvío (6 hilos)
  BlockCounter.add(...)          UpstreamResolver: DatagramSocket protegido
          │                      → DNS de la red subyacente (timeout 5 s)
          ▼                              │
  Ipv4UdpPacket.reply(...) ◀────────────┘
          │
   escritura sincronizada en el TUN ──▶ App X
```

- `Blocklist` se reconstruye con `BuildBlocklistUseCase` al arrancar y al recibir `ACTION_RELOAD` (cambio de interruptor o de reglas). Se publica en un campo `volatile`; el hilo lector nunca espera a Room.
- `BlockCounter` acumula en `ConcurrentHashMap` y un `ScheduledExecutorService` llama a `RecordBlocksUseCase` cada 10 s.

## 4. Flujo de un evento de accesibilidad

```
AccessibilityEvent (paquete ∈ PlatformCatalog)
   │ limitador 400 ms por paquete
   ▼
NodeFlattener: getRootInActiveWindow → lista ScreenNode (≤ 600, BFS, índice del padre)
   ▼
EvaluateScreenUseCase.evaluate(platform, nodes, nowMillis) → ScreenAction
   │ NONE · CLICK(i) · SCROLL(i) · SWIPE
   ▼
Servicio: performAction(ACTION_CLICK / ACTION_SCROLL_FORWARD) o dispatchGesture (deslizar hacia arriba)
   ▼
RecordBlocksUseCase(platform, SCREEN_AD, 1)
```

## 5. Hilos

| Hilo | Dueño | Trabajo |
|---|---|---|
| main | Android | UI, ciclo de vida de servicios, eventos de accesibilidad (la decisión es O(nodos), sin E/S) |
| `AppGraph.io()` (2 hilos) | `AppGraph` | Room, lectura de assets, construcción de la lista |
| lector TUN | `DnsPacketLoop` | `Os.poll` sobre el TUN y una tubería de parada; `Os.read` no bloqueante |
| reenvío (6 hilos) | `DnsPacketLoop` | sockets UDP hacia el DNS de la red |
| volcado (1 hilo) | `BlockCounter` | escritura periódica de estadísticas |

## 6. Comunicación UI ↔ servicios

- `ShieldControl` (adaptador) arranca, detiene y recarga el servicio VPN con `Intent` explícitos y expone `ShieldVpnService.isRunning()` como `LiveData` estático.
- El estado de la accesibilidad se lee de `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` (`AccessibilityStatus`).
- El servicio de accesibilidad lee `ShieldSettingsUseCase` en cada evento (preferencias en memoria de `SharedPreferences`, sin E/S en disco tras la primera carga).

## 7. Errores

- Fallo al establecer la VPN (`Builder.establish()` devuelve `null` porque se revocó el permiso): el servicio se detiene, guarda el escudo como pausado y la UI muestra «Permiso VPN revocado».
- Otra VPN toma el control (`onRevoke`): igual que el anterior.
- Error de lectura del TUN: se cierra el bucle y se detiene el servicio; no se reintenta en bucle.
- Error de reenvío: se registra en el log de depuración y se descarta la consulta.

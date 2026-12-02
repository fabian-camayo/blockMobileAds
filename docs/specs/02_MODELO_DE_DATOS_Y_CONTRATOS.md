# 02 · Modelo de datos y contratos

> Trazabilidad: REGLAS › Arquitectura, §7, §8.

## 1. Modelo de dominio

| Tipo | Forma | Notas |
|---|---|---|
| `Platform` | enum `YOUTUBE`, `INSTAGRAM`, `FACEBOOK`, `TIKTOK`, `OTHER`; `value()` en minúsculas; `fromValue(String)` → `OTHER` si no se reconoce | `OTHER` agrupa la lista general y las reglas del usuario. |
| `BlockKind` | enum `DNS_AD`, `DNS_TRACKER`, `SCREEN_AD`; `value()` `dns_ad`… | |
| `RuleType` | enum `BLOCK`, `ALLOW` | |
| `CustomRule` | `domain`, `type`, `createdAt` (ISO-8601) | |
| `BlocklistEntry` | `platform`, `kind` | Valor del índice de dominios. |
| `Blocklist` | `DomainMatcher blocked` (dominio → `BlocklistEntry`), `DomainMatcher allowed`, `size()` | Inmutable tras construirse. |
| `BlockDecision` | `blocked`, `platform`, `kind`; `ALLOW` constante | |
| `ShieldSettings` | `enabled`, `Set<Platform> platforms` encendidas | |
| `StatsSummary` | `today`, `total`, `Map<Platform, PlatformStats>` | |
| `PlatformStats` | `today`, `total`, `Map<BlockKind,Long> todayByKind`, `Map<BlockKind,Long> totalByKind` | |
| `ScreenNode` | `parent` (índice, −1 raíz), `text`, `description`, `viewId`, `clickable`, `scrollable` | Copia plana de un `AccessibilityNodeInfo`. |
| `ScreenAction` | `type` (`NONE`, `CLICK`, `SCROLL`, `SWIPE`), `nodeIndex`, `labelKey` | `labelKey` evita repetir sobre el mismo rótulo. |
| `ImportResult` | `added`, `skipped` | |
| `ValidationError` | `field`, `code` | `code` ∈ `domain_invalid`. |
| `ValidationException` | lista de `ValidationError` | |

## 2. Reglas puras (`domain/rules`)

```java
final class ShieldLimits {
    String VPN_ADDRESS = "10.111.222.1";
    String VPN_DNS = "10.111.222.2";
    int UPSTREAM_TIMEOUT_MS = 5000;
    int FORWARD_THREADS = 6;
    int STATS_FLUSH_SECONDS = 10;
    long SCREEN_EVENT_THROTTLE_MS = 400;
    int SCREEN_MAX_NODES = 600;
    long SCREEN_REPEAT_GUARD_MS = 2000;
    int MAX_DOMAIN_LENGTH = 253;
    int MAX_LABEL_LENGTH = 63;
}

final class DomainNames {
    static String normalize(String raw);   // trim, minúsculas, quita esquema, ruta, puerto, "*.", "||", "^", punto final
    static boolean isValid(String domain); // tras normalizar
}

final class HostsParser {
    static List<String> parse(Iterable<String> lines); // dominios válidos y normalizados, sin duplicados, en orden
}

final class DomainMatcher<T> {
    void put(String domain, T value);
    T match(String host);  // recorre host, padre, abuelo… hasta el TLD; null si no hay
    int size();
}

final class PlatformCatalog {
    static Platform platformForPackage(String packageName); // null si no es objetivo
    static Set<String> targetPackages();
}
// youtube: com.google.android.youtube
// instagram: com.instagram.android
// facebook: com.facebook.katana, com.facebook.lite
// tiktok: com.zhiliaoapp.musically, com.ss.android.ugc.trill

final class SponsoredLabelPolicy {
    static boolean isSkipLabel(Platform p, ScreenNode n);      // "Omitir", "Omitir anuncio(s)", "Saltar anuncio", "Skip", "Skip ad(s)"…; viewId *skip_ad*
    static boolean isSponsoredLabel(Platform p, ScreenNode n); // "Publicidad", "Patrocinado", "Promocionado", "Sponsored", "Promoted", "Anuncio", "Ad" (solo TikTok/YouTube)
}
```

## 3. Puertos

```java
interface CustomRuleRepository {
    List<CustomRule> loadAll();
    List<CustomRule> loadByType(RuleType type);
    void save(CustomRule rule);       // upsert por dominio
    void delete(String domain);
}

interface StatsRepository {
    void add(String day, Platform platform, BlockKind kind, long amount); // suma, crea si no existe
    List<StatRow> loadAll();          // StatRow: day, platform, kind, count
    void clear();
}

interface BuiltInListSource {
    List<String> lines(String listName); // "youtube", "instagram", "facebook", "tiktok", "general"
}

interface PreferencesStore {
    String get(String key, String def);
    void put(String key, String value);
}

interface TimeSource {
    String today();     // yyyy-MM-dd en la zona del dispositivo
    String nowIso();
}
```

## 4. Casos de uso

| Caso de uso | Firma | Contrato |
|---|---|---|
| `BuildBlocklistUseCase` | `Blocklist build()` | Lee ajustes, listas incluidas de plataformas encendidas, lista general, reglas del usuario. Cada lista incluida tiene secciones `# kind: ad` / `# kind: tracker`; por defecto `ad`. |
| `EvaluateDnsQueryUseCase` | `BlockDecision evaluate(Blocklist list, boolean enabled, String host)` | Orden de REGLAS §8. Normaliza `host`. |
| `RecordBlocksUseCase` | `void record(Map<Platform, Map<BlockKind, Long>> counts)` / `void record(Platform, BlockKind, long)` | Suma al día de `TimeSource.today()`. Ignora cantidades ≤ 0. |
| `ComputeStatsUseCase` | `StatsSummary compute()` | Hoy = filas con `day == today`. Siempre trae las 5 plataformas, con ceros. |
| `ResetStatsUseCase` | `void reset()` | Borra todas las filas. |
| `SaveCustomRuleUseCase` | `CustomRule save(String rawDomain, RuleType type)` | Normaliza; inválido → `ValidationException(domain, domain_invalid)`; upsert. |
| `DeleteCustomRuleUseCase` | `void delete(String domain)` | |
| `ImportHostsUseCase` | `ImportResult importLines(List<String> lines, RuleType type)` | Usa `HostsParser`; `skipped` = líneas no vacías ni comentario que no dieron dominio + duplicados ya existentes con el mismo tipo. |
| `ShieldSettingsUseCase` | `ShieldSettings load()`, `void setEnabled(boolean)`, `void setPlatformEnabled(Platform, boolean)` | Claves `shield_enabled`, `platform_<value>`; por defecto escudo apagado y las 4 plataformas encendidas. |
| `EvaluateScreenUseCase` | `ScreenAction evaluate(Platform, List<ScreenNode>, long nowMillis)` | Con escudo pausado o plataforma apagada → `NONE`. Prioridad: omitir > patrocinado. Botón omitir: el propio nodo o el ancestro clicable más cercano. Patrocinado: el ancestro desplazable más cercano → `SCROLL`; si no hay → `SWIPE` (feeds a pantalla completa). Mismo `labelKey` dentro de 2 s → `NONE`. |

## 5. Persistencia Room

```java
@Entity(tableName = "custom_rules")
class CustomRuleEntity { @PrimaryKey @NonNull String domain; @NonNull String type; @NonNull String createdAt; }

@Entity(tableName = "daily_stats", primaryKeys = {"day", "platform", "kind"})
class DailyStatEntity { @NonNull String day; @NonNull String platform; @NonNull String kind; long count; }

@Dao interface DailyStatDao {
    @Query("UPDATE daily_stats SET count = count + :amount WHERE day = :day AND platform = :platform AND kind = :kind")
    int increment(...);
    @Insert(onConflict = IGNORE) long insert(DailyStatEntity e);
    @Transaction default void add(...) { if (increment(...) == 0) insert(...); }
}
```

`ShieldDatabase` versión 1, `exportSchema = true`, esquema en `app/schemas/`.

## 6. Formato de las listas incluidas

`app/src/main/assets/blocklists/<nombre>.txt`, formato *hosts* o un dominio por línea:

```
# kind: ad
0.0.0.0 doubleclick.net
googlesyndication.com
# kind: tracker
0.0.0.0 app-measurement.com
```

La directiva `# kind: ad|tracker` cambia el tipo de las líneas que siguen. Cualquier otro comentario se ignora.

## 7. Paquetes (adaptador `vpn`, Java puro)

```java
final class Ipv4UdpPacket {
    static Ipv4UdpPacket parse(byte[] buf, int len); // null si no es IPv4/UDP o está truncado
    byte[] sourceAddress, destinationAddress; int sourcePort, destinationPort; byte[] payload;
    static byte[] buildReply(Ipv4UdpPacket request, byte[] payload); // invierte origen/destino, checksum IPv4, UDP checksum 0
}

final class DnsMessage {
    static String questionName(byte[] dns);          // null si no hay exactamente 1 pregunta o el nombre está mal formado
    static byte[] nxdomain(byte[] query);             // cabecera QR=1, RA=1, RCODE=3, ANCOUNT=0, copia la pregunta
}
```

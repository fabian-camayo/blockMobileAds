# 05 · Plan de ejecución

> Base: `REGLAS.md`, specs 00–04 y la auditoría del entorno del 01/12/2026.

## 1. Auditoría del entorno

| Herramienta | Estado |
|---|---|
| JDK | OpenJDK 21 (`/usr/bin/java`); compila con `sourceCompatibility 17`. |
| Android SDK | `~/Android/Sdk`: platforms 34 y 36, build-tools 34.0.0 y 35.0.0, platform-tools. |
| Gradle | Wrapper 8.14.3 en `~/.gradle/wrapper/dists`. |
| Caché Maven | AGP 8.13.0, aapt2, AndroidX y Room con las versiones de `GarageApp`. |
| Node / Ionic | Instalados pero no usados (el proyecto base es nativo). |
| Kotlin / Flutter | No instalados (y fuera de stack). |

## 2. Fases

| Fase | Entregable | Verificación |
|---|---|---|
| F1 | Esqueleto: Gradle, wrapper, manifiesto, tema, recursos base copiados de GarageApp. | `./gradlew --offline help` |
| F2 | Dominio y reglas puras + pruebas (`HostsParser`, `DomainNames`, `DomainMatcher`, `SponsoredLabelPolicy`). | `testDebugUnitTest` |
| F3 | Casos de uso + fakes + pruebas. | `testDebugUnitTest` |
| F4 | Paquetes DNS/IPv4 + pruebas; `ShieldVpnService`, reenvío, contador. | pruebas + `assembleDebug` |
| F5 | `ShieldAccessibilityService` + aplanado de nodos. | `assembleDebug` |
| F6 | Room, `AppGraph`, pantallas M1–M3, cadenas es/en. | `assembleDebug` |
| F7 | README y comprobación manual de REGLAS §11 en dispositivo. | manual |

## 3. Riesgos

| Riesgo | Mitigación |
|---|---|
| Las apps cambian los rótulos de anuncio. | Etiquetas en un solo sitio, cubiertas por pruebas. |
| Un dominio de la lista rompe una función de la app objetivo. | Lista conservadora (no se bloquean `graph.facebook.com`, `i.instagram.com`, `googlevideo.com`, `youtubei.googleapis.com`); lista blanca del usuario. |
| DNS privado estricto o DoH propio de una app evitan el filtro. | Aviso en M1 y nota en el README. |

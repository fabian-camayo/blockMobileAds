# 00 · Índice y enmiendas

> Fuente de verdad: `REGLAS.md` (raíz del repositorio). Si un spec contradice `REGLAS.md`, prevalece `REGLAS.md`.
> Los puntos `EN-xx` son enmiendas: se aprueban y se escriben en `REGLAS.md` en el mismo PR y antes del código que dependa de ellas.

## Documentos

| Doc | Contenido |
|---|---|
| [`01_ARQUITECTURA_Y_ESTRUCTURA.md`](01_ARQUITECTURA_Y_ESTRUCTURA.md) | Árbol de paquetes, capas, flujo de un paquete DNS, flujo de un evento de accesibilidad, hilos. |
| [`02_MODELO_DE_DATOS_Y_CONTRATOS.md`](02_MODELO_DE_DATOS_Y_CONTRATOS.md) | Dominio, entidades Room, puertos, firmas de casos de uso, formato de listas. |
| [`03_SPECS_FUNCIONALES_POR_MODULO.md`](03_SPECS_FUNCIONALES_POR_MODULO.md) | Pantallas, estados de UI, validaciones, casos borde y criterios Gherkin. |
| [`04_REQUISITOS_NO_FUNCIONALES_Y_SEGURIDAD.md`](04_REQUISITOS_NO_FUNCIONALES_Y_SEGURIDAD.md) | Privacidad, permisos, rendimiento, batería, compatibilidad, políticas de Play. |
| [`05_PLAN_DE_EJECUCION.md`](05_PLAN_DE_EJECUCION.md) | Fases, orden de implementación y verificación. |

## Decisiones de diseño heredadas del proyecto base (GarageApp)

| Decisión | Motivo |
|---|---|
| Java 17, un módulo `:app`, AGP 8.13.0, Gradle 8.14.3, `compileSdk/targetSdk 36`, `minSdk 33`. | Mismo stack y mismas dependencias ya cacheadas en el equipo: compila sin descargar nada. |
| Hexagonal con `AppGraph` manual, `ViewModel` + `LiveData`, `UiState`. | Mismo patrón que `GarageApp`. |
| Room para listas personalizadas y estadísticas; `SharedPreferences` para interruptores. | Mismo reparto que `GarageApp` (Room para datos, preferencias para ajustes). |
| Tema oscuro fijo, paleta y estilos copiados (prefijo `shield_` en lugar de `garage_`). | Estética del proyecto base. |
| Sin librerías nuevas: DNS, IPv4 y UDP se leen y escriben a mano. | REGLAS §5 (stack cerrado) y restricción de cero instalaciones. |

## Decisiones propias

| Decisión | Motivo |
|---|---|
| La VPN solo enruta la IP del DNS virtual (`10.111.222.2/32`). El resto del tráfico no entra en el túnel. | Mínimo impacto en batería y latencia; no hace falta una pila TCP. |
| Respuesta `NXDOMAIN` a lo bloqueado. | Es lo que hacen los filtros DNS sin root conocidos; las apps no reintentan en bucle. |
| Atribución por plataforma según la **lista** que contiene el dominio, no por la app que pregunta. | El DNS no dice qué app consulta; `getConnectionOwnerUid` no aplica a UDP reenviado de forma fiable. Se documenta en la UI («desglose por lista»). |
| El filtro de interfaz desplaza el feed, no oculta vistas. | Un `AccessibilityService` no puede modificar la jerarquía de otra app; solo puede actuar (pulsar, desplazar, gesto). |

## Enmiendas

| ID | Sección de `REGLAS.md` | Texto anterior | Texto aplicado |
|---|---|---|---|
| **EN-01** | §1 (subsección «Instalación») | — | **Aplicada.** Un solo APK con filtro DNS y filtro en pantalla. Al declarar `BIND_ACCESSIBILITY_SERVICE`, la protección mejorada contra fraude de Play Protect bloquea su instalación desde navegador o gestor de archivos; la instalación de prueba es por USB (`adb install`). Se probó y se retiró una variante «solo DNS» porque la instalación prevista es siempre por USB. |

# 04 · Requisitos no funcionales y seguridad

> Trazabilidad: REGLAS §1, §4, §9.

## 1. Privacidad

| ID | Requisito |
|---|---|
| P-1 | Ninguna consulta DNS, dominio, texto de pantalla ni estadística sale del teléfono por un mecanismo de la app. Las consultas permitidas se reenvían al resolutor de la red activa, que es el mismo al que irían sin la app. |
| P-2 | El log nunca imprime dominios consultados ni textos de pantalla, en ninguna variante de compilación. |
| P-3 | Estadísticas: solo contadores agregados por día, plataforma y tipo. No se guarda qué dominio se bloqueó ni a qué hora. |
| P-4 | `allowBackup=false` + `data_extraction_rules` que excluye todo. |
| P-5 | La descripción del servicio de accesibilidad (`accessibility_service_description`) declara qué lee, para qué y que no lo guarda ni envía (requisito de la política de Google Play sobre la API de accesibilidad). |

## 2. Seguridad

| ID | Requisito |
|---|---|
| S-1 | `ShieldVpnService` protegido con `android.permission.BIND_VPN_SERVICE`; `ShieldAccessibilityService` con `BIND_ACCESSIBILITY_SERVICE`. Ninguna actividad salvo la principal es `exported`. |
| S-2 | Los sockets de reenvío se crean con `VpnService.protect()` para que no vuelvan al túnel. |
| S-3 | El analizador de paquetes rechaza longitudes incoherentes, punteros de compresión en la pregunta, etiquetas > 63 y nombres > 253 sin lanzar excepciones no controladas. |
| S-4 | El importador lee como mucho 5 MB y 200 000 líneas; más allá muestra error. |
| S-5 | La acción «Pausar» de la notificación usa `PendingIntent.FLAG_IMMUTABLE` y un `Intent` explícito. |

## 3. Rendimiento y batería

| ID | Requisito |
|---|---|
| R-1 | Solo el tráfico DNS entra en el túnel; el resto no paga coste. |
| R-2 | Decisión de bloqueo O(etiquetas del nombre) con `HashMap`. |
| R-3 | La lista se construye fuera del hilo principal; cambiarla no corta la VPN. |
| R-4 | Volcado de estadísticas cada 10 s como máximo, no por consulta. |
| R-5 | Accesibilidad: un evento por app cada 400 ms y ≤ 600 nodos; los nodos se reciclan implícitamente (API 33+). |

## 4. Compatibilidad

- Android 13–16. Con DNS privado «Automático» el sistema intenta DoT contra el DNS de la VPN, falla y vuelve a UDP 53: funciona. Con modo estricto el filtro DNS no actúa: se avisa (M1).
- Apps o navegadores con DNS sobre HTTPS propio (p. ej. Chrome con «DNS seguro» explícito) no pasan por el filtro DNS. Se documenta en el README.
- Los textos de las apps objetivo cambian con sus versiones. Las etiquetas viven en `SponsoredLabelPolicy` (un solo sitio) y se prueban.

## 5. Políticas de Google Play

- `VpnService`: la app es un filtro local; la ficha y la pantalla lo declaran. No declara servicio en primer plano.
- `AccessibilityService`: uso no destinado a discapacidad; requiere declaración en Play Console y divulgación destacada antes de activarlo (diálogo de M1).
- Bloquear anuncios de otras apps puede chocar con la política de Play «interferir con otras apps». La distribución prevista es por APK/F-Droid; se anota en el README.

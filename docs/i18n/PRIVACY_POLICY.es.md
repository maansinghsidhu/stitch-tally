# StitchTally — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID de paquete:** `io.appfactory.stitchtally`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Datos textiles en el dispositivo primero
Tus proyectos de punto y ganchillo, contadores de repeticiones vinculados, hitos de fila, cálculos de muestra e inventario de lanas se ejecutan **100% en tu dispositivo** mediante almacenamiento local Room y DataStore.

## 2. Cero anuncios y cero rastreadores
StitchTally no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de rastreo de terceros**.

## 3. Modo sin conexión de código abierto (Variante `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) contiene **cero SDKs en la nube y cero telemetría de red**. Todos los proyectos, contadores y exportaciones JSON/PDF permanecen estrictamente en tu dispositivo salvo que compartas un archivo explícitamente mediante Android Share.

## 4. Sincronización en la nube y asistente IA opcionales (Variante `play`)
El inicio de sesión es estrictamente opcional. Si decides iniciar sesión con Google o Correo en la compilación de Google Play:
- La autenticación está aislada en el tenant dedicado de StitchTally en Identity Platform (`stitch-tally-bsqw3`).
- Las copias de respaldo en la nube se guardan exclusivamente bajo tu UID en la base de datos aislada de StitchTally en Firestore (`stitch-tally`).
- El Asistente IA de Patrones y Lanas solo envía tu pregunta opcional cuando tocas explícitamente un botón de consejo.
- Puedes cerrar sesión o eliminar permanentemente tu cuenta y copias en la nube en cualquier momento desde **Ajustes**.

## 5. Control de almacenamiento local y portabilidad
Tienes control total sobre tus datos en todo momento:
- Exporta todos tus proyectos, contadores, hitos y reserva de lanas en JSON portátil directamente desde **Ajustes**.
- Exporta Fichas de Proyecto imprimibles en PDF mediante Android Share Sheet.
- Limpia la caché temporal de exportación con un toque.
- Elimina proyectos individuales o tu cuenta en la nube en cualquier momento dentro de la app.

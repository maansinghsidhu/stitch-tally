# StitchTally — Informativa sulla Privacy

**Ultimo aggiornamento:** 2026-12-03 · **ID pacchetto:** `io.appfactory.stitchtally`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Dati sul dispositivo al primo posto
I tuoi progetti a maglia e uncinetto, i contatori collegati, le tappe di lavorazione, i calcoli del campione e l'inventario filati girano **al 100% sul tuo dispositivo** tramite Room e DataStore locali.

## 2. Zero pubblicità & zero tracciamento
StitchTally non contiene **SDK pubblicitari**, **analisi comportamentali** né **librerie di tracciamento di terze parti**.

## 3. Modalità offline open source (Flavor `foss`)
La build open source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) contiene **zero SDK cloud e zero telemetria di rete**. Tutti i progetti, contatori ed esportazioni JSON/PDF restano sul tuo dispositivo, salvo condivisione esplicita tramite Android Share.

## 4. Sincronizzazione cloud e Assistente IA opzionali (Flavor `play`)
L'accesso è strettamente facoltativo. Se scegli di accedere con Google o Email nella build Google Play:
- L'autenticazione è isolata nel tenant dedicato StitchTally su Identity Platform (`stitch-tally-bsqw3`).
- Gli snapshot di backup cloud sono salvati esclusivamente sotto il tuo UID nel database Firestore isolato di StitchTally (`stitch-tally`).
- L'Assistente IA invia la tua domanda opzionale solo quando tocchi esplicitamente un pulsante di consiglio.
- Puoi disconnetterti o eliminare definitivamente account e backup cloud in qualsiasi momento da **Impostazioni**.

## 5. Controllo locale & portabilità dei dati
Hai sempre il pieno controllo sui tuoi dati:
- Esporta progetti, contatori, tappe e scorta filati in formato JSON portatile da **Impostazioni**.
- Esporta Schede Progetto PDF stampabili tramite Android Share Sheet.
- Svuota la cache temporanea di esportazione con un tocco.
- Elimina singoli progetti o il tuo account cloud in qualsiasi momento dall'app.

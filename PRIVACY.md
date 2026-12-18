# Keenframe Privacy Policy

Keenframe is a camera app designed to keep your photos and framing private.

## What stays on your phone

- **Live guide:** Camera preview frames for the horizon level, exposure hints, and subject detection are processed on-device and discarded immediately.
- **ML Kit:** Object and face detection use Google ML Kit's bundled on-device models.

## Google ML Kit telemetry

Under Google's ML Kit Terms of Service ([https://developers.google.com/ml-kit/terms](https://developers.google.com/ml-kit/terms), checked 2026-12-18):

- "ML Kit does not send that data and the resultant outputs to Google servers"
- ML Kit "may contact Google servers ... to receive things like bug fixes, updated models and hardware accelerator compatibility information" and "send metrics about the performance and utilization of the APIs"
- ML Kit's Google transport library adds the `ACCESS_NETWORK_STATE` permission (it only checks whether the phone is online; Keenframe itself does not use it).

## What AI Scan sends

- **Only when you tap Scan:** Keenframe sends one JPEG of the current view (max 1024 px on the long edge, quality 80, all EXIF/location metadata stripped) plus the framing request text directly to the AI provider you selected, using your own API key.
- **Providers:**
  - Google Gemini: [https://ai.google.dev/gemini-api/terms](https://ai.google.dev/gemini-api/terms) (note: Gemini free-tier keys may allow Google to use submitted data to improve its products)
  - OpenAI: [https://openai.com/policies/privacy-policy](https://openai.com/policies/privacy-policy)
  - OpenRouter: [https://openrouter.ai/privacy](https://openrouter.ai/privacy) (note: `:free` models may be logged or used by the model host)
  - Anthropic: [https://www.anthropic.com/legal/privacy](https://www.anthropic.com/legal/privacy)
- **Test key:** Sends a request with no text or photo to the provider's model or key endpoint, only to check that the key works.

## API keys

- Stored only on your phone, encrypted with an AES-256-GCM key in Android Keystore.
- Excluded from Android backups (`allowBackup="false"`).
- Never logged or sent anywhere except to the provider you chose.

## Photos

- Photos you take are saved only to your phone's gallery (`Pictures/Keenframe`).

## No accounts, ads, or analytics

- Keenframe has no user accounts, no ads, no analytics SDKs, and no Keenframe server.

## Contact

Questions or privacy reports: [GitHub Issues](https://github.com/Dhkysf/Keenframe/issues)

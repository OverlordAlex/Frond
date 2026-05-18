# Security Notes

Last reviewed: 2026-05-14

## Resolved

- **API keys now use EncryptedSharedPreferences** — Plantbook API key and Trefle
  API key are stored in `plant_tracker_secrets` backed by AndroidKeyStore AES-256.
  On first launch after the migration, keys are automatically moved from plain prefs
  and the old entries are deleted. `ApiKeyStore` centralizes all encrypted and plain
  prefs access. (Plantbook switched from OAuth2 client_id/secret to a simpler API key
  with `Authorization: Token` header; old credentials are cleaned up on key save.)

- **API keys scrubbed from logs** — TrefleApiClient no longer logs full URLs containing
  the `token=` query parameter. Only the path is logged.

## Open (Low Priority)

### `allowBackup` with empty rules

`AndroidManifest.xml` has `android:allowBackup="true"`. The `backup_rules.xml` and
`data_extraction_rules.xml` are placeholder-only. Since API keys are now in
EncryptedSharedPreferences (which uses AndroidKeyStore and is not restorable on a
different device), backup of the plain prefs file is acceptable — it contains only
non-sensitive settings (language, window direction, calibration, room order, etc.).

The Room database (`plant_tracker.db`) is backed up automatically, which is desirable
for plant data continuity.

### Debug mode not gated by BuildConfig.DEBUG

The "Developer Options" toggle in Settings is available to any user regardless of
build type. For a personal/small-audience app this is acceptable. If distributing
publicly, consider gating behind `BuildConfig.DEBUG`.

### Trefle API key in URL query string

Trefle uses `?token=...` rather than an Authorization header. This is a Trefle API
design constraint, not something we can change. The token is no longer logged, but
it remains visible on the wire in the URL path. HTTPS encrypts the full URL in transit,
so this is only a concern for on-device URL caching or proxy inspection.

### Plantbook API key in Authorization header

The API key is sent as `Authorization: Token <key>` on every request. The request
uses HTTPS. The key is not logged.

### Location data in logs

`OpenMeteoClient` logs latitude at `Log.d` level on successful fetch. This is
low-sensitivity for a plant app but could be removed if distributing publicly.

### Database export contains all data unencrypted

The "Data Export" feature in Settings exports the raw SQLite database file. This
includes all plant data, measurement history, and audit logs but NOT API keys
(those are in EncryptedSharedPreferences). The exported file is written to a
user-chosen location via the system file picker. No encryption is applied to the
export. Acceptable for personal use; if distributing publicly, consider optional
encryption or a warning dialog.

### Fertilizer data not sensitive

The new `fertilizers` table (DB v9) stores NPK ratios and product names. This is
non-sensitive plant care data with no privacy implications.

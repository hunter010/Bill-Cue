# Native UI implementation — 2026-12-01

Compose + Fragment + MVVM, applicationId `com.delivery.bill.cue`, Gradle 9.3.1 / AGP 9.1.1.

## Implemented

- Three Statistics dropdown rows: All / Bills / Subscriptions / Inactive; 3 weeks / 3 months / 6 months / 1 year / 3 years / custom; all projects or one exact project ID.
- Recorded billing-period ledger: marking handled snapshots the name, currency, amount and billing date. Duplicate handling of an already advanced date cannot advance again. Editing or deleting the project leaves recorded costs unchanged. Historical data is not fabricated from today's amount.
- Totals and monthly breakdown grouped by currency, plus per-project period history. The dates identify billing periods, not a bank-verified payment date. Unknown amounts are identified and excluded from numeric totals.
- Local item library: 18 built-ins, search, built-in/custom filters, reusable custom names/types/icons. Saving templates does not create a bill. Editing/deleting a template never rewrites bill snapshots.
- System Photo Picker, bounded image read, EXIF orientation, square crop with drag/zoom, private image data persisted with the bill/template and included in backups.
- CSV restore selection, strict parsing and validation, preview, exact-duplicate skipping and transactional merge. Bad files cannot partly import. Imported reminders are disabled. Currency and original records are preserved.
- Editable default reminder time, save/cancel/reset. New bills capture this preference; old records remain 09:00 unless they already have a saved value. Scheduling, worker delivery and inbox dedup all use the saved time.
- Real Google Drive integration, explicit authorization, private appDataFolder, progress/errors, account disconnect, full restore preview and conflict handling. Live authorization requires the external setup described in google-drive-setup.md.

## Data preservation

Room version 2 → 3 adds columns and tables. Version 1 can migrate through version 2. No destructive migration fallback. Existing bills and notification history are retained. QA tests use `com.delivery.bill.cue.qa`; destructive test fixture resets only operate on that package or disposable/in-memory databases.

## Build outputs

`assembleDebug` / `bundleDebug` retain AGP's original outputs and additionally export:

```
app/build/outputs/distributions/debug/apk/BillCue-v1.0.0-1-b1-debug.apk
app/build/outputs/distributions/debug/bundle/BillCue-v1.0.0-1-b1-debug.aab
```

`-PbuildNumber=2` changes the build suffix. It must be a non-negative integer. Public `androidComponents` / `SingleArtifact` providers replace the broken old applicationVariants / internal task casts. Original output metadata is kept usable by Android Studio.

## Validation

See native-verification-2026-12-01.txt for actual commands and outcomes. Google OAuth and live cross-device cloud operations cannot be certified before project/consent/client configuration and test-account access exist.

# Bill Cue - 1080 x 1920 promotional screenshots

Created with the built-in image_gen tool using the app's captured screens as visual references. All final files were checked at exactly 1080 x 1920 pixels, 24-bit PNG, sRGB, without alpha.

| File | Theme | Headline |
| --- | --- | --- |
| `01-overview-1080x1920.png` | Monthly overview and upcoming expenses | Every bill. One clear view. |
| `02-manage-1080x1920.png` | Name, amount, date, repeat and reminder controls | Subscriptions. Made simple. |
| `03-reminders-1080x1920.png` | Notification inbox and individual deletion | Your reminders. All together. |

Bundle: `../bill-cue-screenshots-1080x1920-v1.zip`.

## References

- `docs/screenshots/qa/phone-home.png`
- `docs/screenshots/qa/phone-editor.png`
- `docs/screenshots/qa/notifications-list.png`

The designs use the available overview, editing and notification features. The overview retains the Estimated label. The notification image retains the source permission state. The statistics calculation preview is outside this screenshot set.

## Generation and export

- Complete generation and correction prompts: `prompts.json`.
- Selected generated originals: `originals/`.
- `export.swift` uses uniform scaling and top-aligned framing, retaining headline text and trimming the bottom phone edge where necessary.
- The exports were visually inspected after resizing.

Re-export from the project root on macOS:

```sh
swift -module-cache-path /tmp/bill-cue-swift-module-cache assets/google-play/screenshots/export.swift
```

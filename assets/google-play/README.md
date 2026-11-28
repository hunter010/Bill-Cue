# Bill Cue - Google Play artwork

Created with the built-in image_gen tool. The final artwork uses evergreen, warm white and pale lime, combining a receipt with a notification bell.

## Final upload files

| Asset | File | Verified format |
| --- | --- | --- |
| Store icon | `bill-cue-icon-512-v1.png` | 512 x 512, 32-bit RGBA PNG, sRGB, approximately 276 KB |
| Feature graphic | `bill-cue-feature-1024x500-v2.png` | 1024 x 500, 24-bit RGB PNG, sRGB, no alpha, approximately 533 KB |

The icon is a full square. Google Play applies its own corner mask and exterior shadow.
The feature graphic uses the exact brand spelling `Bill Cue` and tagline `Stay on top of bills and subscriptions.`

Official requirements checked:

- [Google Play icon design specifications](https://developer.android.com/distribute/google-play/resources/icon-design-specifications)
- [Google Play preview asset requirements](https://support.google.com/googleplay/android-developer/answer/9866151)

## Sources and export

High-resolution originals are retained in `originals/`. Feature v2 corrects the word spacing of the first banner draft. The selected source files are `originals/bill-cue-icon-v1.png` and `originals/bill-cue-feature-v2.png`.

`export-assets.swift` performs only mechanical PNG export using macOS CoreGraphics/ImageIO: uniform scaling, a small center crop on the feature graphic, sRGB encoding, and appropriate alpha channels. It does not redraw the generated artwork. Run from the project root:

```sh
swift -module-cache-path /tmp/bill-cue-swift-module-cache assets/google-play/export-assets.swift
```

The complete generation and final correction prompts are in `prompts.md`.

## Portrait screenshot set

Three 1080 x 1920 promotional screenshots are available in `screenshots/`. See `screenshots/README.md` for file names, source captures and generation prompts. Download bundle: `bill-cue-screenshots-1080x1920-v1.zip`.

# PixelBoard Enhanced — experimental glass materials

Base: PixelBoard 1.4.2 (`34ced6b39e3e274b43de37a58f335835f1bed863`).
The new setting is opt-in; Original is the default and restores the original backdrop and
inverted-corner preference. The existing keyboard layout hook supplies the actual IME backdrop.
No new permissions, capture APIs, external native libraries, hidden APIs or editor data are used.

## Modes

| Material | Implementation | Qualification |
|---|---|---|
| Adaptive Frosted Glass | Theme-matched tinted surface; requests Android 12+ compositor background blur only for an identifiable, already translucent and floating IME window while cross-window blur is available. Otherwise an opaque gradient. | Must verify compositor behaviour on physical device. |
| Liquid Glass Shader | Android 13+ AGSL rounded-rect signed distance edge, displaced sampling of a bounded bitmap of the original **drawable only**, a procedural colour field and channel separation. Falls back to a gradient on unsupported GPU/API, power saver or shader failure. | Shader compilation and visual output require hardware runtime. |
| Aurora Dynamic Glass | Theme hue blended with the Android dynamic accent where supported; animated sheen at 15 fps while visible, static if animations are disabled or power saver is active. | Device visual and energy tests outstanding. |

The first experiment styles the common keyboard backdrop, not individual key lenses. A host
theme may contain opaque child backgrounds that cover the experimental surface.
The blur request does not change window flags, background or insets; it is rejected if an
IME window cannot be safely located, if it is secure, opaque, non-floating or blur is disabled. The original
theme blur radius is restored on detach or mode exit. The app does not read other apps' content.
Native blur support does not guarantee that the underlying app draws below the IME.

Reference: QWEA0/Liquid-Glass-Android (MIT), README and design concepts:
https://github.com/QWEA0/Liquid-Glass-Android ; implementation here is original and adapted
to PixelBoard's existing Java Drawable extension instead of introducing its AAR/C++ backend.
Android platform: https://source.android.com/docs/core/display/window-blurs

## Device test

1. Build the branch's patch bundle, try on a separately signed test installation obtained
   through the established PixelBoard patch workflow. Preserve the stable keyboard.
2. Open PixelBoard advanced settings → UI / keyboard → Experimental glass.
3. Test Original first; select the other three materials individually, reopening the IME if
   necessary. In each mode type ordinary text, rotate, switch emoji/clipboard/toolbars,
   change theme, test light/dark apps and reopen the keyboard repeatedly.
4. Frosted: compare a colourful patterned host and a solid host. Confirm whether blur is
   visible and whether the navigation area remains balanced. Turn battery saver on/off.
5. Lens: use a patterned local custom theme and compare refraction at the edges with Original.
   A smooth theme cannot establish optical refraction of host content.
6. Aurora: compare dark/light wallpaper palettes after changing system accent; turn system
   animations off; check battery saver, keyboard hide/show and frame responsiveness.
7. Select Original and verify visual restoration and no changes to typing or settings.
8. Record device model, Android version, visible effects, screenshots of synthetic test text,
   and any crashes. Do not test with private conversations or passwords.

Local: mode policy can be checked independently of Android; full compilation/test is via
the existing CI workflow. No physical device result or release APK is claimed by this commit.

The host-independent mode policy was compiled with JDK 21 and passed 13 assertions locally. The settings XML also passed a unique-name check. These checks do not replace the Android CI build.

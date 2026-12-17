# Aurora Glass Lab 0.2.0

Fully independent Android IME and material test application. No dependency on
Gboard, PixelBoard, patch infrastructure, screenshots, clipboard, networking,
editor inspection or proprietary APKs. Package: com.rodrigosalesf.auroralab.
The keyboard supports basic Latin letters, symbols, shift, space, delete, enter
and switching to the user's other keyboard. It is not intended as a daily driver.

Three selectable modes:
- Frosted: asks the Android compositor for background blur when the current window
  is translucent and floating and cross-window blur is enabled; otherwise local
  opaque tint. A floating-dialog test helps distinguish compositor availability
  from actual IME support. A blur request is not proof of visible blur.
- Liquid Shader: AGSL signed-distance rounded edge distortion of a local procedural
  field; no cross-app refraction. API 33+ GPU; opaque gradient on failure, unsupported
  device or battery saver. Visual shader compilation must be verified on device.
- Aurora Dynamic: system-accent tint, slow limited-rate sheen, static when animations
  are disabled or battery saver is on.

Build using official Android SDK 35 tools and JDK 21; run bash aurora-lab/build.sh.
CI creates an ordinary signed APK using a disposable testing key. New builds
signed with different keys require removing the previous Lab installation before
updating. The user's existing keyboard is unaffected. Do not use this prototype
for passwords or personal text; test with synthetic text and switch back to the
standard keyboard afterward. No permission is requested beyond the standard
system binding restriction on the IME service.

Validation checklist: launch, change three preview modes, use the floating blur
dialog, enable Lab IME via system settings, select it, type and erase sample text,
switch modes, test in light/dark apps and rotate, try battery saver. Return to
the original keyboard using the globe button or system picker. Screenshots should
show only disposable test text. The local pattern is not captured from another app.

## 0.2.0

Addresses physical-device feedback: compact material header, violet translucent keycaps, softer panel edge and navigation safe area. Insets are combined with panel position and only the overlapping region is reserved, with a conservative fallback when the IME decor supplies zero insets. The system navigation buttons remain visible.

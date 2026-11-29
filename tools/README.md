# Tools

Small single-purpose apps, built the same way as the companion app (no Gradle, no libraries, no internet
permission). APKs are in [Releases](../../../releases); to build, run the folder's `build.sh` with the same
`JAVA_HOME` / `ANDROID_HOME` / `KEYSTORE` as [`app/build.sh`](../app/build.sh).

## dev-options

Any firmware. A **Developer options** icon that opens the developer settings directly, for firmwares that hide
the entry or ask for a code after the build-number taps.

```sh
adb install -r dev-options-1.0.apk
```

## imotor-statusbar

iMotor firmware only (see [docs/imotor.md](../docs/imotor.md)). Two things:

- **Battery voltage in the status bar**, e.g. `12.7V`, read from the MCU every 5 seconds. Engine running: about
  13.8 V; engine off: about 12.5-12.8 V.
- **Clear notifications** icon: dismisses every notification that can be dismissed, for status bars whose shade
  does not open.

```sh
adb install -r imotor-statusbar-1.0.apk
adb shell cmd notification allow_listener it.radio.statusbar/it.radio.statusbar.VoltageService
```

It is a notification listener only so that Android keeps it running after every reboot and lets it dismiss
notifications; it reads nothing from them.

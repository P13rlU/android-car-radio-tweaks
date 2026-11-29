# iMotor RK3326 in an Alfa Romeo Giulietta (2011)

| | |
|---|---|
| Hardware | Rockchip RK3326 (board TP100), 4 cores, 3 GB RAM (the firmware reports 4), 64 GB |
| Screen | 1280x720 at 160 dpi |
| Android | 11 (the firmware reports 15; security patch 2021-10-01), user build `RD2A.211001.002.V1.09.01-20250907`, release-keys, no `su` |
| Firmware | iMotor (`com.imotor.*` apps), config `SXD_026_251027_V1.0.001` |
| CAN | Raise box, `FIAT-RZ-52-0012.212.04-HSE`: headlights, time, trip computer. No outside temperature arrived. |

Not a TS / forfan unit: there is no MainUI, so the companion app in [`app/`](../../app) does not work here. The
iMotor internals used below are in [docs/imotor.md](../../docs/imotor.md).

## What was changed

- 10 packages disabled: [`debloat.txt`](debloat.txt).
- Settings > Vehicle settings > **Lamp detection** turned on: the screen uses a separate night brightness while
  the headlights are on (set it once with the lights on). Side effect: the touch-key backlight is only on with the
  headlights.
- Settings > Vehicle settings > **Brake detection** turned off: the unit gets no parking-brake signal, so video
  was blocked even when parked.
- Boot logo: a 1280x720 picture put in `/sdcard/logo/` and picked in Settings > Display > Boot Logo, which writes
  the Android and bootloader logos to `/bootlogo/config/logo_data/`. Static pictures only: the boot animation
  paths (`/bootlogo/config/bootanimation.zip`) are not writable without root.
- Installed from [`tools/`](../../tools):
  - [`imotor-statusbar`](../../tools/imotor-statusbar): battery voltage in the status bar, and a
    **Clear notifications** icon (the notification shade of this firmware does not open).
  - [`dev-options`](../../tools/dev-options): a **Developer options** icon, so no daily code is needed.

## Quirks

- **Developer options.** Tapping the build number 7 times asks for a code: the unit's date as `yyyyMMdd` followed by
  three capital letter O, e.g. `20261129OOO`. The `dev-options` tool skips it.
- **All apps.** The stock launcher opens the full app list from the colored ring in the left bar.
- **Key colors.** Settings > Display > Colorful Light switches three RGB GPIOs, but the touch keys of this unit
  stay the same color: their LEDs are not wired to them.
- **RDS.** RDS is on and the area is Europe, yet where the car is parked the tuner decoded no station name and no
  stereo on any station: weak signal. Check again on the road before blaming the software. Other radio apps read
  the same tuner, so they cannot help.
- **Missed-call notification** with no way to dismiss it: `adb shell service call telecom 34 s16 com.android.shell`,
  or the Clear notifications icon.
- **ADB** runs through Android 11 wireless debugging: the port changes at every reboot.

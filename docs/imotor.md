# iMotor internals

Head units whose system apps are `com.imotor.*` run a different firmware from the TS / forfan family: no MainUI,
car functions split across system services. Everything here was read from a Rockchip RK3326 unit, Android 11,
build `RD2A.211001.002.V1.09.01-20250907` (decompiled `com.imotor.services.jar`, `com.imotor.framework.jar`,
`android.mcu.jar`, `mcu.services.jar` and the Settings app). Other builds may number things differently: check
before you rely on a number.

All the calls below work from `adb shell` with no root. None of these services checks a permission.

## Settings provider `isettings`

The car settings live in their own provider, next to Android's:

```sh
adb shell content call --uri content://isettings --method GET_global --arg colorful_light_mode
adb shell content insert --uri content://isettings/global --bind name:s:colorful_light_mode --bind value:s:1
adb shell content query --uri content://isettings/global          # everything
```

`GET_system` and `content://isettings/system` reach the system table. Write with `content insert`: `PUT_global`
fails from the shell (the provider needs a calling package and the shell passes none).

| Key | Table | Meaning |
|---|---|---|
| `vehicle_signal_ill_detect` | global | Settings > Vehicle settings > Lamp detection. 1 = follow the headlights |
| `vehicle_signal_brake_detect` | global | Settings > Vehicle settings > Brake detection. 1 = video only with the parking brake signal; 0 = always |
| `imt_screen_brightness_setting_day` / `_night` | system | Brightness used with the headlights off / on |
| `colorful_light_enabled` / `colorful_light_mode` | global | Settings > Display > Colorful Light. Mode 0 auto, 1 red, 2 green, 3 yellow, 4 blue, 5 purple, 6 cyan, 7 white |

## Developer options code

Settings asks for a code after 7 taps on the build number (`DevelopPasswordDialog`): the unit's date as
`yyyyMMdd` followed by three capital letter O, e.g. `20261129OOO`. Or skip it: open
`android.settings.APPLICATION_DEVELOPMENT_SETTINGS` directly, which is what [`tools/dev-options`](../tools/dev-options) does.

## Battery voltage

The MCU measures the supply voltage and `mcu.services` keeps the last value:

```sh
adb shell service call im_mcu_service 32    # android.mcu.IMcuManager.getPowerVoltage()
# Result: Parcel(00000000 000031c2 ...)  -> 0x31c2 = 12738 mV
```

It returns -3 without an MCU. [`tools/imotor-statusbar`](../tools/imotor-statusbar) shows it in the status bar.

## Headlights, brightness and key backlight

The CAN box reports the headlights in byte 0, bit `0x04`, of the frames logged by `VehicleSocketSink`. With Lamp
detection on, `BrightnessController` (in `com.imotor.services`) switches between the day and night brightness, and
powers the key LEDs (GPIO 102) only while the headlights are on. Lamp detection off: day brightness and key LEDs
always on.

`service call im_hardware_service 29 i32 1` turns the key LEDs on by hand (`setLedPower`) until the next light or
ignition change. Colorful Light drives GPIO 100 / 101 / 99 (red / green / blue): on units whose keys have fixed
LEDs it changes nothing.

## Radio

| Call | Returns |
|---|---|
| `service call im_radio_service 7` | `getArea()`: 1 = Europe on this unit (`ro.config.imt.radio_area`) |
| `service call im_radio_service 18` | `isRdsEnabled()` |

`logcat -s RadioControlProxy` shows what the tuner sends, e.g. `PS name:  tp: false pty: 255`: an empty name with
PTY 255 means no RDS was decoded, which is a reception problem and not a setting.

## CAN box frames (Raise, Fiat)

`logcat -s VehicleMessage` prints every frame as `<cmd><len><data>` in hex. Decoded by `RaiseFiatCodec` in
`com.clw.vehicleinfos`:

| Cmd | Content |
|---|---|
| `0x26` | Date and time, every 4 minutes |
| `0x28` | Outside temperature, one byte: bits 0-6 degrees, bit 7 sign. Not sent by the box in the Giulietta |
| `0x50` | Trip computer pages |
| `0x7D` | Status changes |

## Notifications

The stock status bar shows notification icons, but its shade does not open, so a notification can stay forever.
A notification listener can dismiss them (see [`tools/imotor-statusbar`](../tools/imotor-statusbar)). For the
missed-call one, from the shell: `service call telecom 34 s16 com.android.shell` (`cancelMissedCallsNotification`,
Android 11 numbering).

## Telemetry

`com.imotor.ams` (AMSCore) `DeviceInfoService` posts the eMMC CID, project code, firmware, MCU and CAN box versions,
RAM, storage and screen to `http://www.imotoros.com.cn:8081` whenever a network is up. The TXZ voice assistant
apps talk to `*.txzing.com`, CarLetter to `cms.carletter.cn`. See the debloat list of the
[Giulietta unit](../radios/imotor-rk3326-alfa-romeo-giulietta/debloat.txt).

## Fake specs

`ro.custom.version.code` makes Settings show Android 15 on Android 11 (`ro.build.version.sdk` 30), and
`/proc/meminfo` reports 4 GB on a unit whose memory zones span 3 GB:

```sh
adb shell 'awk "/spanned/ {s+=\$2} END {print s*4/1024 \" MB\"}" /proc/zoneinfo'
```

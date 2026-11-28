# AWIPS CAVE Plugin — Fabric 1.21.11

This project is the Fabric port of AWIPS CAVE Plugin.

## Target versions

- Minecraft: 1.21.11
- Fabric Loader: 0.20.1 or newer
- Fabric API: 0.141.4+1.21.11
- Java: 21
- Fabric Loom: 1.19.6

## Build

```bash
./gradlew build
```

The remapped mod jar is written to `build/libs/`.

## Required mod dependency

This port uses the WeatherFlux API and radar classes from the supplied
`libs/weatherflux-2.0.0-alpha-4.jar`. Install the matching WeatherFlux Fabric
mod in the Minecraft `mods` directory as well as AWIPS CAVE Plugin. The mod
metadata declares WeatherFlux as a required dependency.

The local jar is used by Gradle for compile-time and development-runtime
resolution; it is not merged into the AWIPS CAVE Plugin output jar.

## Included behavior

- AWIPS CAVE laptop block and item registration
- Custom creative tab
- Server-to-client packet that opens the CAVE screen
- Warning issue/synchronization payloads
- Client `/cave loadui` command
- WeatherFlux radar warning polygon mixin
- Existing CAVE UI and WarnGen screens, updated for the 1.21.11 GUI matrix
  and mouse input APIs

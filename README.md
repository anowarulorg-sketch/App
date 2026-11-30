# VXNQR — Dual-platform project (development foundation)

This repository contains two separate app shells:

- `desktop-v0.1/`: Windows desktop prototype. It imports a chart image, performs conservative red/green pixel screening, and always returns `NO CONFIRMATION` because no validated strategy engine or market data feed is connected.
- `app/`: the existing native Kotlin Android project, preserving the supplied source and its capture/overlay architecture.

## Current status — honest scope

**Windows desktop:** the Python/Tkinter desktop shell and image-screening module are implemented. It can be run from Python on Windows and packaged as `VXNQR.exe` using the included batch file. This environment is Linux, so a Windows `.exe` has not been built or tested here.

**Android:** the Kotlin Android source is retained. APK compilation and device testing have not been performed here because the Android SDK/Gradle build environment is not installed.

**Not yet implemented on either platform:** validated OHLC extraction, OCR and price-axis calibration, SMC/ICT/Price Action detectors, live Forex market-data adapter, multi-timeframe evidence synchronization, calibrated confidence, and production validation. The current pixel screening is only a visual preprocessing demonstration. No orders are placed.

## Build Windows `.exe` on Windows 10/11

1. Install Python 3.12 (64-bit) from https://www.python.org/downloads/windows/ and enable **Add Python to PATH**.
2. Open `desktop-v0.1` in File Explorer.
3. Double-click `build_windows.bat`.
4. After successful build, find `desktop-v0.1\dist\VXNQR.exe`.

To run without packaging: open Command Prompt in `desktop-v0.1`, run `py -3 -m pip install -r requirements.txt`, then `py -3 main.py`.

## Build Android APK

1. Install Android Studio and Android SDK Platform 35.
2. Open this repository's root folder (the folder containing `settings.gradle.kts`) in Android Studio.
3. Sync Gradle and build using **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Optional cloud build for both outputs

The workflow at `.github/workflows/build-all.yml` is configured to build a Windows executable on a Windows runner and a debug APK on an Ubuntu runner. Push the project contents to a GitHub repository, then use **Actions > Build VXNQR Desktop and Android > Run workflow**. The outputs appear as workflow artifacts. A GitHub account/repository and internet access are required.

## Project structure

- `desktop-v0.1/main.py`: Windows desktop dashboard, image import and report display.
- `desktop-v0.1/chart_screening.py`: conservative image pixel screening.
- `desktop-v0.1/build_windows.bat`: local Windows `.exe` packaging script.
- `.github/workflows/build-all.yml`: optional CI build for `.exe` and `.apk`.
- `app/src/main/java/com/vxnqr/`: existing Kotlin Android source.

## Shared-engine direction

The desktop and Android shells are separate at this stage. The next engineering milestone is to move the validated market-analysis domain into a shared, platform-neutral Kotlin module, then connect both UIs to the same evidence models and decision gate. Do not interpret the current image-color counts as market direction.

# Tattoo Fonts scaffold

Date: 2026-12-18

## Intent

Create a new Kotlin Multiplatform app at `/home/ghost/Documents/tattoofonts.kmp` so a tattoo-font product has a place to live. This task is the empty app that builds and opens. It is not the font catalog.

The person asked for a brand-new Kotlin Multiplatform app at that path, then set the package to `co.yamobil.tattoofonts`.

## Goals

- A git repo at `/home/ghost/Documents/tattoofonts.kmp`.
- Compose Multiplatform modules: `shared`, `androidApp`, `iosApp`, `desktopApp`.
- One shared screen. Title text: `Tattoo Fonts`. Under it, one line: `No fonts yet.`
- Android application id and namespace: `co.yamobil.tattoofonts`.
- Launcher label: `Tattoo Fonts`.
- Toolchain aligned with the machine's existing KMP app (Blueberry.kmp), so the Android SDK already on this Linux host matches:
  - Kotlin `2.4.10`
  - Compose Multiplatform `1.12.1`
  - Material3 `1.12.0-alpha03` (the Compose 1.12 line)
  - Android Gradle Plugin `9.1.0`
  - compileSdk `37` (minor `0`), minSdk `24`, targetSdk `36`
  - Gradle wrapper: same major the existing app uses if that wrapper is present; otherwise the current stable wrapper that AGP 9.1 requires
- Android entry: `co.yamobil.tattoofonts.MainActivity`, started with `adb shell am start -n co.yamobil.tattoofonts/.MainActivity`.
- Desktop entry opens the same shared screen in a window titled `Tattoo Fonts`.
- iOS sources exist and `:shared:compileKotlinIosArm64` compiles on this Linux host. Do not run an iOS simulator here.
- Proof it works: `./gradlew :androidApp:installDebug` on the USB Pixel, `adb shell pidof co.yamobil.tattoofonts` shows a pid, a UI dump contains `Tattoo Fonts` and `No fonts yet.`, and the desktop task starts a window (process up, then stop it).

## Non-goals

- Loading, listing, or previewing tattoo fonts.
- User-typed preview text.
- Navigation, a database, networking, accounts, or a backend.
- Copying Blueberry modules, wallet code, or its theme.
- ktlint, detekt, CI, or a README beyond a few lines naming the modules and the Android install command.
- Running or shipping iOS.

## Anti-goals

- An Android-only app.
- A fork of Blueberry.kmp.
- Claiming the app is running without `adb` evidence (`pidof` plus a dump that shows the two strings).

## Constraints

- Host is Linux. No iOS simulator builds.
- A Pixel is on USB. If `adb devices` shows nothing, stop and say so. Do not pretend it installed.
- Package, namespace, and application id are exactly `co.yamobil.tattoofonts`. Do not "fix" the spelling.
- Keep the project small. Default Material3. No extra libraries.

## Approaches

1. **Wizard-shaped Compose app, versions pinned to the existing KMP app.** Modules `shared` + `androidApp` + `iosApp` + `desktopApp`. Same Kotlin, Compose, and AGP as Blueberry so this machine already builds it. Empty title screen. **This is the one to build.** The person asked for multiplatform, named the path and the package, and did not reject this shape.
2. **Strip Blueberry.kmp down.** Same Gradle shape, but the tree is a wallet (many modules, vendor gitlinks, sync UI). Stripping it is more work and easier to get wrong than a new tree. Rejected.
3. **Android-only.** Fastest on the Pixel, but it is not multiplatform. Rejected.

## Decisions already made

- Path: `/home/ghost/Documents/tattoofonts.kmp` (person).
- Kind: Kotlin Multiplatform app (person).
- Package / application id / namespace: `co.yamobil.tattoofonts` (person).
- UI toolkit: Compose Multiplatform (builder call, because that is what "app" means in the other KMP repo on this machine).
- Targets: Android, iOS, and desktop (builder call). Android so it can be installed on the Pixel. iOS so the shared code is actually multiplatform and can be compiled here. Desktop so the screen can be opened on this Linux laptop.
- First screen copy: title `Tattoo Fonts`, body `No fonts yet.` (builder call). A catalog is out of scope.
- No SQL, no navigation library, no font assets (builder call). They are not needed to open a window.
- Display name `Tattoo Fonts` (builder call), separate from the package.

## Left to the builder

- Exact file layout inside those four modules, as long as the goals above hold.
- Gradle wrapper version, as long as AGP 9.1.0 runs.
- Material3 color scheme defaults.
- Window size on desktop.
- How the iOS Xcode project is generated, as long as shared iOS arm64 compiles on Linux and no simulator task is run.
- A short root README is optional. Do not write product docs.

## Done when

- The four modules exist and `./gradlew :shared:compileKotlinIosArm64 :androidApp:assembleDebug :desktopApp:assemble` succeeds. Desktop `run` is a separate check: start it, confirm the process, stop it.
- Pixel: `installDebug`, launch, `pidof` non-empty, dump shows `Tattoo Fonts` and `No fonts yet.`
- If no device is listed, report that and still leave a Debug APK that assembled. Do not invent a running app.

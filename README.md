# Clone — Android Work Profile Manager (MVP)

Clone is an Android Device Policy Controller (DPC) prototype. It creates an Android managed work profile and provides a photo-import screen inside that profile.

## What this first build does

- Checks whether the device supports Android managed profiles.
- Starts Android's official managed-profile provisioning flow.
- Names the managed profile **Clone**.
- Adds narrowly-scoped cross-profile image-intent routes for the personal-profile image picker and Gallery sharing.
- Lets the user select one or more personal images from the work-profile copy of Clone.
- Copies only selected images into Clone's private work-profile app storage.
- Provides a **Share** action for each imported photo, using a temporary, read-only content URI to pass it to another app in the work profile.
- Supports the alternative **Personal Gallery → Share → Clone** flow.
- Lets the user remove imported work-profile copies without touching the personal originals.

## Important limitations

- Clone does not silently browse, index, or read the personal gallery. Android profile isolation is intentional. Photos enter the work profile only after the user selects or shares them.
- This is an MVP, not a full Island replacement. It does not yet include app pausing/freezing, bulk app management, a custom launcher, or managed Google Play integration.
- Work-profile provisioning is controlled by the Android device and its manufacturer. The device must support `FEATURE_MANAGED_USERS`, must not already have a conflicting work profile, and Android must permit provisioning.
- The Android 8.1 target is supported by the app's minimum SDK (API 26), but cross-profile picker behavior depends on the device's Android build and Gallery/DocumentsUI implementation. If the picker does not cross profiles on a particular device, use **Gallery → Share → Clone** where the system offers it.

## Build with GitHub Actions (no Android Studio required)

1. Create a new GitHub repository named `Clone`.
2. Upload the contents of this folder to the repository root (the `.github` folder must remain included).
3. Open the repository's **Actions** tab.
4. Run **Build Clone APK**, or push a commit to `main`/`master`.
5. Open the completed workflow run and download the `Clone-debug-apk` artifact.
6. Extract `app-debug.apk` and install it on the Android device. Allow installation from the source you used to download it, if Android asks.

The workflow builds with Java 17, Android SDK 35, and Gradle 8.9. The APK is a debug build for testing, not a Play Store release.

## First-device test

1. Install and open Clone in the personal profile.
2. Tap **Create work profile** and follow the Android setup screens.
3. After setup, find the second Clone icon with the briefcase badge and open it.
4. Tap **Choose photos** and select one or more images.
5. Confirm the images appear under **Imported photos**.
6. Tap **Share** under a photo and choose a destination app carrying the work-profile badge. The selected app receives temporary read access to that photo.

## Package details

- Application ID: `app.clone.workprofile`
- Minimum Android: 8.0 (API 26)
- Compile SDK: 35
- Target SDK: 28 (chosen for this first compatibility-focused prototype)
- Language: Java
- External runtime libraries: AndroidX Core (for secure FileProvider sharing)

## Privacy model

The app requests no broad storage permission, no contacts permission, and no network permission. The system picker grants access to the selected content URI; Clone copies the selected bytes into its private app directory in the managed profile. The Share action grants a destination work app temporary read access to the chosen copy. Removing an imported item deletes only the Clone-side copy.

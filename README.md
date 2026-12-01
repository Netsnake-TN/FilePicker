# Expressive FilePicker for Sketchware Pro

A Material 3 Expressive file and folder picker for Android, built as a standalone library for
[Sketchware Pro](https://github.com/Sketchware-Pro/Sketchware-Pro).

The library provides a ready-to-use `DialogFragment` with expressive theming, breadcrumbs, search,
sorting, list/grid layouts, file previews, and a configurable `FilePickerOptions` builder. The
repository also contains a sample app (`:sample`) and the publishable library module (`:filepicker`).

## Features

- File, folder, or mixed selection with single and multiple modes
- List and grid layouts with expressive Material 3 buttons and icons
- Search, including optional recursive search
- Sorting by name, size, and modification date
- Breadcrumb navigation and home-directory boundary
- File icons, image/video previews, and archive icon fallback
- Dynamic Colors / Material 3 Expressive themes
- Expressive pull-to-refresh
- Optional persistence of last directory, layout, and sort order

## Installation

Add JitPack to your repositories:

```gradle
repositories {
    google()
    mavenCentral()
    maven { url "https://jitpack.io" }
}
```

Add the dependency:

```gradle
dependencies {
    implementation "com.github.Netsnake-TN:FilePicker:1.0.0"
}
```

The JitPack repository is required because the library uses another JitPack-hosted dependency.

## Usage

```java
FilePickerOptions options = new FilePickerOptions.Builder()
        .title("Select a file")
        .selectionMode(FilePickerOptions.SelectionMode.FILE)
        .multipleSelection(false)
        .showCreateFolderButton(true)
        .build();

FilePickerDialogFragment picker = FilePickerDialogFragment.newInstance(options);
picker.show(getSupportFragmentManager(), "file_picker");
```

Implement `FilePickerCallback` and pass it to the constructor if you want direct callbacks:

```java
FilePickerDialogFragment picker = new FilePickerDialogFragment(options, callback);
```

Results are also delivered through the Fragment Result API under
`FilePickerDialogFragment.RESULT_REQUEST_KEY`:

```java
getSupportFragmentManager().setFragmentResultListener(
        FilePickerDialogFragment.RESULT_REQUEST_KEY,
        this,
        (key, result) -> {
            if (result.getBoolean("cancelled")) return;
            ArrayList<String> paths = result.getStringArrayList("paths");
            // handle selected absolute paths
        });
```

### Permissions

The host app is responsible for storage permissions. On Android 11+ (API 30+), apps that need
broad filesystem access should handle `MANAGE_EXTERNAL_STORAGE`.

## Modules

| Module | Purpose |
| --- | --- |
| `:filepicker` | Publishable Android library (`com.expressive.filepicker`) |
| `:sample` | Demo app (`com.expressive.filepicker.sample`) |

Only the `:filepicker` module is published.

## Build

```sh
./gradlew assembleDebug
./gradlew :filepicker:assembleRelease
./gradlew :filepicker:testDebugUnitTest
```

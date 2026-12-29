# Expressive FilePicker for Sketchware Pro

A Material 3 Expressive file and folder picker for Android, built as a standalone library for
[Sketchware Pro](https://github.com/Sketchware-Pro/Sketchware-Pro).

The library provides a ready-to-use `DialogFragment` with expressive theming, breadcrumbs, search,
sorting, list/grid layouts, file previews, and a configurable `FilePickerOptions` builder. It is
designed for fast browsing of large directories and integrates with Sketchware Pro's project
backups (`.swb` files get their own thumbnail). The repository also contains a sample app
(`:sample`) and the publishable library module (`:filepicker`).

## Features

- File, folder, or mixed selection with single and multiple modes
- Select-all action that switches to "Deselect All" as soon as anything is selected
- List and grid layouts with expressive Material 3 buttons and icons
- Search, including optional recursive search, which can be disabled entirely
- Sorting by name, size, and modification date, with folders-first or files-first ordering
- Optional display of hidden files
- Breadcrumb navigation and a home-directory boundary
- File icons, image/video previews, archive icon fallback, and `.swb` backup thumbnails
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
    implementation "com.github.Netsnake-TN:FilePicker:1.0.4"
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

### Options

All options are available on `FilePickerOptions.Builder`:

| Builder method | Default | Description |
| --- | --- | --- |
| `selectionMode(...)` | `FILE` | `FILE`, `FOLDER`, or `BOTH` |
| `extensions(...)` | none | Filter by file extension (leading dots are normalized away) |
| `multipleSelection(boolean)` | `false` | Allow selecting more than one item |
| `title(String)` | — | Dialog title |
| `initialDirectory(String)` | external storage | Where the picker opens |
| `lockToInitialDirectory(boolean)` | `false` | Prevent navigating above the initial directory |
| `layoutStyle(...)` | `LIST` | `LIST` or `GRID` |
| `sortBy(...)` | `NAME_ASC` | `NAME_*`, `SIZE_*`, `DATE_MODIFIED_*` |
| `showSortOption(boolean)` | `true` | Show the sort control |
| `foldersFirst(boolean)` | `true` | Show directories before files |
| `showHiddenFiles(boolean)` | `true` | Include dot-files and dot-folders |
| `searchEnabled(boolean)` | `true` | Show the search button and allow search shortcuts |
| `showActionBar(boolean)` | `true` | Show the action bar with selection/sort/layout controls |
| `showFolderInfo(boolean)` | `true` | Show folder contents information |
| `showCreateFolderButton(boolean)` | `false` | Allow creating folders |
| `rememberLastDirectory(boolean)` | `false` | Reopen the last visited directory (per `preferenceKey`; skipped when `initialDirectory` is set) |
| `persistPreferences(boolean)` | `false` | Save layout and sort choices made inside the picker between sessions |
| `preferenceKey(String)` | — | Namespace the remembered last directory for this picker |

### Callbacks

`FilePickerCallback` provides `onFileSelected(File)`, `onFilesSelected(List<File>)`,
`onFileSelectionCancelled()`, and `onPickerCancelled()`.

### Permissions

The host app is responsible for storage permissions. On Android 11+ (API 30+), apps that need
broad filesystem access should handle `MANAGE_EXTERNAL_STORAGE`. The library requests legacy
`READ_EXTERNAL_STORAGE` where applicable and provides a permission rationale in the dialog.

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

package com.expressive.filepicker.sample;

import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.FragmentResultListener;
import com.expressive.filepicker.FilePickerDialogFragment;
import com.expressive.filepicker.FilePickerOptions;
import com.expressive.filepicker.callbacks.FilePickerCallback;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
  private static final String PICKER_RESULT_KEY = "file_picker_result";
  private FilePickerDialogFragment currentDialog;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    getSupportFragmentManager()
        .setFragmentResultListener(
            PICKER_RESULT_KEY,
            this,
            new FragmentResultListener() {
              @Override
              public void onFragmentResult(String key, Bundle result) {
                if (result.getBoolean("cancelled")) {
                  Toast.makeText(MainActivity.this, "Picker cancelled", Toast.LENGTH_SHORT).show();
                  return;
                }
                ArrayList<String> paths = result.getStringArrayList("paths");
                if (paths == null || paths.isEmpty()) {
                  return;
                }
                int fileCount = 0;
                int folderCount = 0;
                StringBuilder sb = new StringBuilder();
                for (String path : paths) {
                  File file = new File(path);
                  if (file.isDirectory()) {
                    folderCount++;
                  } else {
                    fileCount++;
                  }
                  sb.append("• ").append(file.getName()).append("\n");
                }
                sb.append("\nSummary: ")
                    .append(fileCount)
                    .append(" file(s), ")
                    .append(folderCount)
                    .append(" folder(s)");
                showResult(sb.toString(), paths.size(), fileCount, folderCount);
              }
            });
    FilePickerDialogFragment restored =
        (FilePickerDialogFragment) getSupportFragmentManager().findFragmentByTag("file_picker");
    if (restored != null) {
      this.currentDialog = restored;
      restored.setCallback(new FilePickerCallback() {});
    }
    setContentView(R.layout.activity_main);
    Toolbar toolbar = (Toolbar) findViewById(R.id.toolbar);
    setSupportActionBar(toolbar);
    toolbar.setTitle(getString(R.string.app_name));
    WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
    View rootView = findViewById(R.id.rootView);
    final View appBarLayout = findViewById(R.id.app_bar_layout);
    ViewCompat.setOnApplyWindowInsetsListener(
        rootView,
        new OnApplyWindowInsetsListener() {
          @Override
          public final WindowInsetsCompat onApplyWindowInsets(
              View view, WindowInsetsCompat windowInsetsCompat) {
            return MainActivity.handleGetInsets(appBarLayout, view, windowInsetsCompat);
          }
        });
    Button fullPickerButton = (Button) findViewById(R.id.fullPickerButton);
    Button pickSingleFileButton = (Button) findViewById(R.id.pickSingleFileButton);
    Button pickSingleFolderButton = (Button) findViewById(R.id.pickSingleFolderButton);
    Button pickMultipleFilesButton = (Button) findViewById(R.id.pickMultipleFilesButton);
    Button pickMultipleFoldersButton = (Button) findViewById(R.id.pickMultipleFoldersButton);
    Button pickMixedButton = (Button) findViewById(R.id.pickMixedButton);
    Button pickMixedNoActionBarButton = (Button) findViewById(R.id.pickMixedNoActionBarButton);
    Button pickImagesButton = (Button) findViewById(R.id.pickImagesButton);
    Button pickJavaKotlinButton = (Button) findViewById(R.id.pickJavaKotlinButton);
    Button pickDocumentsButton = (Button) findViewById(R.id.pickDocumentsButton);
    Button pickSketchwareBackupButton = (Button) findViewById(R.id.pickSketchwareBackupButton);
    fullPickerButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowFullPickerBottomSheet(view);
          }
        });
    pickSingleFileButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowSingleFilePicker(view);
          }
        });
    pickSingleFolderButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowSingleFolderPicker(view);
          }
        });
    pickMultipleFilesButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowMultipleFilesPicker(view);
          }
        });
    pickMultipleFoldersButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowMultipleFoldersPicker(view);
          }
        });
    pickMixedButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowMixedPicker(view);
          }
        });
    pickMixedNoActionBarButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowMixedNoActionBarPicker(view);
          }
        });
    pickImagesButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowImagesPicker(view);
          }
        });
    pickJavaKotlinButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowJavaKotlinPicker(view);
          }
        });
    pickDocumentsButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowDocumentsPicker(view);
          }
        });
    pickSketchwareBackupButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowSketchwareBackupPicker(view);
          }
        });
  }

  static WindowInsetsCompat handleGetInsets(View appBarLayout, View v, WindowInsetsCompat insets) {
    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
    if (appBarLayout != null) {
      appBarLayout.setPadding(0, systemBars.top, 0, 0);
    }
    v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
    return insets;
  }

  void handleShowFullPickerBottomSheet(View v) {
    showFullPickerBottomSheet();
  }

  void handleShowSingleFilePicker(View v) {
    showSingleFilePicker();
  }

  void handleShowSingleFolderPicker(View v) {
    showSingleFolderPicker();
  }

  void handleShowMultipleFilesPicker(View v) {
    showMultipleFilesPicker();
  }

  void handleShowMultipleFoldersPicker(View v) {
    showMultipleFoldersPicker();
  }

  void handleShowMixedPicker(View v) {
    showMixedPicker();
  }

  void handleShowMixedNoActionBarPicker(View v) {
    showMixedNoActionBarPicker();
  }

  void handleShowImagesPicker(View v) {
    showImagesPicker();
  }

  void handleShowJavaKotlinPicker(View v) {
    showJavaKotlinPicker();
  }

  void handleShowDocumentsPicker(View v) {
    showDocumentsPicker();
  }

  void handleShowSketchwareBackupPicker(View v) {
    showSketchwareBackupPicker();
  }

  private void showFullPickerBottomSheet() {
    final BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
    View sheetView =
        getLayoutInflater().inflate(R.layout.bottom_sheet_full_picker, (ViewGroup) null);
    bottomSheetDialog.setContentView(sheetView);
    final MaterialSwitch switchShowActionBar =
        (MaterialSwitch) sheetView.findViewById(R.id.switchShowActionBar);
    final MaterialSwitch switchMultipleSelection =
        (MaterialSwitch) sheetView.findViewById(R.id.switchMultipleSelection);
    final MaterialSwitch switchShowSortOption =
        (MaterialSwitch) sheetView.findViewById(R.id.switchShowSortOption);
    final MaterialSwitch switchShowFolderInfo =
        (MaterialSwitch) sheetView.findViewById(R.id.switchShowFolderInfo);
    final MaterialSwitch switchShowCreateFolder =
        (MaterialSwitch) sheetView.findViewById(R.id.switchShowCreateFolder);
    final MaterialSwitch switchRememberLastDir =
        (MaterialSwitch) sheetView.findViewById(R.id.switchRememberLastDir);
    final MaterialSwitch switchPersistPreferences =
        (MaterialSwitch) sheetView.findViewById(R.id.switchPersistPreferences);
    final MaterialSwitch switchLockToInitialDir =
        (MaterialSwitch) sheetView.findViewById(R.id.switchLockToInitialDir);
    final TextInputLayout tilInitialDirectory =
        (TextInputLayout) sheetView.findViewById(R.id.tilInitialDirectory);
    final TextInputEditText etInitialDirectory =
        (TextInputEditText) sheetView.findViewById(R.id.etInitialDirectory);
    final ChipGroup chipGroupSelectionMode =
        (ChipGroup) sheetView.findViewById(R.id.chipGroupSelectionMode);
    final ChipGroup chipGroupLayoutStyle =
        (ChipGroup) sheetView.findViewById(R.id.chipGroupLayoutStyle);
    final ChipGroup chipGroupSortBy = (ChipGroup) sheetView.findViewById(R.id.chipGroupSortBy);
    Button btnOpenPicker = (Button) sheetView.findViewById(R.id.btnOpenPicker);
    final View tvSortOptionHint = sheetView.findViewById(R.id.tvSortOptionHint);
    final View tvCreateFolderHint = sheetView.findViewById(R.id.tvCreateFolderHint);
    final View tvLayoutStyleHint = sheetView.findViewById(R.id.tvLayoutStyleHint);
    final View tvSortByHint = sheetView.findViewById(R.id.tvSortByHint);
    final View tvLayoutStyleLabel = sheetView.findViewById(R.id.tvLayoutStyleLabel);
    final View tvSortByLabel = sheetView.findViewById(R.id.tvSortByLabel);
    switchLockToInitialDir.setOnCheckedChangeListener(
        new CompoundButton.OnCheckedChangeListener() {
          @Override
          public final void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            tilInitialDirectory.setEnabled(isChecked);
          }
        });
    switchShowActionBar.setOnCheckedChangeListener(
        new CompoundButton.OnCheckedChangeListener() {
          @Override
          public final void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            MainActivity.handleSetEnabled(
                switchShowSortOption,
                tvSortOptionHint,
                chipGroupLayoutStyle,
                chipGroupSortBy,
                tvLayoutStyleHint,
                tvSortByHint,
                tvLayoutStyleLabel,
                tvSortByLabel,
                buttonView,
                isChecked);
          }
        });
    chipGroupSelectionMode.setOnCheckedStateChangeListener(
        new ChipGroup.OnCheckedStateChangeListener() {
          @Override
          public final void onCheckedChanged(ChipGroup chipGroup, List list) {
            MainActivity.handleContains(
                switchShowCreateFolder, tvCreateFolderHint, chipGroup, list);
          }
        });
    btnOpenPicker.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleGetCheckedChipId(
                chipGroupSelectionMode,
                chipGroupLayoutStyle,
                chipGroupSortBy,
                switchMultipleSelection,
                switchShowActionBar,
                switchShowSortOption,
                switchShowFolderInfo,
                switchShowCreateFolder,
                switchRememberLastDir,
                switchPersistPreferences,
                switchLockToInitialDir,
                etInitialDirectory,
                bottomSheetDialog,
                view);
          }
        });
    bottomSheetDialog.show();
  }

  static void handleSetEnabled(
      MaterialSwitch switchShowSortOption,
      View tvSortOptionHint,
      ChipGroup chipGroupLayoutStyle,
      ChipGroup chipGroupSortBy,
      View tvLayoutStyleHint,
      View tvSortByHint,
      View tvLayoutStyleLabel,
      View tvSortByLabel,
      CompoundButton buttonView,
      boolean isChecked) {
    switchShowSortOption.setEnabled(isChecked);
    tvSortOptionHint.setVisibility(isChecked ? 8 : 0);
    for (int i = 0; i < chipGroupLayoutStyle.getChildCount(); i++) {
      chipGroupLayoutStyle.getChildAt(i).setEnabled(isChecked);
    }
    for (int i2 = 0; i2 < chipGroupSortBy.getChildCount(); i2++) {
      chipGroupSortBy.getChildAt(i2).setEnabled(isChecked);
    }
    tvLayoutStyleHint.setVisibility(isChecked ? 8 : 0);
    tvSortByHint.setVisibility(isChecked ? 8 : 0);
    tvLayoutStyleLabel.setEnabled(isChecked);
    tvSortByLabel.setEnabled(isChecked);
  }

  static void handleContains(
      MaterialSwitch switchShowCreateFolder,
      View tvCreateFolderHint,
      ChipGroup group,
      List checkedIds) {
    boolean isFileMode = checkedIds.contains(Integer.valueOf(R.id.chipModeFile));
    switchShowCreateFolder.setEnabled(!isFileMode);
    tvCreateFolderHint.setVisibility(isFileMode ? 0 : 8);
    if (isFileMode) {
      switchShowCreateFolder.setChecked(false);
    }
  }

  void handleGetCheckedChipId(
      ChipGroup chipGroupSelectionMode,
      ChipGroup chipGroupLayoutStyle,
      ChipGroup chipGroupSortBy,
      MaterialSwitch switchMultipleSelection,
      MaterialSwitch switchShowActionBar,
      MaterialSwitch switchShowSortOption,
      MaterialSwitch switchShowFolderInfo,
      MaterialSwitch switchShowCreateFolder,
      MaterialSwitch switchRememberLastDir,
      MaterialSwitch switchPersistPreferences,
      MaterialSwitch switchLockToInitialDir,
      TextInputEditText etInitialDirectory,
      BottomSheetDialog bottomSheetDialog,
      View v) {
    FilePickerOptions.SelectionMode selectionMode = FilePickerOptions.SelectionMode.FILE;
    int selectionChipId = chipGroupSelectionMode.getCheckedChipId();
    if (selectionChipId == R.id.chipModeFolder) {
      selectionMode = FilePickerOptions.SelectionMode.FOLDER;
    } else if (selectionChipId == R.id.chipModeBoth) {
      selectionMode = FilePickerOptions.SelectionMode.BOTH;
    }
    FilePickerOptions.LayoutStyle layoutStyle = FilePickerOptions.LayoutStyle.LIST;
    int layoutChipId = chipGroupLayoutStyle.getCheckedChipId();
    if (layoutChipId == R.id.chipLayoutGrid) {
      layoutStyle = FilePickerOptions.LayoutStyle.GRID;
    }
    FilePickerOptions.SortBy sortBy = FilePickerOptions.SortBy.NAME_ASC;
    int sortChipId = chipGroupSortBy.getCheckedChipId();
    if (sortChipId == R.id.chipSortNameDesc) {
      sortBy = FilePickerOptions.SortBy.NAME_DESC;
    } else if (sortChipId == R.id.chipSortSizeAsc) {
      sortBy = FilePickerOptions.SortBy.SIZE_ASC;
    } else if (sortChipId == R.id.chipSortSizeDesc) {
      sortBy = FilePickerOptions.SortBy.SIZE_DESC;
    } else if (sortChipId == R.id.chipSortDateAsc) {
      sortBy = FilePickerOptions.SortBy.DATE_MODIFIED_ASC;
    } else if (sortChipId == R.id.chipSortDateDesc) {
      sortBy = FilePickerOptions.SortBy.DATE_MODIFIED_DESC;
    }
    FilePickerOptions.Builder builder =
        new FilePickerOptions.Builder()
            .selectionMode(selectionMode)
            .multipleSelection(switchMultipleSelection.isChecked())
            .showActionBar(switchShowActionBar.isChecked())
            .showSortOption(switchShowSortOption.isChecked())
            .showFolderInfo(switchShowFolderInfo.isChecked())
            .showCreateFolderButton(switchShowCreateFolder.isChecked())
            .rememberLastDirectory(switchRememberLastDir.isChecked())
            .persistPreferences(switchPersistPreferences.isChecked())
            .layoutStyle(layoutStyle)
            .sortBy(sortBy);
    if (switchLockToInitialDir.isChecked()) {
      String path =
          etInitialDirectory.getText() != null
              ? etInitialDirectory.getText().toString().trim()
              : "";
      if (!path.isEmpty()) {
        builder.initialDirectory(path).lockToInitialDirectory(true);
      }
    }
    bottomSheetDialog.dismiss();
    showDialog(builder.build());
  }

  private void showSingleFilePicker() {
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .selectionMode(FilePickerOptions.SelectionMode.FILE)
            .multipleSelection(false)
            .title("Pick a Single File")
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .build();
    showDialog(options);
  }

  private void showSingleFolderPicker() {
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .selectionMode(FilePickerOptions.SelectionMode.FOLDER)
            .multipleSelection(false)
            .title("Pick a Single Folder")
            .showCreateFolderButton(true)
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .build();
    showDialog(options);
  }

  private void showMultipleFilesPicker() {
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .selectionMode(FilePickerOptions.SelectionMode.FILE)
            .multipleSelection(true)
            .title("Pick Multiple Files")
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .build();
    showDialog(options);
  }

  private void showMultipleFoldersPicker() {
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .selectionMode(FilePickerOptions.SelectionMode.FOLDER)
            .multipleSelection(true)
            .title("Pick Multiple Folders")
            .showCreateFolderButton(true)
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .build();
    showDialog(options);
  }

  private void showMixedPicker() {
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .selectionMode(FilePickerOptions.SelectionMode.BOTH)
            .multipleSelection(true)
            .title("Pick Files and Folders")
            .showCreateFolderButton(true)
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .build();
    showDialog(options);
  }

  private void showMixedNoActionBarPicker() {
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .selectionMode(FilePickerOptions.SelectionMode.BOTH)
            .multipleSelection(true)
            .title("Mixed (No Action Bar)")
            .showActionBar(false)
            .showCreateFolderButton(true)
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .build();
    showDialog(options);
  }

  private void showImagesPicker() {
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .selectionMode(FilePickerOptions.SelectionMode.FILE)
            .multipleSelection(true)
            .extensions("jpg", "jpeg", "png", "gif", "webp")
            .title("Pick Images")
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .build();
    showDialog(options);
  }

  private void showJavaKotlinPicker() {
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .selectionMode(FilePickerOptions.SelectionMode.FILE)
            .multipleSelection(true)
            .extensions("java", "kt")
            .title("Pick Java/Kotlin Files")
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .build();
    showDialog(options);
  }

  private void showDocumentsPicker() {
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .selectionMode(FilePickerOptions.SelectionMode.FILE)
            .multipleSelection(true)
            .extensions("pdf", "txt", "doc", "docx")
            .title("Pick Documents")
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .build();
    showDialog(options);
  }

  private void showSketchwareBackupPicker() {
    File externalStorageDir = Environment.getExternalStorageDirectory();
    String initialDir = "/";
    if (externalStorageDir != null) {
      File sketchwareBackups = new File(externalStorageDir, ".sketchware/backups");
      initialDir = sketchwareBackups.getAbsolutePath();
    }
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .selectionMode(FilePickerOptions.SelectionMode.FILE)
            .multipleSelection(false)
            .extensions("swb")
            .title("Pick Sketchware Backup")
            .showFolderInfo(true)
            .initialDirectory(initialDir)
            .lockToInitialDirectory(true)
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .build();
    showDialog(options);
  }

  private void showDialog(FilePickerOptions options) {
    FilePickerCallback callback =
        new FilePickerCallback() {
          @Override
          public void onFileSelected(File file) {
            MainActivity.this.showResult(
                (file.isDirectory() ? "Folder" : "File") + " Selected:\n" + file.getAbsolutePath(),
                1,
                !file.isDirectory() ? 1 : 0,
                file.isDirectory() ? 1 : 0);
          }

          @Override
          public void onFilesSelected(List<File> files) {
            StringBuilder sb = new StringBuilder();
            sb.append(files.size()).append(" item(s) selected:\n\n");
            int fileCount = 0;
            int folderCount = 0;
            for (File file : files) {
              if (file.isDirectory()) {
                folderCount++;
              } else {
                fileCount++;
              }
              sb.append("• ").append(file.getName()).append("\n");
              sb.append("  ").append(file.getAbsolutePath()).append("\n\n");
            }
            sb.append("Summary: ")
                .append(fileCount)
                .append(" file(s), ")
                .append(folderCount)
                .append(" folder(s)");
            MainActivity.this.showResult(sb.toString(), files.size(), fileCount, folderCount);
          }

          @Override
          public boolean onFileSelectionCancelled() {
            return true;
          }

          @Override
          public void onPickerCancelled() {
            Toast.makeText(MainActivity.this, "Picker cancelled", 0).show();
          }
        };
    if (this.currentDialog != null) {
      this.currentDialog.dismiss();
    }
    this.currentDialog = new FilePickerDialogFragment(options, callback);
    this.currentDialog.show(getSupportFragmentManager(), "file_picker");
  }

  public void showResult(String result, int count, int fileCount, int folderCount) {
    Intent intent = new Intent(this, (Class<?>) ResultActivity.class);
    intent.putExtra("result", result);
    intent.putExtra("count", count);
    intent.putExtra("file_count", fileCount);
    intent.putExtra("folder_count", folderCount);
    startActivity(intent);
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();
    if (this.currentDialog != null) {
      this.currentDialog.dismiss();
      this.currentDialog = null;
    }
  }
}

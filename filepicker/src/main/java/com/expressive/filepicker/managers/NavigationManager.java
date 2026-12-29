package com.expressive.filepicker.managers;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import com.expressive.filepicker.FilePickerOptions;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class NavigationManager {
  private static final String KEY_LAST_DIRECTORY = "last_directory";
  private static final String PREFS_NAME = "FilePickerPrefs";
  private File currentDirectory;
  private final FilePickerOptions options;
  private final SharedPreferences sharedPreferences;

  public NavigationManager(Context context, FilePickerOptions options) {
    this.options = options;
    this.sharedPreferences = context.getSharedPreferences(PREFS_NAME, 0);
    initializeCurrentDirectory();
  }

  public static String getLastDirectoryKey(FilePickerOptions options) {
    String key = options != null ? options.getPreferenceKey() : null;
    if (key == null || key.trim().isEmpty()) {
      return KEY_LAST_DIRECTORY;
    }
    return KEY_LAST_DIRECTORY + ":" + key.trim();
  }

  public static boolean canRememberDirectory(FilePickerOptions options) {
    if (options == null || !options.isRememberLastDirectory()) {
      return false;
    }
    String initialDirectory = options.getInitialDirectory();
    return initialDirectory == null || initialDirectory.trim().isEmpty();
  }

  private void initializeCurrentDirectory() {
    if (this.options.getInitialDirectory() != null) {
      this.currentDirectory = new File(this.options.getInitialDirectory());
      return;
    }
    if (canRememberDirectory(this.options)) {
      String lastDir = this.sharedPreferences.getString(getLastDirectoryKey(this.options), null);
      if (lastDir != null && new File(lastDir).exists() && new File(lastDir).canRead()) {
        this.currentDirectory = new File(lastDir);
        return;
      }
    }
    File externalStorageDir = Environment.getExternalStorageDirectory();
    this.currentDirectory = externalStorageDir != null ? externalStorageDir : new File("/");
  }

  public File getCurrentDirectory() {
    return this.currentDirectory;
  }

  public void setCurrentDirectory(File directory) {
    if (directory != null && directory.exists() && directory.canRead()) {
      this.currentDirectory = directory;
      saveLastDirectory();
    }
  }

  public boolean navigateUp() {
    File parentDir = this.currentDirectory.getParentFile();
    if (parentDir == null || !parentDir.canRead()) {
      return false;
    }
    this.currentDirectory = parentDir;
    if (this.options.isRememberLastDirectory()) {
      saveLastDirectory();
    }
    return true;
  }

  public boolean navigateTo(File directory) {
    if (!directory.canRead()) {
      return false;
    }
    this.currentDirectory = directory;
    if (this.options.isRememberLastDirectory()) {
      saveLastDirectory();
    }
    return true;
  }

  public List<File> listFiles() {
    List<File> files = new ArrayList<File>();
    File[] filesArray = this.currentDirectory.listFiles();
    if (filesArray != null) {
      for (File file : filesArray) {
        files.add(file);
      }
    }
    return files;
  }

  public List<File> filterFiles(List<File> files) {
    List<File> filteredFiles = new ArrayList<File>();
    for (File file : files) {
      if (shouldIncludeFile(file)) {
        filteredFiles.add(file);
      }
    }
    return filteredFiles;
  }

  private boolean shouldIncludeFile(File file) {
    if (!this.options.isShowHiddenFiles() && file.getName().startsWith(".")) {
      return false;
    }
    switch (this.options.getSelectionMode()) {
      case FOLDER:
        return file.isDirectory();
      case BOTH:
        if (this.options.getExtensions().length == 0 || file.isDirectory()) {
          return true;
        }
        for (String ext : this.options.getExtensions()) {
          if (file.getName()
              .toLowerCase(Locale.getDefault())
              .endsWith("." + ext.toLowerCase(Locale.getDefault()))) {
            return true;
          }
        }
        return false;
      case FILE:
        if (this.options.getExtensions().length == 0 || file.isDirectory()) {
          return true;
        }
        for (String ext2 : this.options.getExtensions()) {
          if (file.getName()
              .toLowerCase(Locale.getDefault())
              .endsWith("." + ext2.toLowerCase(Locale.getDefault()))) {
            return true;
          }
        }
        return false;
      default:
        return true;
    }
  }

  public boolean createFolder(String folderName) {
    File newFolder = new File(this.currentDirectory, folderName);
    if (newFolder.exists() || !newFolder.mkdirs()) {
      return false;
    }
    this.currentDirectory = newFolder;
    if (this.options.isRememberLastDirectory()) {
      saveLastDirectory();
    }
    return true;
  }

  public boolean isValidPath(String path) {
    if (path == null || path.trim().isEmpty()) {
      return false;
    }
    File file = new File(path);
    return file.exists() && file.canRead();
  }

  public void saveLastDirectory() {
    if (this.currentDirectory != null && canRememberDirectory(this.options)) {
      this.sharedPreferences
          .edit()
          .putString(getLastDirectoryKey(this.options), this.currentDirectory.getAbsolutePath())
          .apply();
    }
  }

  public void cleanup() {
    saveLastDirectory();
  }
}

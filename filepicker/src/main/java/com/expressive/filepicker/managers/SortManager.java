package com.expressive.filepicker.managers;

import android.util.Log;
import com.expressive.filepicker.FilePickerOptions;
import java.io.File;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class SortManager {
  private final FilePickerOptions options;

  public SortManager(FilePickerOptions options) {
    this.options = options;
  }

  public void sortFiles(List<File> files) {
    if (files == null || files.isEmpty()) {
      return;
    }
    try {
      Collections.sort(
          files,
          new Comparator() {
            @Override
            public final int compare(Object left, Object right) {
              return compareFilesWithDirectoriesFirst((File) left, (File) right);
            }
          });
    } catch (Exception e) {
      Log.e("FilePicker", "Error sorting files: " + e.getMessage());
      Collections.sort(
          files,
          new Comparator() {
            @Override
            public final int compare(Object left, Object right) {
              return SortManager.compareFilesByName((File) left, (File) right);
            }
          });
    }
  }

  int compareFilesWithDirectoriesFirst(File f1, File f2) {
    if (f1 == null || f2 == null) {
      return 0;
    }
    boolean f1IsDir = f1.isDirectory();
    boolean f2IsDir = f2.isDirectory();
    if (f1IsDir != f2IsDir) {
      return this.options.isFoldersFirst() ? (f2IsDir ? 1 : -1) : (f1IsDir ? 1 : -1);
    }
    switch (this.options.getSortBy()) {
      case NAME_ASC:
        return f1.getName().toLowerCase().compareTo(f2.getName().toLowerCase());
      case NAME_DESC:
        return f2.getName().toLowerCase().compareTo(f1.getName().toLowerCase());
      case SIZE_ASC:
        return Long.compare(f1.length(), f2.length());
      case SIZE_DESC:
        return Long.compare(f2.length(), f1.length());
      case DATE_MODIFIED_ASC:
        return Long.compare(f1.lastModified(), f2.lastModified());
      case DATE_MODIFIED_DESC:
        return Long.compare(f2.lastModified(), f1.lastModified());
      default:
        return f1.getName().toLowerCase().compareTo(f2.getName().toLowerCase());
    }
  }

  static int compareFilesByName(File f1, File f2) {
    if (f1 == null || f2 == null) {
      return 0;
    }
    return f1.getName().toLowerCase().compareTo(f2.getName().toLowerCase());
  }
}

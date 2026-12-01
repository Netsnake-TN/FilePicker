package com.expressive.filepicker.callbacks;

import java.io.File;
import java.util.List;

public abstract class FilePickerCallback {
  public void onFileSelected(File file) {}

  public void onFilesSelected(List<File> files) {}

  public boolean onFileSelectionCancelled() {
    return true;
  }

  public void onPickerCancelled() {}
}

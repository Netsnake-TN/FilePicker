package com.expressive.filepicker;

import java.io.Serializable;
import java.util.regex.Pattern;

public class FilePickerOptions implements Serializable {
  private static final long serialVersionUID = 1L;
  private static final Pattern EXTENSION_PATTERN = Pattern.compile("^[a-zA-Z0-9]{1,10}$");
  private String initialDirectory;
  private String title;
  private SelectionMode selectionMode = SelectionMode.FILE;
  private String[] extensions = new String[0];
  private boolean multipleSelection = false;
  private SortBy sortBy = SortBy.NAME_ASC;
  private boolean showSortOption = true;
  private boolean showCreateFolderButton = false;
  private boolean showFolderInfo = true;
  private boolean showActionBar = true;
  private boolean searchEnabled = true;
  private boolean foldersFirst = true;
  private boolean showHiddenFiles = true;
  private LayoutStyle layoutStyle = LayoutStyle.LIST;
  private boolean rememberLastDirectory = false;
  private boolean persistPreferences = false;
  private boolean lockToInitialDirectory = false;
  private String preferenceKey;

  public enum LayoutStyle {
    LIST,
    GRID
  }

  public enum SelectionMode {
    FILE,
    FOLDER,
    BOTH
  }

  public enum SortBy {
    NAME_ASC,
    NAME_DESC,
    SIZE_ASC,
    SIZE_DESC,
    DATE_MODIFIED_ASC,
    DATE_MODIFIED_DESC
  }

  public SelectionMode getSelectionMode() {
    return this.selectionMode;
  }

  public void setSelectionMode(SelectionMode selectionMode) {
    this.selectionMode = selectionMode;
  }

  public String[] getExtensions() {
    return (String[]) this.extensions.clone();
  }

  public void setExtensions(String[] extensions) {
    if (extensions != null) {
      String[] sanitized = new String[extensions.length];
      for (int i = 0; i < extensions.length; i++) {
        String ext = extensions[i];
        if (ext == null || ext.trim().isEmpty()) {
          throw new IllegalArgumentException("Extension cannot be null or empty");
        }
        String normalized = ext.trim().toLowerCase();
        if (normalized.startsWith(".")) {
          normalized = normalized.substring(1);
        }
        if (!isValidExtension(normalized)) {
          throw new IllegalArgumentException("Invalid extension: " + ext);
        }
        sanitized[i] = normalized;
      }
      this.extensions = sanitized;
      return;
    }
    this.extensions = new String[0];
  }

  private boolean isValidExtension(String extension) {
    return EXTENSION_PATTERN.matcher(extension).matches();
  }

  public String getTitle() {
    return this.title;
  }

  public void setTitle(String title) {
    if (title != null) {
      if (title.trim().isEmpty()) {
        throw new IllegalArgumentException("Title cannot be empty");
      }
      if (title.length() > 100) {
        throw new IllegalArgumentException("Title cannot exceed 100 characters");
      }
      this.title = title.trim();
      return;
    }
    this.title = null;
  }

  public boolean isMultipleSelection() {
    return this.multipleSelection;
  }

  public void setMultipleSelection(boolean multipleSelection) {
    this.multipleSelection = multipleSelection;
  }

  public SortBy getSortBy() {
    return this.sortBy;
  }

  public void setSortBy(SortBy sortBy) {
    this.sortBy = sortBy;
  }

  public boolean isShowSortOption() {
    return this.showSortOption;
  }

  public void setShowSortOption(boolean showSortOption) {
    this.showSortOption = showSortOption;
  }

  public boolean isShowCreateFolderButton() {
    return this.showCreateFolderButton;
  }

  public void setShowCreateFolderButton(boolean showCreateFolderButton) {
    this.showCreateFolderButton = showCreateFolderButton;
  }

  public boolean isShowFolderInfo() {
    return this.showFolderInfo;
  }

  public void setShowFolderInfo(boolean showFolderInfo) {
    this.showFolderInfo = showFolderInfo;
  }

  public boolean isShowActionBar() {
    return this.showActionBar;
  }

  public void setShowActionBar(boolean showActionBar) {
    this.showActionBar = showActionBar;
  }

  public boolean isSearchEnabled() {
    return this.searchEnabled;
  }

  public void setSearchEnabled(boolean searchEnabled) {
    this.searchEnabled = searchEnabled;
  }

  public boolean isFoldersFirst() {
    return this.foldersFirst;
  }

  public void setFoldersFirst(boolean foldersFirst) {
    this.foldersFirst = foldersFirst;
  }

  public boolean isShowHiddenFiles() {
    return this.showHiddenFiles;
  }

  public void setShowHiddenFiles(boolean showHiddenFiles) {
    this.showHiddenFiles = showHiddenFiles;
  }

  public String getInitialDirectory() {
    return this.initialDirectory;
  }

  public void setInitialDirectory(String initialDirectory) {
    this.initialDirectory = initialDirectory;
  }

  public LayoutStyle getLayoutStyle() {
    return this.layoutStyle;
  }

  public void setLayoutStyle(LayoutStyle layoutStyle) {
    this.layoutStyle = layoutStyle;
  }

  public boolean isRememberLastDirectory() {
    return this.rememberLastDirectory;
  }

  public void setRememberLastDirectory(boolean rememberLastDirectory) {
    this.rememberLastDirectory = rememberLastDirectory;
  }

  public boolean isPersistPreferences() {
    return this.persistPreferences;
  }

  public void setPersistPreferences(boolean persistPreferences) {
    this.persistPreferences = persistPreferences;
  }

  public boolean isLockToInitialDirectory() {
    return this.lockToInitialDirectory;
  }

  public void setLockToInitialDirectory(boolean lockToInitialDirectory) {
    this.lockToInitialDirectory = lockToInitialDirectory;
  }

  public String getPreferenceKey() {
    return this.preferenceKey;
  }

  public void setPreferenceKey(String preferenceKey) {
    if (preferenceKey != null && preferenceKey.trim().isEmpty()) {
      this.preferenceKey = null;
      return;
    }
    this.preferenceKey = preferenceKey != null ? preferenceKey.trim() : null;
  }

  public static class Builder {
    private final FilePickerOptions options = new FilePickerOptions();

    public Builder selectionMode(SelectionMode mode) {
      this.options.setSelectionMode(mode);
      return this;
    }

    public Builder extensions(String... extensions) {
      this.options.setExtensions(extensions);
      return this;
    }

    public Builder title(String title) {
      this.options.setTitle(title);
      return this;
    }

    public Builder multipleSelection(boolean multiple) {
      this.options.setMultipleSelection(multiple);
      return this;
    }

    public Builder sortBy(SortBy sortBy) {
      this.options.setSortBy(sortBy);
      return this;
    }

    public Builder showSortOption(boolean show) {
      this.options.setShowSortOption(show);
      return this;
    }

    public Builder showCreateFolderButton(boolean show) {
      this.options.setShowCreateFolderButton(show);
      return this;
    }

    public Builder showFolderInfo(boolean show) {
      this.options.setShowFolderInfo(show);
      return this;
    }

    public Builder showActionBar(boolean show) {
      this.options.setShowActionBar(show);
      return this;
    }

    public Builder searchEnabled(boolean enabled) {
      this.options.setSearchEnabled(enabled);
      return this;
    }

    public Builder foldersFirst(boolean foldersFirst) {
      this.options.setFoldersFirst(foldersFirst);
      return this;
    }

    public Builder showHiddenFiles(boolean showHiddenFiles) {
      this.options.setShowHiddenFiles(showHiddenFiles);
      return this;
    }

    public Builder initialDirectory(String directory) {
      this.options.setInitialDirectory(directory);
      return this;
    }

    public Builder layoutStyle(LayoutStyle style) {
      this.options.setLayoutStyle(style);
      return this;
    }

    public Builder rememberLastDirectory(boolean remember) {
      this.options.setRememberLastDirectory(remember);
      return this;
    }

    public Builder persistPreferences(boolean persist) {
      this.options.setPersistPreferences(persist);
      return this;
    }

    public Builder lockToInitialDirectory(boolean lock) {
      this.options.setLockToInitialDirectory(lock);
      return this;
    }

    public Builder preferenceKey(String key) {
      this.options.setPreferenceKey(key);
      return this;
    }

    public FilePickerOptions build() {
      return this.options;
    }
  }
}

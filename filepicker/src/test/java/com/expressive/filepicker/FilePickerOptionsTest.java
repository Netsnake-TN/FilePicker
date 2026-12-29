package com.expressive.filepicker;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FilePickerOptionsTest {
  @Test
  public void builderAppliesAllOptions() {
    String[] extensions = {"jpg", "png"};
    FilePickerOptions options =
        new FilePickerOptions.Builder()
            .title("Pick images")
            .selectionMode(FilePickerOptions.SelectionMode.FILE)
            .multipleSelection(true)
            .extensions(extensions)
            .sortBy(FilePickerOptions.SortBy.SIZE_DESC)
            .showSortOption(false)
            .showCreateFolderButton(true)
            .showFolderInfo(false)
            .showActionBar(false)
            .layoutStyle(FilePickerOptions.LayoutStyle.GRID)
            .rememberLastDirectory(true)
            .persistPreferences(true)
            .lockToInitialDirectory(true)
            .initialDirectory("/sdcard/DCIM")
            .preferenceKey("  backup-restore  ")
            .build();

    assertEquals("Pick images", options.getTitle());
    assertEquals(FilePickerOptions.SelectionMode.FILE, options.getSelectionMode());
    assertTrue(options.isMultipleSelection());
    assertArrayEquals(extensions, options.getExtensions());
    assertEquals(FilePickerOptions.SortBy.SIZE_DESC, options.getSortBy());
    assertFalse(options.isShowSortOption());
    assertTrue(options.isShowCreateFolderButton());
    assertFalse(options.isShowFolderInfo());
    assertFalse(options.isShowActionBar());
    assertEquals(FilePickerOptions.LayoutStyle.GRID, options.getLayoutStyle());
    assertTrue(options.isRememberLastDirectory());
    assertTrue(options.isPersistPreferences());
    assertTrue(options.isLockToInitialDirectory());
    assertEquals("/sdcard/DCIM", options.getInitialDirectory());
    assertEquals("backup-restore", options.getPreferenceKey());
  }

  @Test(expected = IllegalArgumentException.class)
  public void builderRejectsEmptyExtension() {
    new FilePickerOptions.Builder().extensions("jpg", "").build();
  }

  @Test(expected = IllegalArgumentException.class)
  public void builderRejectsInvalidExtension() {
    new FilePickerOptions.Builder().extensions("bad!").build();
  }

  @Test
  public void extensionsAreNormalizedWithoutLeadingDots() {
    FilePickerOptions options = new FilePickerOptions.Builder().extensions(".JPG", " png ").build();
    assertArrayEquals(new String[] {"jpg", "png"}, options.getExtensions());
  }

  @Test(expected = IllegalArgumentException.class)
  public void setExtensionsRejectsOnlyDot() {
    new FilePickerOptions().setExtensions(new String[] {"."});
  }

  @Test
  public void preferenceKeyTreatsBlankAsNull() {
    FilePickerOptions options = new FilePickerOptions.Builder().preferenceKey("   ").build();
    assertTrue(options.getPreferenceKey() == null);
  }

  @Test
  public void getExtensionsReturnsDefensiveCopy() {
    FilePickerOptions options = new FilePickerOptions.Builder().extensions("jpg").build();
    options.getExtensions()[0] = "png";
    assertArrayEquals(new String[] {"jpg"}, options.getExtensions());
  }
}

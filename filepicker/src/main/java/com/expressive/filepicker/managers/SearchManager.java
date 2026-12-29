package com.expressive.filepicker.managers;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.drawable.DrawableCompat;
import com.expressive.filepicker.FilePickerOptions;
import com.expressive.filepicker.R;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

public class SearchManager {
  private final Context context;
  private Future<?> currentSearchFuture;
  private final View emptyState;
  private boolean isSearchVisible;
  private final FilePickerOptions options;
  private final TextInputEditText searchEditText;
  private final TextInputLayout searchLayout;
  private OnSearchListener searchListener;
  private String searchQuery = "";
  private final MaterialCheckBox searchSubfoldersToggle;
  private final View searchToolbar;
  private int filterOperationId;
  private final SortManager sortManager;

  public interface OnSearchListener {
    void onSearchQueryChanged(String query, boolean isChecked);

    void onSearchResultsReady(File file, List<File> list, String query);

    void onSearchStarted();

    void onSearchVisibilityChanged(boolean isChecked);
  }

  public SearchManager(
      Context context,
      FilePickerOptions options,
      SortManager sortManager,
      View searchToolbar,
      TextInputEditText searchEditText,
      TextInputLayout searchLayout,
      MaterialCheckBox searchSubfoldersToggle,
      View emptyState) {
    this.context = context;
    this.options = options;
    this.sortManager = sortManager;
    this.searchToolbar = searchToolbar;
    this.searchEditText = searchEditText;
    this.searchLayout = searchLayout;
    this.searchSubfoldersToggle = searchSubfoldersToggle;
    this.emptyState = emptyState;
    this.isSearchVisible = searchToolbar.getVisibility() == View.VISIBLE;
    initializeSearch();
  }

  private void initializeSearch() {
    if (!this.isSearchVisible) {
      this.searchToolbar.setVisibility(View.GONE);
    }
    this.searchSubfoldersToggle.setOnCheckedChangeListener(
        new CompoundButton.OnCheckedChangeListener() {
          @Override
          public final void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            updateScopeChip(isChecked);
            notifyQueryChanged(buttonView, isChecked);
          }
        });
    updateScopeChip(this.searchSubfoldersToggle.isChecked());
    this.searchEditText.addTextChangedListener(
        new TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {
            SearchManager.this.searchQuery = s.toString().trim().toLowerCase(Locale.getDefault());
            if (SearchManager.this.searchListener != null) {
              SearchManager.this.searchListener.onSearchQueryChanged(
                  SearchManager.this.searchQuery,
                  SearchManager.this.searchSubfoldersToggle.isChecked());
            }
          }

          @Override
          public void afterTextChanged(Editable s) {}
        });
    this.searchEditText.setOnEditorActionListener(
        new TextView.OnEditorActionListener() {
          @Override
          public final boolean onEditorAction(TextView textView, int actionId, KeyEvent keyEvent) {
            return handleEditorSearchAction(textView, actionId, keyEvent);
          }
        });
  }

  private void updateScopeChip(boolean isChecked) {
    this.searchSubfoldersToggle.setText(
        isChecked ? R.string.search_scope_subfolders : R.string.search_scope_here);
    int colorAttr =
        isChecked
            ? com.google.android.material.R.attr.colorOnPrimaryContainer
            : com.google.android.material.R.attr.colorOnSurfaceVariant;
    int color = MaterialColors.getColor(this.searchSubfoldersToggle, colorAttr);
    this.searchSubfoldersToggle.setTextColor(color);
    Drawable icon =
        AppCompatResources.getDrawable(
            this.context, isChecked ? R.drawable.folder_data_24dp : R.drawable.outline_folder_24);
    if (icon != null) {
      icon = DrawableCompat.wrap(icon).mutate();
      DrawableCompat.setTint(icon, color);
    }
    this.searchSubfoldersToggle.setCompoundDrawablesRelativeWithIntrinsicBounds(
        icon, null, null, null);
  }

  void notifyQueryChanged(CompoundButton buttonView, boolean isChecked) {
    if (this.searchListener != null) {
      this.searchListener.onSearchQueryChanged(this.searchQuery, isChecked);
    }
  }

  boolean handleEditorSearchAction(TextView v, int actionId, KeyEvent event) {
    if (actionId != 3) {
      return false;
    }
    InputMethodManager imm =
        (InputMethodManager) this.context.getSystemService(Context.INPUT_METHOD_SERVICE);
    if (imm != null) {
      imm.hideSoftInputFromWindow(this.searchEditText.getWindowToken(), 0);
    }
    return true;
  }

  public void filterFiles(
      final File currentDirectory,
      List<File> currentDirFiles,
      ExecutorService executor,
      final Handler mainHandler) {
    final int operationId = ++this.filterOperationId;
    if (this.currentSearchFuture != null) {
      this.currentSearchFuture.cancel(true);
    }
    if (this.searchQuery.isEmpty()) {
      if (this.searchListener != null) {
        this.searchListener.onSearchResultsReady(
            currentDirectory, new ArrayList(currentDirFiles), "");
        return;
      }
      return;
    }
    boolean isRecursive = this.searchSubfoldersToggle.isChecked();
    if (!isRecursive) {
      List<File> filtered = new ArrayList<File>();
      for (File file : currentDirFiles) {
        if (file.getName().toLowerCase(Locale.getDefault()).contains(this.searchQuery)
            && shouldIncludeInSearch(file)) {
          filtered.add(file);
        }
      }
      this.sortManager.sortFiles(filtered);
      if (this.searchListener != null) {
        this.searchListener.onSearchResultsReady(currentDirectory, filtered, this.searchQuery);
        return;
      }
      return;
    }
    if (this.searchListener != null) {
      this.searchListener.onSearchStarted();
    }
    final String query = this.searchQuery;
    this.currentSearchFuture =
        executor.submit(
            new Runnable() {
              @Override
              public final void run() {
                performSearchInBackground(currentDirectory, query, mainHandler, operationId);
              }
            });
  }

  void performSearchInBackground(
      final File searchRoot, final String query, Handler mainHandler, final int operationId) {
    final List<File> results = new ArrayList<File>();
    performRecursiveSearch(searchRoot, query, results);
    this.sortManager.sortFiles(results);
    if (!Thread.currentThread().isInterrupted()) {
      mainHandler.post(
          new Runnable() {
            @Override
            public final void run() {
              if (operationId == SearchManager.this.filterOperationId) {
                notifySearchResults(searchRoot, results, query);
              }
            }
          });
    }
  }

  void notifySearchResults(File searchRoot, List results, String query) {
    if (this.searchListener != null) {
      this.searchListener.onSearchResultsReady(searchRoot, results, query);
    }
  }

  private void performRecursiveSearch(File directory, String query, List<File> results) {
    if (Thread.currentThread().isInterrupted()) {
      return;
    }
    try {
      File[] files = directory.listFiles();
      if (files == null) {
        return;
      }
      for (File file : files) {
        if (Thread.currentThread().isInterrupted()) {
          return;
        }
        if (file.getName().toLowerCase(Locale.getDefault()).contains(query)
            && shouldIncludeInSearch(file)) {
          results.add(file);
        }
        if (file.isDirectory()
            && file.canRead()
            && (this.options.isShowHiddenFiles() || !file.getName().startsWith("."))) {
          performRecursiveSearch(file, query, results);
        }
      }
    } catch (Exception e) {
      Log.e("SearchManager", "Error during recursive search in: " + directory.getAbsolutePath(), e);
    }
  }

  private boolean shouldIncludeInSearch(File file) {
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
        if (file.isDirectory()) {
          return false;
        }
        if (this.options.getExtensions().length == 0) {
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

  public void setOnSearchListener(OnSearchListener listener) {
    this.searchListener = listener;
  }

  public void toggleSearch() {
    if (this.isSearchVisible) {
      hideSearch();
    } else {
      showSearch();
    }
  }

  public void showSearch() {
    if (this.isSearchVisible) {
      return;
    }
    this.isSearchVisible = true;
    this.searchToolbar.animate().cancel();
    this.searchToolbar.setAlpha(0.0f);
    this.searchToolbar.setTranslationY(100.0f);
    this.searchToolbar.setVisibility(View.VISIBLE);
    this.searchToolbar.post(
        new Runnable() {
          @Override
          public final void run() {
            showSearchToolbar();
          }
        });
    if (this.searchListener != null) {
      this.searchListener.onSearchVisibilityChanged(true);
    }
  }

  void showSearchToolbar() {
    this.searchToolbar
        .animate()
        .alpha(1.0f)
        .translationY(0.0f)
        .setDuration(200L)
        .withEndAction(
            new Runnable() {
              @Override
              public final void run() {
                focusSearchEditText();
              }
            })
        .start();
  }

  void focusSearchEditText() {
    this.searchEditText.requestFocus();
    InputMethodManager imm =
        (InputMethodManager) this.context.getSystemService(Context.INPUT_METHOD_SERVICE);
    if (imm != null) {
      imm.showSoftInput(this.searchEditText, 1);
    }
  }

  public void hideSearch() {
    if (!this.isSearchVisible) {
      return;
    }
    this.isSearchVisible = false;
    InputMethodManager imm =
        (InputMethodManager) this.context.getSystemService(Context.INPUT_METHOD_SERVICE);
    if (imm != null) {
      imm.hideSoftInputFromWindow(this.searchEditText.getWindowToken(), 0);
    }
    // Hide immediately instead of fading out: an alpha/translation animation leaves the
    // card visible over the restored bottom bar while the keyboard is still closing.
    this.searchToolbar.animate().cancel();
    this.searchToolbar.setVisibility(View.GONE);
    this.searchToolbar.setAlpha(1.0f);
    this.searchToolbar.setTranslationY(0.0f);
    if (this.searchListener != null) {
      this.searchListener.onSearchVisibilityChanged(false);
    }
    hideSearchToolbar();
  }

  void hideSearchToolbar() {
    this.searchToolbar.setVisibility(View.GONE);
    this.searchQuery = "";
    this.searchEditText.setText("");
    if (this.searchListener != null) {
      this.searchListener.onSearchQueryChanged("", false);
    }
  }

  public void updateEmptyState(boolean isEmpty, String query) {
    if (this.emptyState == null) {
      return;
    }
    ImageView emptyIcon = (ImageView) this.emptyState.findViewById(R.id.empty_state_icon);
    TextView emptyMessage = (TextView) this.emptyState.findViewById(R.id.empty_state_message);
    if (emptyIcon == null || emptyMessage == null) {
      return;
    }
    if (!query.isEmpty()) {
      emptyIcon.setImageResource(R.drawable.rounded_search_24);
      emptyMessage.setText(R.string.no_search_results);
    } else if (isEmpty) {
      emptyIcon.setImageResource(R.drawable.outline_folder_24);
      emptyMessage.setText(R.string.folder_is_empty);
    } else {
      emptyIcon.setImageResource(R.drawable.outline_folder_24);
      emptyMessage.setText(R.string.no_files_found);
    }
  }

  public String getSearchQuery() {
    return this.searchQuery;
  }

  public boolean isSearchVisible() {
    return this.isSearchVisible;
  }

  public void clearSearch() {
    this.searchQuery = "";
    this.searchEditText.setText("");
    if (this.searchListener != null) {
      this.searchListener.onSearchQueryChanged("", false);
    }
  }

  public void cleanup() {
    this.searchListener = null;
  }
}

package com.expressive.filepicker;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.expressive.filepicker.adapters.BreadcrumbAdapter;
import com.expressive.filepicker.adapters.FileAdapter;
import com.expressive.filepicker.callbacks.FilePickerCallback;
import com.expressive.filepicker.managers.NavigationManager;
import com.expressive.filepicker.managers.PermissionManager;
import com.expressive.filepicker.managers.SearchManager;
import com.expressive.filepicker.managers.SortManager;
import com.expressive.refresh.ExpressivePullToRefresh;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.loadingindicator.LoadingIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class FilePickerDialogFragment extends DialogFragment
    implements FileAdapter.OnFileClickListener {
  private static final int ANIMATION_DURATION_MS = 200;
  private static final int FAB_LIST_BOTTOM_PADDING_DP = 88;
  private static final String ARG_OPTIONS = "file_picker_options";
  public static final String RESULT_REQUEST_KEY = "file_picker_result";
  private static final String RESULT_PATHS = "paths";
  private static final String RESULT_CANCELLED = "cancelled";
  private static final int GRID_ITEM_MIN_DP_LANDSCAPE = 130;
  private static final int GRID_ITEM_MIN_DP_PORTRAIT = 110;
  private static final String KEY_LAST_DIRECTORY = "last_directory";
  private static final String KEY_LAYOUT_STYLE = "layout_style";
  private static final String KEY_SORT_BY = "sort_by";
  private static final int MAX_GRID_SPAN = 10;
  private static final int MAX_UNDO_ACTIONS = 10;
  private static final int MIN_GRID_SPAN = 2;
  private static final int MIN_REFRESH_DURATION_MS = 800;
  private static final String PREFS_NAME = "FilePickerPrefs";
  private static final int SEARCH_DELAY_MS = 300;
  private MaterialButton actionLayout;
  private MaterialButton actionSearch;
  private MaterialButton actionSelectAll;
  private MaterialButton actionSort;
  private FileAdapter adapter;
  private List<File> allFiles;
  private BreadcrumbAdapter breadcrumbAdapter;
  private MaterialButton breadcrumbHome;
  private RecyclerView breadcrumbsRecyclerView;
  private FilePickerCallback callback;
  private List<File> currentDirFiles;
  private File currentDirectory;
  private Future<?> currentSearchFuture;
  private View emptyState;
  private ExecutorService executor;
  private ExecutorService searchExecutor;
  private FloatingActionButton fabCreateFolder;
  private RecyclerView filesRecyclerView;
  private MaterialButton grantPermissionButton;
  private View searchBarAnchor;
  private int fabBottomPaddingPx;
  private File homeDirectory;
  private boolean isSelectionModeActive;
  private List<File> lastSearchResults;
  private FilePickerOptions.LayoutStyle layoutStyle;
  private File lockedDirectory;
  private final Handler mainHandler;
  private NavigationManager navigationManager;
  private String newFolderToHighlight;
  private FilePickerOptions options;
  private boolean directoryInitialized;
  private int loadRequestId;
  private Runnable pendingHighlightRunnable;
  private String restoredDirectoryPath;
  private List<File> restoredSelection;
  private PermissionManager permissionManager;
  private View permissionState;
  private LoadingIndicator progressBar;
  private ExpressivePullToRefresh pullToRefresh;
  private long refreshStartTime;
  private View rootView;
  private SearchManager searchManager;
  private String searchQuery;
  private final Runnable searchRunnable;
  private SharedPreferences sharedPreferences;
  private boolean showingQuitConfirmation;
  private SortManager sortManager;
  private Toolbar toolbar;
  private final Stack<UndoAction> undoStack;

  interface UndoAction {
    String getDescription();

    void undo();
  }

  public static SharedPreferences getSharedPreferences(Context context) {
    return context.getSharedPreferences(PREFS_NAME, 0);
  }

  public FilePickerDialogFragment() {
    this(new FilePickerOptions());
  }

  public void setCallback(FilePickerCallback callback) {
    if (callback != null) {
      this.callback = callback;
    }
  }

  public static FilePickerDialogFragment newInstance(FilePickerOptions options) {
    return new FilePickerDialogFragment(options);
  }

  public FilePickerDialogFragment(FilePickerOptions options) {
    this(options, new FilePickerCallback() {});
  }

  public FilePickerDialogFragment(FilePickerOptions options, FilePickerCallback callback) {
    setRetainInstance(true);
    this.showingQuitConfirmation = false;
    this.searchQuery = "";
    this.allFiles = new CopyOnWriteArrayList();
    this.lastSearchResults = new ArrayList();
    this.isSelectionModeActive = false;
    this.refreshStartTime = 0L;
    this.searchRunnable =
        new Runnable() {
          @Override
          public final void run() {
            filterFiles();
          }
        };
    this.executor = Executors.newSingleThreadExecutor();
    this.searchExecutor = Executors.newSingleThreadExecutor();
    this.mainHandler = new Handler(Looper.getMainLooper());
    this.currentDirFiles = new CopyOnWriteArrayList();
    this.undoStack = new Stack<>();
    this.newFolderToHighlight = null;
    this.options = options;
    Bundle args = getArguments();
    if (args == null) {
      args = new Bundle();
    }
    args.putSerializable(ARG_OPTIONS, options);
    setArguments(args);
    this.callback = callback;
    this.layoutStyle = options.getLayoutStyle();
  }

  @Override
  public void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setStyle(DialogFragment.STYLE_NORMAL, R.style.Theme_FilePicker_Dialog);
    this.sharedPreferences = getSharedPreferences(requireContext());
    loadPersistedPreferences();
    Bundle args = getArguments();
    if (args != null) {
      FilePickerOptions restored = (FilePickerOptions) args.getSerializable(ARG_OPTIONS);
      if (restored != null) {
        this.options = restored;
        this.layoutStyle = restored.getLayoutStyle();
      }
    }
    if (savedInstanceState != null) {
      this.restoredDirectoryPath = savedInstanceState.getString("current_directory");
      List<String> paths = savedInstanceState.getStringArrayList("selected_files");
      if (paths != null) {
        this.restoredSelection = new ArrayList<File>();
        for (String path : paths) {
          this.restoredSelection.add(new File(path));
        }
      }
    }
  }

  @Override
  public View onCreateView(
      LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
    this.executor = Executors.newSingleThreadExecutor();
    this.searchExecutor = Executors.newSingleThreadExecutor();
    this.rootView = inflater.inflate(R.layout.file_picker, container, false);
    this.toolbar = (Toolbar) this.rootView.findViewById(R.id.toolbar);
    this.filesRecyclerView = (RecyclerView) this.rootView.findViewById(R.id.files);
    this.filesRecyclerView.addOnScrollListener(
        new RecyclerView.OnScrollListener() {
          @Override
          public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
            if (dy > 0
                && FilePickerDialogFragment.this.searchManager != null
                && FilePickerDialogFragment.this.searchManager.isSearchVisible()
                && getContext() != null) {
              InputMethodManager imm =
                  (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
              if (imm != null) {
                imm.hideSoftInputFromWindow(recyclerView.getWindowToken(), 0);
              }
            }
            if (FilePickerDialogFragment.this.fabCreateFolder == null) {
              return;
            }
            if (FilePickerDialogFragment.this.searchManager != null
                && FilePickerDialogFragment.this.searchManager.isSearchVisible()) {
              if (FilePickerDialogFragment.this.fabCreateFolder.getVisibility() == View.VISIBLE) {
                FilePickerDialogFragment.this.hideFab();
              }
            } else if (dy > 0
                && FilePickerDialogFragment.this.fabCreateFolder.getVisibility() == View.VISIBLE) {
              FilePickerDialogFragment.this.hideFab();
            } else if (dy < 0
                && FilePickerDialogFragment.this.fabCreateFolder.getVisibility() == View.GONE
                && FilePickerDialogFragment.this.shouldShowFab()) {
              FilePickerDialogFragment.this.showFab();
            }
          }
        });
    this.emptyState = this.rootView.findViewById(R.id.empty_state);
    this.breadcrumbsRecyclerView = (RecyclerView) this.rootView.findViewById(R.id.breadcrumbs);
    this.progressBar = (LoadingIndicator) this.rootView.findViewById(R.id.progress_bar);
    this.pullToRefresh = (ExpressivePullToRefresh) this.rootView.findViewById(R.id.pull_to_refresh);
    if (this.pullToRefresh != null) {
      this.pullToRefresh.setIndicatorStyle(1);
      this.pullToRefresh.setOnRefreshListener(
          new ExpressivePullToRefresh.OnRefreshListener() {
            @Override
            public final void onRefresh() {
              handleRefreshStarted();
            }
          });
    }
    MaterialButton selectButton = (MaterialButton) this.rootView.findViewById(R.id.select);
    MaterialButton cancelButton = (MaterialButton) this.rootView.findViewById(R.id.cancel);
    this.actionSelectAll = (MaterialButton) this.rootView.findViewById(R.id.action_select_all);
    this.fabCreateFolder =
        (FloatingActionButton) this.rootView.findViewById(R.id.fab_create_folder);
    this.actionSearch = (MaterialButton) this.rootView.findViewById(R.id.action_search);
    this.actionSort = (MaterialButton) this.rootView.findViewById(R.id.action_sort);
    this.actionLayout = (MaterialButton) this.rootView.findViewById(R.id.action_layout);
    this.searchBarAnchor = this.rootView.findViewById(R.id.search_bar_anchor);
    attachSwipeDownToDismiss(this.searchBarAnchor);
    this.breadcrumbHome = (MaterialButton) this.rootView.findViewById(R.id.breadcrumb_home);
    this.permissionState = this.rootView.findViewById(R.id.permission_state);
    this.grantPermissionButton =
        (MaterialButton) this.rootView.findViewById(R.id.grant_permission_button);
    this.sortManager = new SortManager(this.options);
    this.navigationManager = new NavigationManager(requireContext(), this.options);
    this.searchManager =
        new SearchManager(
            requireContext(),
            this.options,
            this.sortManager,
            this.searchBarAnchor,
            (TextInputEditText) this.rootView.findViewById(R.id.search_edit_text),
            (TextInputLayout) this.rootView.findViewById(R.id.search_layout),
            (MaterialCheckBox) this.rootView.findViewById(R.id.search_subfolders_toggle),
            this.emptyState);
    this.searchManager.setOnSearchListener(
        new SearchManager.OnSearchListener() {
          @Override
          public void onSearchQueryChanged(String query, boolean recursive) {
            FilePickerDialogFragment.this.searchQuery = query;
            FilePickerDialogFragment.this.mainHandler.removeCallbacks(
                FilePickerDialogFragment.this.searchRunnable);
            FilePickerDialogFragment.this.mainHandler.postDelayed(
                FilePickerDialogFragment.this.searchRunnable, SEARCH_DELAY_MS);
          }

          @Override
          public void onSearchVisibilityChanged(boolean visible) {
            boolean hasPermission =
                FilePickerDialogFragment.this.permissionManager != null
                    && FilePickerDialogFragment.this.permissionManager.hasStoragePermission();
            View bottomContainer =
                FilePickerDialogFragment.this.rootView.findViewById(R.id.bottom_container);
            if (bottomContainer != null) {
              bottomContainer.setVisibility(hasPermission ? View.VISIBLE : View.GONE);
            }
            View actionBarScroll =
                FilePickerDialogFragment.this.rootView.findViewById(R.id.action_bar_scroll);
            if (actionBarScroll != null) {
              actionBarScroll.setVisibility(visible ? View.GONE : View.VISIBLE);
            }
            View actionBarDivider =
                FilePickerDialogFragment.this.rootView.findViewById(R.id.action_bar_divider);
            if (actionBarDivider != null) {
              actionBarDivider.setVisibility(visible ? View.GONE : View.VISIBLE);
            }
            FilePickerDialogFragment.this.updateSelectButtonText();
            FilePickerDialogFragment.this.updateActionButtonVisibility();
            if (FilePickerDialogFragment.this.pullToRefresh != null) {
              FilePickerDialogFragment.this.pullToRefresh.setEnabled(hasPermission && !visible);
            }
          }

          @Override
          public void onSearchStarted() {
            FilePickerDialogFragment.this.progressBar.setVisibility(View.VISIBLE);
            FilePickerDialogFragment.this.filesRecyclerView.setVisibility(View.GONE);
            FilePickerDialogFragment.this.emptyState.setVisibility(View.GONE);
          }

          @Override
          public void onSearchResultsReady(File root, List<File> results, String query) {
            if (FilePickerDialogFragment.this.rootView == null) {
              return;
            }
            FilePickerDialogFragment.this.lastSearchResults.clear();
            FilePickerDialogFragment.this.lastSearchResults.addAll(results);
            if (FilePickerDialogFragment.this.adapter != null) {
              FilePickerDialogFragment.this.adapter.setSearchState(!query.isEmpty(), query);
              FilePickerDialogFragment.this.adapter.setFiles(root, results, false);
            }
            FilePickerDialogFragment.this.progressBar.setVisibility(View.GONE);
            FilePickerDialogFragment.this.updateVisibility(results);
          }
        });
    this.permissionManager = new PermissionManager(this);
    this.permissionManager.setPermissionCallback(
        new PermissionManager.PermissionCallback() {
          @Override
          public void onPermissionGranted() {
            if (!FilePickerDialogFragment.this.directoryInitialized) {
              FilePickerDialogFragment.this.currentDirectory =
                  FilePickerDialogFragment.this.initializeCurrentDirectory();
              FilePickerDialogFragment.this.homeDirectory =
                  FilePickerDialogFragment.this.initializeHomeDirectory();
              if (FilePickerDialogFragment.this.options.isLockToInitialDirectory()) {
                String configured = FilePickerDialogFragment.this.options.getInitialDirectory();
                File locked =
                    (configured == null || configured.trim().isEmpty())
                        ? FilePickerDialogFragment.this.currentDirectory
                        : new File(configured.trim());
                if (locked.exists() && locked.isDirectory() && locked.canRead()) {
                  FilePickerDialogFragment.this.lockedDirectory = locked;
                } else {
                  Toast.makeText(
                          requireContext(),
                          R.string.error_cannot_access_directory,
                          Toast.LENGTH_SHORT)
                      .show();
                  FilePickerDialogFragment.this.lockedDirectory =
                      FilePickerDialogFragment.this.currentDirectory;
                }
              }
              FilePickerDialogFragment.this.directoryInitialized = true;
            }
            FilePickerDialogFragment.this.updatePermissionUI();
            FilePickerDialogFragment.this.loadFiles(FilePickerDialogFragment.this.currentDirectory);
          }

          @Override
          public void onPermissionDenied() {
            FilePickerDialogFragment.this.updatePermissionUI();
          }
        });
    if (this.grantPermissionButton != null) {
      this.grantPermissionButton.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
              handleRequestStoragePermission(view);
            }
          });
    }
    switch (this.options.getSelectionMode()) {
      case FOLDER:
        selectButton.setText(getString(R.string.select_folder));
        break;
      case BOTH:
        selectButton.setText(getString(R.string.select_items));
        break;
      case FILE:
        selectButton.setText(getString(R.string.select_file));
        break;
    }
    this.toolbar.inflateMenu(R.menu.toolbar_menu);
    this.toolbar.setOnMenuItemClickListener(
        new Toolbar.OnMenuItemClickListener() {
          @Override
          public final boolean onMenuItemClick(MenuItem menuItem) {
            return handleCloseMenuItem(menuItem);
          }
        });
    cancelButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleQuitRequest(view);
          }
        });
    updateActionButtonVisibility();
    if (!this.options.isShowSortOption()) {
      this.actionSort.setVisibility(View.GONE);
    }
    this.actionSelectAll.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleSelectAll(view);
          }
        });
    this.fabCreateFolder.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleCreateFolderClick(view);
          }
        });
    this.actionSearch.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleToggleSearch(view);
          }
        });
    this.actionSort.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleShowSortMenu(view);
          }
        });
    this.actionLayout.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleToggleLayoutStyle(view);
          }
        });
    if (this.options.getLayoutStyle() == FilePickerOptions.LayoutStyle.GRID) {
      this.actionLayout.setIconResource(R.drawable.rounded_grid_view_24);
    } else {
      this.actionLayout.setIconResource(R.drawable.rounded_view_list_24);
    }
    if (this.breadcrumbHome != null) {
      this.breadcrumbHome.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
              handleBreadcrumbHomeClick(view);
            }
          });
    }
    if (this.options.getTitle() != null) {
      this.toolbar.setTitle(this.options.getTitle());
    } else {
      switch (this.options.getSelectionMode()) {
        case FOLDER:
          this.toolbar.setTitle(getString(R.string.pick_a_folder));
          break;
        case BOTH:
          this.toolbar.setTitle(getString(R.string.pick_items));
          break;
        case FILE:
          this.toolbar.setTitle(getString(R.string.pick_a_file));
          break;
      }
    }
    selectButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleConfirmSelection(view);
          }
        });
    this.homeDirectory = initializeHomeDirectory();
    this.currentDirectory = initializeCurrentDirectory();
    if (this.restoredDirectoryPath != null) {
      File restoredDir = new File(this.restoredDirectoryPath);
      if (restoredDir.exists() && restoredDir.isDirectory() && restoredDir.canRead()) {
        this.currentDirectory = restoredDir;
      }
    }
    if (this.options.isLockToInitialDirectory()) {
      String configured = this.options.getInitialDirectory();
      File locked =
          (configured == null || configured.trim().isEmpty())
              ? this.currentDirectory
              : new File(configured.trim());
      if (locked.exists() && locked.isDirectory() && locked.canRead()) {
        this.lockedDirectory = locked;
      } else {
        this.lockedDirectory = this.currentDirectory;
      }
    }
    this.adapter = new FileAdapter(requireContext(), this.options, this);
    if (this.restoredSelection != null && !this.restoredSelection.isEmpty()) {
      this.adapter.setSelectedFiles(this.restoredSelection);
      this.restoredSelection = null;
      updateSelectButtonText();
    }
    this.filesRecyclerView.setAdapter(this.adapter);
    this.filesRecyclerView.setOnKeyListener(
        new View.OnKeyListener() {
          @Override
          public final boolean onKey(View view, int keyCode, KeyEvent keyEvent) {
            return handleRootKeyDown(view, keyCode, keyEvent);
          }
        });
    this.breadcrumbAdapter =
        new BreadcrumbAdapter(
            requireContext(),
            new BreadcrumbAdapter.OnBreadcrumbClickListener() {
              @Override
              public final void onBreadcrumbClick(File file) {
                handleBreadcrumbClick(file);
              }
            },
            this.homeDirectory);
    this.breadcrumbsRecyclerView.setLayoutManager(
        new LinearLayoutManager(requireContext(), 0, false));
    this.breadcrumbsRecyclerView.setAdapter(this.breadcrumbAdapter);
    applyLayoutStyle();
    updateActionButtonVisibility();
    View actionBarContainer = this.rootView.findViewById(R.id.action_bar_container);
    if (actionBarContainer != null && !this.options.isShowActionBar()) {
      actionBarContainer.setVisibility(View.GONE);
    }
    if (this.actionSearch != null && !this.options.isSearchEnabled()) {
      this.actionSearch.setVisibility(View.GONE);
    }
    updatePermissionUI();
    updateSubtitle();
    if (this.permissionManager.hasStoragePermission()) {
      loadFiles(this.currentDirectory);
    }
    setCancelable(false);
    return this.rootView;
  }

  void handleRefreshStarted() {
    this.refreshStartTime = System.currentTimeMillis();
    loadFiles(this.currentDirectory, true);
  }

  void handleRequestStoragePermission(View v) {
    this.permissionManager.requestStoragePermission();
  }

  boolean handleCloseMenuItem(MenuItem item) {
    if (item.getItemId() == R.id.action_close) {
      List<File> selectedFiles =
          this.adapter != null ? this.adapter.getSelectedFiles() : new ArrayList<File>();
      if (!selectedFiles.isEmpty()) {
        showQuitConfirmation();
        return true;
      }
      deliverCancelled();
      if (this.callback.onFileSelectionCancelled()) {
        dismiss();
      }
      return true;
    }
    return false;
  }

  void handleQuitRequest(View v) {
    List<File> selectedFiles =
        this.adapter != null ? this.adapter.getSelectedFiles() : new ArrayList<File>();
    if (!selectedFiles.isEmpty()) {
      showQuitConfirmation();
    } else {
      deliverCancelled();
      if (this.callback.onFileSelectionCancelled()) {
        dismiss();
      }
    }
  }

  void handleSelectAll(View v) {
    toggleSelectAll();
  }

  void handleCreateFolderClick(View v) {
    showCreateFolderDialog();
  }

  void handleToggleSearch(View v) {
    if (this.options.isSearchEnabled()) {
      toggleSearch();
    }
  }

  void handleShowSortMenu(View v) {
    showSortMenu();
  }

  void handleToggleLayoutStyle(View v) {
    toggleLayoutStyle();
  }

  private boolean isPathAllowed(File target) {
    if (this.lockedDirectory == null || target == null) {
      return true;
    }
    String path = target.getAbsolutePath();
    String root = this.lockedDirectory.getAbsolutePath();
    return path.equals(root) || path.startsWith(root + File.separator);
  }

  void handleBreadcrumbHomeClick(View v) {
    if (!isPathAllowed(this.homeDirectory)) {
      return;
    }
    if (this.homeDirectory != null && this.homeDirectory.exists() && this.homeDirectory.canRead()) {
      this.currentDirectory = this.homeDirectory;
      loadFiles(this.currentDirectory);
    }
  }

  private void deliverResult(List<File> files) {
    Bundle result = new Bundle();
    ArrayList<String> paths = new ArrayList<String>();
    for (File file : files) {
      paths.add(file.getAbsolutePath());
    }
    result.putStringArrayList(RESULT_PATHS, paths);
    getParentFragmentManager().setFragmentResult(RESULT_REQUEST_KEY, result);
  }

  private void deliverCancelled() {
    Bundle result = new Bundle();
    result.putBoolean(RESULT_CANCELLED, true);
    getParentFragmentManager().setFragmentResult(RESULT_REQUEST_KEY, result);
  }

  void handleConfirmSelection(View v) {
    if (this.adapter == null) {
      return;
    }
    List<File> selectedFiles = this.adapter.getSelectedFiles();
    if (selectedFiles.isEmpty()) {
      Toast.makeText(requireContext(), getNoSelectionMessage(), Toast.LENGTH_SHORT).show();
      return;
    }
    dismiss();
    deliverResult(selectedFiles);
    if (this.options.isMultipleSelection()) {
      this.callback.onFilesSelected(selectedFiles);
    } else {
      this.callback.onFileSelected(selectedFiles.get(0));
    }
  }

  boolean handleRootKeyDown(View v, int keyCode, KeyEvent event) {
    if (event.getAction() == 0) {
      if (keyCode == 29 && event.isCtrlPressed()) {
        if (this.options.isMultipleSelection()) {
          this.adapter.selectAll();
        }
        return true;
      }
      if (keyCode == 34 && event.isCtrlPressed()) {
        if (this.options.isSearchEnabled() && this.options.isShowActionBar()) {
          toggleSearch();
        }
        return true;
      }
      if (keyCode == 46 && event.isCtrlPressed()) {
        loadFiles(this.currentDirectory);
        return true;
      }
      return false;
    }
    return false;
  }

  void handleBreadcrumbClick(File file) {
    if (!isPathAllowed(file)) {
      return;
    }
    if (!file.canRead()) {
      Toast.makeText(requireContext(), R.string.error_cannot_read_directory, Toast.LENGTH_SHORT)
          .show();
    } else {
      this.currentDirectory = file;
      loadFiles(this.currentDirectory);
    }
  }

  @Override
  public void onFolderClick(File folder) {
    if (!folder.canRead()) {
      Toast.makeText(requireContext(), R.string.error_cannot_read_directory, Toast.LENGTH_SHORT)
          .show();
      return;
    }
    if (!isPathAllowed(folder)) {
      Toast.makeText(requireContext(), R.string.error_cannot_access_directory, Toast.LENGTH_SHORT)
          .show();
      return;
    }
    if (this.rootView != null) {
      this.rootView.announceForAccessibility(getString(R.string.navigated_to, folder.getName()));
    }
    this.currentDirectory = folder;
    loadFiles(this.currentDirectory);
  }

  @Override
  public void onSelectionChanged(int count) {
    String announcement;
    updateSelectButtonText();
    updateActionButtonVisibility();
    updateSelectAllButton();
    AccessibilityManager accessibilityManager =
        (AccessibilityManager) requireContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
    if (accessibilityManager != null && accessibilityManager.isEnabled()) {
      if (count > 0) {
        announcement =
            count + " " + getString(count == 1 ? R.string.item_selected : R.string.items_selected);
      } else {
        announcement = getString(R.string.no_items_selected);
      }
      this.rootView.announceForAccessibility(announcement);
    }
  }

  @Override
  public void onParentDirectoryClick() {
    navigateUp();
  }

  @Override
  public void onLongClick(File file) {
    if (this.options.isMultipleSelection() && !this.adapter.isSelectionModeActive()) {
      this.adapter.setSelectionModeActive(true);
      updateActionButtonVisibility();
    }
  }

  @Override
  public void onStart() {
    super.onStart();
    if (this.rootView == null) {
      return;
    }
    Dialog dialog = getDialog();
    if (dialog != null && dialog.getWindow() != null) {
      dialog.getWindow().setLayout(-1, -1);
      dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
      dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
      WindowCompat.setDecorFitsSystemWindows(dialog.getWindow(), true);
    }
  }

  @Override
  public void onResume() {
    super.onResume();
    updatePermissionUI();
    if (this.permissionManager.hasStoragePermission() && this.allFiles.isEmpty()) {
      loadFiles(this.currentDirectory);
    }
  }

  @Override
  public void onRequestPermissionsResult(
      int requestCode, String[] permissions, int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    if (this.permissionManager != null) {
      this.permissionManager.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }
  }

  @Override
  public void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);
    if (this.currentDirectory != null) {
      outState.putString("current_directory", this.currentDirectory.getAbsolutePath());
    }
    if (this.adapter != null) {
      ArrayList<String> paths = new ArrayList<String>();
      for (File file : this.adapter.getSelectedFiles()) {
        paths.add(file.getAbsolutePath());
      }
      outState.putStringArrayList("selected_files", paths);
    }
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    if (this.pendingHighlightRunnable != null && this.filesRecyclerView != null) {
      this.filesRecyclerView.removeCallbacks(this.pendingHighlightRunnable);
      this.pendingHighlightRunnable = null;
    }
    this.executor.shutdownNow();
    this.executor = null;
    if (this.searchExecutor != null) {
      this.searchExecutor.shutdownNow();
      this.searchExecutor = null;
    }
    if (this.options.isRememberLastDirectory() && this.currentDirectory != null) {
      this.sharedPreferences
          .edit()
          .putString(KEY_LAST_DIRECTORY, this.currentDirectory.getAbsolutePath())
          .apply();
    }
    savePersistedPreferences();
    if (this.permissionManager != null) {
      this.permissionManager.cleanup();
      this.permissionManager = null;
    }
    this.rootView = null;
    this.toolbar = null;
    this.filesRecyclerView = null;
    this.emptyState = null;
    this.breadcrumbsRecyclerView = null;
    this.progressBar = null;
    this.mainHandler.removeCallbacks(this.searchRunnable);
    this.actionSelectAll = null;
    this.fabCreateFolder = null;
    this.actionSearch = null;
    this.actionSort = null;
    this.actionLayout = null;
    this.searchBarAnchor = null;
    this.breadcrumbHome = null;
    if (this.adapter != null) {
      this.adapter.clearSelection();
      this.adapter = null;
    }
    if (this.breadcrumbAdapter != null) {
      this.breadcrumbAdapter = null;
    }
    this.currentDirFiles.clear();
    this.allFiles.clear();
  }

  @Override
  public Dialog onCreateDialog(Bundle savedInstanceState) {
    Dialog dialog = super.onCreateDialog(savedInstanceState);
    dialog.setOnKeyListener(
        new DialogInterface.OnKeyListener() {
          @Override
          public final boolean onKey(
              DialogInterface dialogInterface, int keyCode, KeyEvent keyEvent) {
            return handleDialogKeyDown(dialogInterface, keyCode, keyEvent);
          }
        });
    return dialog;
  }

  boolean handleDialogKeyDown(DialogInterface dialog, int keyCode, KeyEvent event) {
    if (keyCode != 4 || event.getAction() != 1) {
      return false;
    }
    if (this.showingQuitConfirmation) {
      this.showingQuitConfirmation = false;
      return false;
    }
    List<File> selectedFiles =
        this.adapter != null ? this.adapter.getSelectedFiles() : new ArrayList<File>();
    if (!selectedFiles.isEmpty()) {
      showQuitConfirmation();
      return true;
    }
    if (this.searchManager != null && this.searchManager.isSearchVisible()) {
      toggleSearch();
      return true;
    }
    navigateUp();
    return true;
  }

  private void navigateUp() {
    if (this.options.isLockToInitialDirectory()
        && this.lockedDirectory != null
        && this.currentDirectory.equals(this.lockedDirectory)) {
      deliverCancelled();
      if (this.callback.onFileSelectionCancelled()) {
        dismiss();
        return;
      }
      return;
    }
    File externalStorageRoot = Environment.getExternalStorageDirectory();
    if (this.currentDirectory.equals(externalStorageRoot)
        || this.currentDirectory.getParentFile() == null
        || !this.currentDirectory.getParentFile().canRead()) {
      deliverCancelled();
      if (this.callback.onFileSelectionCancelled()) {
        dismiss();
      }
    } else {
      File parentDir = this.currentDirectory.getParentFile();
      this.currentDirectory = parentDir;
      loadFiles(parentDir);
    }
  }

  private void showQuitConfirmation() {
    this.showingQuitConfirmation = true;
    Snackbar snackbar =
        Snackbar.make(this.rootView, getString(R.string.quit_confirmation_message), 0);
    snackbar.setAction(
        R.string.quit,
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleDismissConfirmation(view);
          }
        });
    snackbar.addCallback(
        new Snackbar.Callback() {

          @Override
          public void onDismissed(Snackbar transientBottomBar, int event) {
            super.onDismissed(transientBottomBar, event);
            FilePickerDialogFragment.this.showingQuitConfirmation = false;
          }
        });
    snackbar.show();
  }

  void handleDismissConfirmation(View v) {
    this.showingQuitConfirmation = false;
    deliverCancelled();
    if (this.callback.onFileSelectionCancelled()) {
      if (this.adapter != null) {
        this.adapter.clearSelection();
      }
      dismiss();
    }
  }

  private void showUndoSnackbar(String message, final UndoAction action) {
    if (this.rootView == null) {
      return;
    }
    if (this.undoStack.size() >= 10) {
      this.undoStack.remove(0);
    }
    this.undoStack.push(action);
    Snackbar snackbar = Snackbar.make(this.rootView, message, 0);
    snackbar.setAction(
        R.string.undo,
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            undoLastAction(action, view);
          }
        });
    snackbar.addCallback(
        new Snackbar.Callback() {

          @Override
          public void onDismissed(Snackbar transientBottomBar, int event) {
            super.onDismissed(transientBottomBar, event);
            if (event != 1) {
              FilePickerDialogFragment.this.undoStack.remove(action);
            }
          }
        });
    snackbar.show();
  }

  void undoLastAction(UndoAction action, View v) {
    action.undo();
    this.undoStack.pop();
  }

  private void showCreateFolderDialog() {
    MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
    LayoutInflater inflater = requireActivity().getLayoutInflater();
    View dialogView = inflater.inflate(R.layout.dialog_create_folder, (ViewGroup) null);
    final TextInputLayout folderNameLayout =
        (TextInputLayout) dialogView.findViewById(R.id.folderNameLayout);
    final TextInputEditText folderNameEditText =
        (TextInputEditText) dialogView.findViewById(R.id.folderNameEditText);
    builder.setTitle(R.string.create_new_folder);
    builder.setView(dialogView);
    builder.setPositiveButton(R.string.create, (DialogInterface.OnClickListener) null);
    builder.setNegativeButton(
        R.string.cancel,
        new DialogInterface.OnClickListener() {
          @Override
          public final void onClick(DialogInterface dialogInterface, int which) {
            dialogInterface.dismiss();
          }
        });
    final AlertDialog dialog = builder.create();
    dialog.show();
    dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    final Button createButton = dialog.getButton(-1);
    if (createButton != null) {
      createButton.setEnabled(false);
      createButton.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
              createFolderFromInput(folderNameEditText, folderNameLayout, dialog, view);
            }
          });
    }
    folderNameEditText.addTextChangedListener(
        new TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {
            if (createButton != null) {
              createButton.setEnabled(!s.toString().trim().isEmpty());
            }
            if (!s.toString().trim().isEmpty()) {
              folderNameLayout.setError(null);
            }
          }

          @Override
          public void afterTextChanged(Editable s) {}
        });
    folderNameEditText.post(
        new Runnable() {
          @Override
          public final void run() {
            focusFolderNameAndShowKeyboard(folderNameEditText);
          }
        });
  }

  void createFolderFromInput(
      TextInputEditText folderNameEditText,
      TextInputLayout folderNameLayout,
      AlertDialog dialog,
      View v) {
    String folderName = folderNameEditText.getText().toString().trim();
    if (folderName.isEmpty()) {
      folderNameLayout.setError(getString(R.string.folder_name_required));
      return;
    }
    if (!isValidFolderName(folderName)) {
      folderNameLayout.setError(getString(R.string.invalid_folder_name));
    } else if (folderExists(folderName)) {
      folderNameLayout.setError(getString(R.string.folder_already_exists));
    } else {
      createNewFolder(folderName);
      dialog.dismiss();
    }
  }

  void focusFolderNameAndShowKeyboard(TextInputEditText folderNameEditText) {
    folderNameEditText.requestFocus();
    InputMethodManager imm =
        (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
    if (imm != null) {
      imm.showSoftInput(folderNameEditText, 1);
    }
  }

  private boolean isValidFolderName(String name) {
    return !name.matches(".*[/\\\\:*?\"<>|].*");
  }

  private boolean folderExists(String name) {
    if (this.currentDirectory == null || name == null || name.isEmpty()) {
      return false;
    }
    File folder = new File(this.currentDirectory, name);
    return folder.exists();
  }

  private File initializeHomeDirectory() {
    File homeDir = null;
    if (this.options.getInitialDirectory() != null) {
      homeDir = new File(this.options.getInitialDirectory().trim());
    }
    if (homeDir == null) {
      File externalStorageDir = Environment.getExternalStorageDirectory();
      File homeDir2 = externalStorageDir != null ? externalStorageDir : new File("/");
      return homeDir2;
    }
    return homeDir;
  }

  private File initializeCurrentDirectory() {
    String lastDir;
    if (this.options.getInitialDirectory() != null
        && !this.options.getInitialDirectory().trim().isEmpty()) {
      File initialDir = new File(this.options.getInitialDirectory().trim());
      if (initialDir.exists() && initialDir.isDirectory() && initialDir.canRead()) {
        return initialDir;
      }
    }
    if (this.options.isRememberLastDirectory()
        && (lastDir = this.sharedPreferences.getString(KEY_LAST_DIRECTORY, null)) != null
        && !lastDir.trim().isEmpty()) {
      File lastDirectory = new File(lastDir.trim());
      if (lastDirectory.exists() && lastDirectory.isDirectory() && lastDirectory.canRead()) {
        return lastDirectory;
      }
    }
    File externalStorageDir = Environment.getExternalStorageDirectory();
    return externalStorageDir != null ? externalStorageDir : new File("/");
  }

  private void loadPersistedPreferences() {
    if (this.options.isPersistPreferences()) {
      String layoutStyleStr = this.sharedPreferences.getString(KEY_LAYOUT_STYLE, null);
      if (layoutStyleStr != null) {
        try {
          this.options.setLayoutStyle(FilePickerOptions.LayoutStyle.valueOf(layoutStyleStr));
          this.layoutStyle = this.options.getLayoutStyle();
        } catch (IllegalArgumentException e) {
        }
      }
      String sortByStr = this.sharedPreferences.getString(KEY_SORT_BY, null);
      if (sortByStr != null) {
        try {
          this.options.setSortBy(FilePickerOptions.SortBy.valueOf(sortByStr));
        } catch (IllegalArgumentException e2) {
        }
      }
    }
  }

  private void savePersistedPreferences() {
    if (this.options.isPersistPreferences()) {
      this.sharedPreferences
          .edit()
          .putString(KEY_LAYOUT_STYLE, this.options.getLayoutStyle().name())
          .putString(KEY_SORT_BY, this.options.getSortBy().name())
          .apply();
    }
  }

  private void createNewFolder(String folderName) {
    File newFolder = new File(this.currentDirectory, folderName);
    if (newFolder.exists()) {
      Toast.makeText(requireContext(), R.string.folder_already_exists, Toast.LENGTH_SHORT).show();
    } else if (newFolder.mkdirs()) {
      this.newFolderToHighlight = newFolder.getAbsolutePath();
      loadFiles(this.currentDirectory, false);
    } else {
      Toast.makeText(requireContext(), R.string.failed_to_create_folder, Toast.LENGTH_SHORT).show();
    }
  }

  public void loadFiles(File root) {
    loadFiles(root, false);
  }

  private void loadFiles(final File root, final boolean preserveScroll) {
    final int requestId = ++this.loadRequestId;
    if (root == null || !root.exists() || !root.canRead()) {
      this.mainHandler.post(
          new Runnable() {
            @Override
            public final void run() {
              showLoadingState();
            }
          });
      return;
    }
    this.currentDirectory = root;
    if (this.navigationManager != null) {
      this.navigationManager.setCurrentDirectory(root);
    }
    if (this.pullToRefresh == null || !this.pullToRefresh.isRefreshing()) {
      this.progressBar.setVisibility(View.VISIBLE);
    }
    if (!preserveScroll) {
      this.filesRecyclerView.setVisibility(View.GONE);
    }
    this.executor.execute(
        new Runnable() {
          @Override
          public final void run() {
            navigateAndLoad(root, preserveScroll, requestId);
          }
        });
  }

  void showLoadingState() {
    if (this.rootView != null) {
      this.progressBar.setVisibility(View.GONE);
      stopRefreshing();
      this.filesRecyclerView.setVisibility(View.GONE);
      this.emptyState.setVisibility(View.VISIBLE);
      ImageView emptyIcon = (ImageView) this.emptyState.findViewById(R.id.empty_state_icon);
      TextView emptyMessage = (TextView) this.emptyState.findViewById(R.id.empty_state_message);
      if (emptyIcon != null) {
        emptyIcon.setImageResource(R.drawable.outline_folder_24);
      }
      if (emptyMessage != null) {
        emptyMessage.setText(R.string.error_cannot_access_directory);
      }
      Toast.makeText(getContext(), R.string.error_cannot_access_directory, Toast.LENGTH_SHORT)
          .show();
    }
  }

  void navigateAndLoad(final File root, final boolean preserveScroll, final int requestId) {
    this.navigationManager.navigateTo(root);
    List<File> files = this.navigationManager.listFiles();
    final List<File> filteredFiles = this.navigationManager.filterFiles(files);
    this.sortManager.sortFiles(filteredFiles);
    this.mainHandler.post(
        new Runnable() {
          @Override
          public final void run() {
            if (requestId == FilePickerDialogFragment.this.loadRequestId) {
              displayLoadedFiles(filteredFiles, root, preserveScroll);
            }
          }
        });
  }

  void displayLoadedFiles(List finalFiles, File root, boolean preserveScroll) {
    if (this.rootView == null || getContext() == null) {
      return;
    }
    this.currentDirFiles = finalFiles;
    if (this.breadcrumbAdapter != null) {
      this.breadcrumbAdapter.setPath(root);
      if (this.breadcrumbsRecyclerView != null
          && this.breadcrumbAdapter.getItemCount() > 0
          && !preserveScroll) {
        this.breadcrumbsRecyclerView.smoothScrollToPosition(
            this.breadcrumbAdapter.getItemCount() - 1);
      }
    }
    this.allFiles = finalFiles;
    updateActionButtonVisibility();
    if (!this.searchQuery.isEmpty()) {
      filterFiles();
      return;
    }
    if (this.adapter != null) {
      this.adapter.setFiles(root, finalFiles, preserveScroll);
    }
    this.progressBar.setVisibility(View.GONE);
    stopRefreshing();
    if (finalFiles.isEmpty()) {
      this.filesRecyclerView.setVisibility(View.GONE);
      this.emptyState.setVisibility(View.VISIBLE);
      ImageView emptyIcon = (ImageView) this.emptyState.findViewById(R.id.empty_state_icon);
      TextView emptyMessage = (TextView) this.emptyState.findViewById(R.id.empty_state_message);
      if (emptyIcon != null) {
        emptyIcon.setImageResource(R.drawable.outline_folder_24);
      }
      if (emptyMessage != null) {
        emptyMessage.setText(R.string.folder_is_empty);
      }
    } else {
      this.filesRecyclerView.setVisibility(View.VISIBLE);
      this.emptyState.setVisibility(View.GONE);
      if (!preserveScroll) {
        this.filesRecyclerView.scrollToPosition(0);
      }
    }
    if (this.newFolderToHighlight != null && this.adapter != null) {
      final String folderPath = this.newFolderToHighlight;
      this.newFolderToHighlight = null;
      int position = this.adapter.getFilePosition(folderPath);
      if (position >= 0) {
        this.filesRecyclerView.scrollToPosition(position);
        this.pendingHighlightRunnable =
            new Runnable() {
              @Override
              public final void run() {
                highlightNewFolder(folderPath);
              }
            };
        this.filesRecyclerView.postDelayed(this.pendingHighlightRunnable, 100L);
      }
    }
  }

  void highlightNewFolder(String folderPath) {
    if (this.adapter != null && this.rootView != null) {
      this.adapter.highlightFile(folderPath);
    }
  }

  public void filterFiles() {
    if (this.adapter == null) {
      return;
    }
    this.searchManager.filterFiles(
        this.currentDirectory, this.currentDirFiles, this.searchExecutor, this.mainHandler);
  }

  private void stopRefreshing() {
    if (this.pullToRefresh == null) {
      return;
    }
    long elapsed = System.currentTimeMillis() - this.refreshStartTime;
    long remaining = MIN_REFRESH_DURATION_MS - elapsed;
    if (remaining > 0) {
      this.pullToRefresh.postDelayed(
          new Runnable() {
            @Override
            public final void run() {
              finishRefreshing();
            }
          },
          remaining);
    } else {
      this.pullToRefresh.setRefreshing(false);
    }
  }

  void finishRefreshing() {
    if (this.pullToRefresh != null) {
      this.pullToRefresh.setRefreshing(false);
    }
  }

  public void updateVisibility(List<File> results) {
    this.progressBar.setVisibility(View.GONE);
    stopRefreshing();
    if (results.isEmpty()) {
      this.filesRecyclerView.setVisibility(View.GONE);
      this.emptyState.setVisibility(View.VISIBLE);
      this.searchManager.updateEmptyState(true, this.searchQuery);
    } else {
      this.filesRecyclerView.setVisibility(View.VISIBLE);
      this.emptyState.setVisibility(View.GONE);
    }
  }

  private String getNoSelectionMessage() {
    switch (this.options.getSelectionMode()) {
      case FOLDER:
        return getString(R.string.no_folder_selected);
      case BOTH:
        return getString(R.string.no_item_selected);
      case FILE:
        return getString(R.string.no_file_selected);
      default:
        return getString(R.string.no_file_selected);
    }
  }

  private void updateSubtitle() {
    if (this.toolbar == null) {
      return;
    }
    int count = this.adapter != null ? this.adapter.getSelectedFiles().size() : 0;
    if (count > 0) {
      this.toolbar.setSubtitle(getString(R.string.selected_count, Integer.valueOf(count)));
      return;
    }
    String sortText = "";
    switch (this.options.getSortBy()) {
      case NAME_ASC:
        sortText = getString(R.string.sort_name_asc);
        break;
      case NAME_DESC:
        sortText = getString(R.string.sort_name_desc);
        break;
      case SIZE_ASC:
        sortText = getString(R.string.sort_size_asc);
        break;
      case SIZE_DESC:
        sortText = getString(R.string.sort_size_desc);
        break;
      case DATE_MODIFIED_ASC:
        sortText = getString(R.string.sort_date_asc);
        break;
      case DATE_MODIFIED_DESC:
        sortText = getString(R.string.sort_date_desc);
        break;
    }
    this.toolbar.setSubtitle(getString(R.string.sorted_by, sortText));
  }

  private void attachSwipeDownToDismiss(View view) {
    if (view == null || getContext() == null) {
      return;
    }
    final float density = getContext().getResources().getDisplayMetrics().density;
    final GestureDetector detector =
        new GestureDetector(
            getContext(),
            new GestureDetector.SimpleOnGestureListener() {
              @Override
              public boolean onFling(
                  MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null) {
                  return false;
                }
                float dy = e2.getY() - e1.getY();
                float dx = Math.abs(e2.getX() - e1.getX());
                if (dy > 40f * density && dy > dx && velocityY > 250f * density) {
                  FilePickerDialogFragment.this.searchManager.hideSearch();
                  return true;
                }
                return false;
              }
            });
    attachSwipeDownListener(view, detector);
  }

  private void attachSwipeDownListener(View view, GestureDetector detector) {
    view.setOnTouchListener(
        (v, event) -> {
          boolean handled = detector.onTouchEvent(event);
          return event.getAction() == MotionEvent.ACTION_UP && handled;
        });
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++) {
        attachSwipeDownListener(group.getChildAt(i), detector);
      }
    }
  }

  private void updateSelectButtonText() {
    MaterialButton selectButton;
    String baseText;
    int selectionLabelResId;
    int baseLabelResId;
    updateSubtitle();
    if (this.rootView != null
        && this.adapter != null
        && (selectButton = (MaterialButton) this.rootView.findViewById(R.id.select)) != null) {
      int count = this.adapter.getSelectedFiles().size();
      if (count == 0) {
        if (this.options.getSelectionMode() == FilePickerOptions.SelectionMode.FOLDER) {
          baseLabelResId = R.string.select_folder;
        } else {
          baseLabelResId =
              this.options.getSelectionMode() == FilePickerOptions.SelectionMode.FILE
                  ? R.string.select_file
                  : R.string.select_items;
        }
        baseText = getString(baseLabelResId);
      } else {
        if (this.options.getSelectionMode() == FilePickerOptions.SelectionMode.FOLDER) {
          selectionLabelResId = R.string.select_folder;
        } else {
          selectionLabelResId =
              this.options.getSelectionMode() == FilePickerOptions.SelectionMode.FILE
                  ? R.string.select_file
                  : R.string.select_items;
        }
        String baseText2 = getString(selectionLabelResId);
        baseText = baseText2 + " (" + count + ")";
      }
      selectButton.setText(baseText);
    }
  }

  private void toggleSearch() {
    if (this.searchManager != null) {
      this.searchManager.toggleSearch();
    }
  }

  private void showSortMenu() {
    Context context = getContext();
    if (context == null) {
      return;
    }
    PopupMenu popupMenu = new PopupMenu(context, this.actionSort);
    popupMenu.getMenuInflater().inflate(R.menu.sort_menu, popupMenu.getMenu());
    FilePickerOptions.SortBy currentSortBy = this.options.getSortBy();
    int checkedItemId = R.id.sort_name_asc;
    switch (currentSortBy) {
      case NAME_ASC:
        checkedItemId = R.id.sort_name_asc;
        break;
      case NAME_DESC:
        checkedItemId = R.id.sort_name_desc;
        break;
      case SIZE_ASC:
        checkedItemId = R.id.sort_size_asc;
        break;
      case SIZE_DESC:
        checkedItemId = R.id.sort_size_desc;
        break;
      case DATE_MODIFIED_ASC:
        checkedItemId = R.id.sort_date_asc;
        break;
      case DATE_MODIFIED_DESC:
        checkedItemId = R.id.sort_date_desc;
        break;
    }
    popupMenu.getMenu().findItem(checkedItemId).setChecked(true);
    popupMenu.setOnMenuItemClickListener(
        new PopupMenu.OnMenuItemClickListener() {
          @Override
          public final boolean onMenuItemClick(MenuItem menuItem) {
            return handleSortSelection(menuItem);
          }
        });
    popupMenu.show();
  }

  boolean handleSortSelection(MenuItem item) {
    int itemId = item.getItemId();
    if (itemId == R.id.sort_name_asc) {
      this.options.setSortBy(FilePickerOptions.SortBy.NAME_ASC);
    } else if (itemId == R.id.sort_name_desc) {
      this.options.setSortBy(FilePickerOptions.SortBy.NAME_DESC);
    } else if (itemId == R.id.sort_size_asc) {
      this.options.setSortBy(FilePickerOptions.SortBy.SIZE_ASC);
    } else if (itemId == R.id.sort_size_desc) {
      this.options.setSortBy(FilePickerOptions.SortBy.SIZE_DESC);
    } else if (itemId == R.id.sort_date_asc) {
      this.options.setSortBy(FilePickerOptions.SortBy.DATE_MODIFIED_ASC);
    } else if (itemId == R.id.sort_date_desc) {
      this.options.setSortBy(FilePickerOptions.SortBy.DATE_MODIFIED_DESC);
    }
    savePersistedPreferences();
    updateSubtitle();
    if (!this.searchQuery.isEmpty()) {
      this.sortManager.sortFiles(this.lastSearchResults);
      if (this.adapter != null) {
        this.adapter.setFiles(this.currentDirectory, this.lastSearchResults, false);
      }
    } else {
      loadFiles(this.currentDirectory, true);
    }
    return true;
  }

  public void updateActionButtonVisibility() {
    boolean hasPermission =
        this.permissionManager != null && this.permissionManager.hasStoragePermission();
    if (this.actionSelectAll != null) {
      if (this.options.isMultipleSelection() && hasPermission) {
        this.actionSelectAll.setVisibility(View.VISIBLE);
        updateSelectAllButton();
      } else {
        this.actionSelectAll.setVisibility(View.GONE);
      }
    }
    if (this.fabCreateFolder != null) {
      if (shouldShowFab() && this.fabCreateFolder.getVisibility() != 0) {
        showFab();
      } else if (!shouldShowFab() && this.fabCreateFolder.getVisibility() == View.VISIBLE) {
        hideFab();
      }
    }
  }

  public boolean shouldShowFab() {
    boolean hasPermission =
        this.permissionManager != null && this.permissionManager.hasStoragePermission();
    return hasPermission
        && this.options.isShowCreateFolderButton()
        && this.options.getSelectionMode() != FilePickerOptions.SelectionMode.FILE
        && (this.searchManager == null || !this.searchManager.isSearchVisible());
  }

  public void showFab() {
    if (this.fabCreateFolder == null || getContext() == null) {
      return;
    }
    this.fabCreateFolder.show();
    this.fabBottomPaddingPx =
        (int) (FAB_LIST_BOTTOM_PADDING_DP * getContext().getResources().getDisplayMetrics().density);
    updateListBottomPadding();
  }

  public void hideFab() {
    if (this.fabCreateFolder == null) {
      return;
    }
    this.fabCreateFolder.hide();
    this.fabBottomPaddingPx = 0;
    updateListBottomPadding();
  }

  private void updateListBottomPadding() {
    if (this.filesRecyclerView == null || getContext() == null) {
      return;
    }
    int paddingPx =
        this.fabCreateFolder != null && this.fabCreateFolder.getVisibility() == View.VISIBLE
            ? this.fabBottomPaddingPx
            : 0;
    this.filesRecyclerView.setPadding(
        this.filesRecyclerView.getPaddingLeft(),
        this.filesRecyclerView.getPaddingTop(),
        this.filesRecyclerView.getPaddingRight(),
        paddingPx);
    this.filesRecyclerView.setClipToPadding(paddingPx > 0);
  }

  private void updateSelectAllButton() {
    if (this.actionSelectAll == null
        || this.adapter == null
        || !this.options.isMultipleSelection()) {
      return;
    }
    boolean hasSelection = !this.adapter.getSelectedFiles().isEmpty();
    this.actionSelectAll.setIconResource(
        hasSelection ? R.drawable.rounded_deselect_all_24 : R.drawable.rounded_select_all_24);
    this.actionSelectAll.setContentDescription(
        getString(hasSelection ? R.string.deselect_all : R.string.select_all));
  }

  private void toggleSelectAll() {
    if (this.adapter != null) {
      if (this.adapter.getSelectableItemCount() == 0) {
        Toast.makeText(requireContext(), R.string.no_items_to_select, Toast.LENGTH_SHORT).show();
      } else if (!this.adapter.getSelectedFiles().isEmpty()) {
        this.adapter.clearSelection();
      } else {
        this.adapter.selectAll();
      }
    }
  }

  private void toggleLayoutStyle() {
    Context context = getContext();
    if (context == null || this.actionLayout == null) {
      return;
    }
    if (this.layoutStyle == FilePickerOptions.LayoutStyle.LIST) {
      this.layoutStyle = FilePickerOptions.LayoutStyle.GRID;
      this.actionLayout.setIconResource(R.drawable.rounded_grid_view_24);
    } else {
      this.layoutStyle = FilePickerOptions.LayoutStyle.LIST;
      this.actionLayout.setIconResource(R.drawable.rounded_view_list_24);
    }
    this.options.setLayoutStyle(this.layoutStyle);
    savePersistedPreferences();
    List<File> savedSelection =
        this.adapter != null ? this.adapter.getSelectedFiles() : new ArrayList<File>();
    int firstVisiblePosition = 0;
    if (this.filesRecyclerView.getLayoutManager() instanceof LinearLayoutManager) {
      firstVisiblePosition =
          ((LinearLayoutManager) this.filesRecyclerView.getLayoutManager())
              .findFirstVisibleItemPosition();
    }
    boolean wasSearching = !this.searchQuery.isEmpty();
    FileAdapter newAdapter = new FileAdapter(context, this.options, this);
    if (this.filesRecyclerView == null) {
      return;
    }
    this.adapter = newAdapter;
    this.filesRecyclerView.setAdapter(this.adapter);
    if (wasSearching) {
      this.adapter.setSearchState(true, this.searchQuery);
      this.adapter.setFiles(this.currentDirectory, this.lastSearchResults, false);
    } else {
      this.adapter.setFiles(this.currentDirectory, this.currentDirFiles, false);
    }
    this.adapter.setSelectedFiles(savedSelection);
    applyLayoutStyle();
    if (firstVisiblePosition > 0) {
      this.filesRecyclerView.scrollToPosition(firstVisiblePosition);
    }
  }

  private void applyLayoutStyle() {
    if (this.filesRecyclerView == null || getContext() == null) {
      return;
    }
    switch (this.layoutStyle) {
      case LIST:
        this.filesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        break;
      case GRID:
        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        float dpWidth = displayMetrics.widthPixels / displayMetrics.density;
        int orientation = getResources().getConfiguration().orientation;
        int minDpPerItem =
            orientation == 2 ? GRID_ITEM_MIN_DP_LANDSCAPE : GRID_ITEM_MIN_DP_PORTRAIT;
        int spanCount = (int) (dpWidth / minDpPerItem);
        if (spanCount < 2) {
          spanCount = 2;
        }
        if (spanCount > 10) {
          spanCount = 10;
        }
        this.filesRecyclerView.setLayoutManager(new GridLayoutManager(getContext(), spanCount));
        break;
    }
    updateActionButtonVisibility();
  }

  private void updatePullToRefreshState() {
    if (this.pullToRefresh == null) {
      return;
    }
    boolean hasPermission =
        this.permissionManager != null && this.permissionManager.hasStoragePermission();
    boolean isSearchVisible = this.searchManager != null && this.searchManager.isSearchVisible();
    this.pullToRefresh.setEnabled(hasPermission && !isSearchVisible);
  }

  public void updatePermissionUI() {
    boolean hasPermission =
        this.permissionManager != null && this.permissionManager.hasStoragePermission();
    if (this.permissionState != null) {
      this.permissionState.setVisibility(hasPermission ? 8 : 0);
    }
    if (this.filesRecyclerView != null) {
      this.filesRecyclerView.setVisibility(hasPermission ? 0 : 8);
    }
    if (this.breadcrumbsRecyclerView != null) {
      this.breadcrumbsRecyclerView.setVisibility(hasPermission ? 0 : 8);
    }
    if (this.breadcrumbHome != null) {
      this.breadcrumbHome.setVisibility(hasPermission ? 0 : 8);
    }
    if (this.pullToRefresh != null) {
      updatePullToRefreshState();
    }
    if (!hasPermission && this.searchManager != null && this.searchManager.isSearchVisible()) {
      this.searchManager.hideSearch();
    }
    View actionBarContainer = this.rootView.findViewById(R.id.action_bar_container);
    if (actionBarContainer != null) {
      actionBarContainer.setVisibility(hasPermission ? 0 : 8);
    }
    if (this.emptyState != null && !hasPermission) {
      this.emptyState.setVisibility(View.GONE);
    }
    updateActionButtonVisibility();
  }

  @Override
  public void onCancel(DialogInterface dialog) {
    super.onCancel(dialog);
    if (this.callback != null) {
      deliverCancelled();
      this.callback.onPickerCancelled();
    }
  }
}

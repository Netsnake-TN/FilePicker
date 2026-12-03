package com.expressive.filepicker.adapters;

import android.content.Context;
import android.graphics.Color;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import com.expressive.filepicker.FilePickerOptions;
import com.expressive.filepicker.R;
import com.expressive.filepicker.managers.FilePreviewManager;
import com.expressive.filepicker.utils.FileIcon;
import com.expressive.filepicker.utils.FileTypeUtils;
import com.google.android.material.card.MaterialCardView;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

public class FileAdapter extends RecyclerView.Adapter<FileAdapter.FileViewHolder> {
  private static final ThreadLocal<SimpleDateFormat> DATE_FORMAT =
      new ThreadLocal<SimpleDateFormat>() {
        @Override
        protected SimpleDateFormat initialValue() {
          return new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());
        }
      };
  private final int colorOnSecondaryContainer;
  private final int colorPrimary;
  private final int colorSecondaryContainer;
  private final Context context;
  private File currentRoot;
  private final FilePickerOptions.LayoutStyle layoutStyle;
  private final OnFileClickListener listener;
  private final FilePickerOptions options;
  private List<File> files = new CopyOnWriteArrayList();
  private List<File> selectedFiles = new CopyOnWriteArrayList();
  private boolean isSelectionModeActive = false;
  private boolean isSearching = false;
  private String searchQuery = "";
  private String highlightedFilePath = null;

  public interface OnFileClickListener {
    void onFolderClick(File file);

    void onLongClick(File file);

    void onParentDirectoryClick();

    void onSelectionChanged(int selectedCount);
  }

  public String formatDate(long timestamp) {
    return DATE_FORMAT.get().format(new Date(timestamp));
  }

  public FileAdapter(Context context, FilePickerOptions options, OnFileClickListener listener) {
    this.context = context;
    this.options = options;
    this.layoutStyle = options.getLayoutStyle();
    this.listener = listener;
    this.colorPrimary =
        resolveColorAttr(
            context,
            R.attr.filePickerPrimaryColor,
            resolveColorAttr(
                context, androidx.appcompat.R.attr.colorPrimary, Color.parseColor("#6750A4")));
    this.colorSecondaryContainer =
        resolveColorAttr(
            context,
            R.attr.filePickerSecondaryContainerColor,
            resolveColorAttr(
                context,
                com.google.android.material.R.attr.colorSecondaryContainer,
                Color.parseColor("#E1E2EC")));
    this.colorOnSecondaryContainer =
        resolveColorAttr(
            context,
            R.attr.filePickerOnSecondaryContainerColor,
            resolveColorAttr(
                context,
                com.google.android.material.R.attr.colorOnSecondaryContainer,
                Color.parseColor("#1B1B1F")));
  }

  private int resolveColorAttr(Context context, int attr, int defaultColor) {
    TypedValue typedValue = new TypedValue();
    if (context.getTheme().resolveAttribute(attr, typedValue, true)) {
      return typedValue.data;
    }
    return defaultColor;
  }

  public void setFiles(File root, List<File> newFiles) {
    setFiles(root, newFiles, true);
  }

  public void setFiles(File root, List<File> newFiles, boolean useDiffUtil) {
    this.currentRoot = root;
    List<File> newFileList = new CopyOnWriteArrayList<>();
    newFileList.addAll(newFiles);
    if (useDiffUtil && !this.files.isEmpty()) {
      FileDiffUtil diffUtil = new FileDiffUtil(this.files, newFileList);
      DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(diffUtil);
      this.files.clear();
      this.files.addAll(newFileList);
      diffResult.dispatchUpdatesTo(this);
      return;
    }
    this.files.clear();
    this.files.addAll(newFileList);
    notifyDataSetChanged();
  }

  public void setSearchState(boolean searching, String query) {
    this.isSearching = searching;
    this.searchQuery = query != null ? query.toLowerCase(Locale.getDefault()) : "";
    notifyItemRangeChanged(0, this.files.size());
  }

  public void highlightFile(String filePath) {
    this.highlightedFilePath = filePath;
    for (int i = 0; i < this.files.size(); i++) {
      if (this.files.get(i).getAbsolutePath().equals(filePath)) {
        notifyItemChanged(i);
        return;
      }
    }
  }

  public int getFilePosition(String filePath) {
    for (int i = 0; i < this.files.size(); i++) {
      if (this.files.get(i).getAbsolutePath().equals(filePath)) {
        return i;
      }
    }
    return -1;
  }

  public void highlightSearchText(TextView textView, String text) {
    if (this.isSearching && this.searchQuery != null && !this.searchQuery.isEmpty()) {
      String query = this.searchQuery;
      int startPos = -1;
      for (int i = 0; i <= text.length() - query.length(); i++) {
        if (text.regionMatches(true, i, query, 0, query.length())) {
          startPos = i;
          break;
        }
      }
      if (startPos != -1) {
        SpannableString spannable = new SpannableString(text);
        while (startPos != -1) {
          int endPos = query.length() + startPos;
          spannable.setSpan(new ForegroundColorSpan(this.colorPrimary), startPos, endPos, 33);
          spannable.setSpan(new StyleSpan(1), startPos, endPos, 33);
          startPos = -1;
          for (int i = endPos; i <= text.length() - query.length(); i++) {
            if (text.regionMatches(true, i, query, 0, query.length())) {
              startPos = i;
              break;
            }
          }
        }
        textView.setText(spannable);
        return;
      }
      textView.setText(text);
      return;
    }
    textView.setText(text);
  }

  public List<File> getSelectedFiles() {
    return new ArrayList(this.selectedFiles);
  }

  public void setSelectedFiles(List<File> selected) {
    this.selectedFiles.clear();
    this.selectedFiles.addAll(selected);
    this.isSelectionModeActive = !this.selectedFiles.isEmpty();
    notifyItemRangeChanged(0, this.files.size());
  }

  public void clearSelection() {
    if (this.selectedFiles.isEmpty()) {
      return;
    }
    this.selectedFiles.clear();
    this.isSelectionModeActive = false;
    notifyItemRangeChanged(0, this.files.size());
    if (this.listener != null) {
      this.listener.onSelectionChanged(0);
    }
  }

  public void selectAll() {
    int rangeEnd = this.files.size() - 1;
    this.selectedFiles.clear();
    for (int i = 0; i < this.files.size(); i++) {
      File f = this.files.get(i);
      if (shouldSelectFile(f)) {
        this.selectedFiles.add(f);
      }
    }
    this.isSelectionModeActive = !this.selectedFiles.isEmpty();
    notifyItemRangeChanged(0, (rangeEnd - 0) + 1);
    if (this.listener != null) {
      this.listener.onSelectionChanged(this.selectedFiles.size());
    }
  }

  public boolean areAllFilesSelected() {
    int selectableCount = getSelectableItemCount();
    return selectableCount > 0 && this.selectedFiles.size() == selectableCount;
  }

  public int getSelectableItemCount() {
    int count = 0;
    for (int i = 0; i < this.files.size(); i++) {
      File f = this.files.get(i);
      if (shouldSelectFile(f)) {
        count++;
      }
    }
    return count;
  }

  public boolean shouldSelectFile(File file) {
    switch (this.options.getSelectionMode()) {
      case FOLDER:
        return file.isDirectory();
      case FILE:
        return !file.isDirectory();
      case BOTH:
        return true;
      default:
        return true;
    }
  }

  public boolean shouldShowCheckbox(File file) {
    boolean selectable;
    switch (this.options.getSelectionMode()) {
      case FOLDER:
        selectable = file.isDirectory();
        break;
      case FILE:
        selectable = !file.isDirectory();
        break;
      case BOTH:
        selectable = true;
        break;
      default:
        return false;
    }
    // In file mode the row itself selects, so a checkbox would only be shown for
    // multi-selection. Folder and mixed modes still need a checkbox in single mode
    // because tapping a folder row always navigates into it.
    return selectable
        && (this.options.isMultipleSelection()
            || this.options.getSelectionMode() != FilePickerOptions.SelectionMode.FILE);
  }

  public void setSelectionModeActive(boolean active) {
    this.isSelectionModeActive = active;
    notifyItemRangeChanged(0, this.files.size());
  }

  public boolean isSelectionModeActive() {
    return this.isSelectionModeActive;
  }

  @Override
  public FileViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
    int layoutRes;
    if (this.layoutStyle == FilePickerOptions.LayoutStyle.LIST) {
      layoutRes = R.layout.item_file;
    } else {
      layoutRes = R.layout.item_file_grid;
    }
    View itemView = LayoutInflater.from(parent.getContext()).inflate(layoutRes, parent, false);
    return new FileViewHolder(itemView);
  }

  @Override
  public void onBindViewHolder(FileViewHolder holder, int position) {
    File file = this.files.get(position);
    holder.bind(file);
  }

  @Override
  public void onViewRecycled(FileViewHolder holder) {
    super.onViewRecycled(holder);
  }

  @Override
  public int getItemCount() {
    return this.files.size();
  }

  private static class FileDiffUtil extends DiffUtil.Callback {
    private final List<File> newList;
    private final List<File> oldList;

    FileDiffUtil(List<File> oldList, List<File> newList) {
      this.oldList = oldList;
      this.newList = newList;
    }

    @Override
    public int getOldListSize() {
      return this.oldList.size();
    }

    @Override
    public int getNewListSize() {
      return this.newList.size();
    }

    @Override
    public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
      File oldFile = this.oldList.get(oldItemPosition);
      File newFile = this.newList.get(newItemPosition);
      return oldFile.getAbsolutePath().equals(newFile.getAbsolutePath());
    }

    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
      File oldFile = this.oldList.get(oldItemPosition);
      File newFile = this.newList.get(newItemPosition);
      return oldFile.getName().equals(newFile.getName())
          && oldFile.length() == newFile.length()
          && oldFile.lastModified() == newFile.lastModified()
          && oldFile.isDirectory() == newFile.isDirectory();
    }
  }

  class FileViewHolder extends RecyclerView.ViewHolder {
    CheckBox checkbox;
    TextView details;
    ImageView icon;
    MaterialCardView iconCard;
    CardView iconContainer;
    View itemContainer;
    View itemView;
    TextView name;
    View selectionIndicatorBackground;

    FileViewHolder(View itemView) {
      super(itemView);
      this.itemView = itemView;
      this.itemContainer = itemView.findViewById(R.id.item_container);
      if (this.itemContainer == null) {
        this.itemContainer = itemView;
      }
      this.iconContainer = (CardView) itemView.findViewById(R.id.icon_container);
      this.icon = (ImageView) itemView.findViewById(R.id.icon);
      this.name = (TextView) itemView.findViewById(R.id.name);
      this.details = (TextView) itemView.findViewById(R.id.details);
      this.checkbox = (CheckBox) itemView.findViewById(R.id.checkbox);
      this.selectionIndicatorBackground =
          itemView.findViewById(R.id.selection_indicator_background);
      this.iconCard = (MaterialCardView) itemView.findViewById(R.id.icon_card);
    }

    void bind(File file) {
      boolean isHighlighted =
          FileAdapter.this.highlightedFilePath != null
              && file.getAbsolutePath().equals(FileAdapter.this.highlightedFilePath);
      if (FileAdapter.this.layoutStyle == FilePickerOptions.LayoutStyle.GRID) {
        bindGridItem(file, isHighlighted);
      } else {
        bindListItem(file, isHighlighted);
      }
    }

    private void bindGridItem(final File file, boolean isHighlighted) {
      FileAdapter.this.cancelPreviousIconLoads(this.icon);
      if (this.iconCard != null) {
        this.iconCard.setCardBackgroundColor(FileAdapter.this.colorSecondaryContainer);
      }
      int defaultIconRes = FileTypeUtils.getFileTypeIcon(file);
      this.icon.setImageResource(defaultIconRes);
      this.icon.setContentDescription(file.getName());
      this.icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
      int padding =
          (int) (FileAdapter.this.context.getResources().getDisplayMetrics().density * 22.0f);
      this.icon.setPadding(padding, padding, padding, padding);
      String fileNameLower = file.getName().toLowerCase(Locale.getDefault());
      if (fileNameLower.endsWith(".swb")) {
        this.icon.setColorFilter(FileAdapter.this.colorPrimary);
      } else {
        this.icon.setColorFilter(FileAdapter.this.colorOnSecondaryContainer);
      }
      if (FileIcon.canLoadCustomIcon(file)) {
        this.icon.setPadding(0, 0, 0, 0);
        FileIcon.loadIconForFile(FileAdapter.this.context, this.icon, file);
      } else if (FileTypeUtils.isPreviewable(file)) {
        this.icon.setPadding(0, 0, 0, 0);
        this.icon.clearColorFilter();
        this.icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        FilePreviewManager.getInstance().loadPreview(file, this.icon, FileAdapter.this.context);
      }
      FileAdapter.this.highlightSearchText(this.name, file.getName());
      if (this.details != null) {
        if (FileAdapter.this.isSearching && FileAdapter.this.currentRoot != null) {
          this.details.setText(FileAdapter.this.getRelativePath(file));
        } else if (file.isDirectory()) {
          if (FileAdapter.this.options.isShowFolderInfo()) {
            this.details.setText(
                FileAdapter.this.formatDate(file.lastModified())
                    + " | "
                    + FileAdapter.this.getFolderInfo(file));
          } else {
            this.details.setText(FileAdapter.this.formatDate(file.lastModified()));
          }
        } else {
          this.details.setText(
              FileAdapter.this.formatDate(file.lastModified())
                  + " | "
                  + FileAdapter.this.getSize(file));
        }
      }
      boolean showCheckbox = FileAdapter.this.shouldShowCheckbox(file);
      if (this.checkbox != null) {
        this.checkbox.setVisibility(showCheckbox ? 0 : 8);
        this.checkbox.setOnCheckedChangeListener(null);
        this.checkbox.setChecked(FileAdapter.this.selectedFiles.contains(file));

        this.checkbox.setContentDescription(file.getName());
        if (showCheckbox) {
          this.checkbox.setOnClickListener(
              new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                  toggleFileSelection(file, view);
                }
              });
        }
      }
      boolean isSelected = FileAdapter.this.selectedFiles.contains(file);
      if (this.selectionIndicatorBackground != null) {
        if (isHighlighted) {
          this.selectionIndicatorBackground.setVisibility(View.VISIBLE);
          this.selectionIndicatorBackground.setAlpha(0.12f);
          this.selectionIndicatorBackground
              .animate()
              .alpha(0.4f)
              .setDuration(300L)
              .setInterpolator(new AccelerateDecelerateInterpolator())
              .withEndAction(
                  new Runnable() {
                    @Override
                    public final void run() {
                      animateSelectionIndicatorDim();
                    }
                  })
              .start();
        } else if (isSelected) {
          this.selectionIndicatorBackground.setVisibility(View.VISIBLE);
          this.selectionIndicatorBackground.setAlpha(0.12f);
          this.selectionIndicatorBackground.animate().cancel();
        } else {
          this.selectionIndicatorBackground.animate().cancel();
          this.selectionIndicatorBackground.setVisibility(View.GONE);
        }
      }
      this.itemContainer.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
              delegateItemClick(file, view);
            }
          });
      this.itemContainer.setOnLongClickListener(
          new View.OnLongClickListener() {
            @Override
            public final boolean onLongClick(View view) {
              return handleLongClickSelection(file, view);
            }
          });
    }

    void toggleFileSelection(File file, View v) {
      toggleSelection(file);
    }

    void animateSelectionIndicatorDim() {
      this.selectionIndicatorBackground
          .animate()
          .alpha(0.12f)
          .setDuration(300L)
          .setInterpolator(new AccelerateDecelerateInterpolator())
          .withEndAction(
              new Runnable() {
                @Override
                public final void run() {
                  animateSelectionIndicatorHighlight();
                }
              })
          .start();
    }

    void animateSelectionIndicatorHighlight() {
      this.selectionIndicatorBackground
          .animate()
          .alpha(0.4f)
          .setDuration(300L)
          .setInterpolator(new AccelerateDecelerateInterpolator())
          .withEndAction(
              new Runnable() {
                @Override
                public final void run() {
                  animateSelectionIndicatorDimGrid();
                }
              })
          .start();
    }

    void animateSelectionIndicatorDimGrid() {
      this.selectionIndicatorBackground
          .animate()
          .alpha(0.12f)
          .setDuration(300L)
          .setInterpolator(new AccelerateDecelerateInterpolator())
          .withEndAction(
              new Runnable() {
                @Override
                public final void run() {
                  clearSelectionIndicator();
                }
              })
          .start();
    }

    void clearSelectionIndicator() {
      this.selectionIndicatorBackground.setVisibility(View.GONE);
      FileAdapter.this.highlightedFilePath = null;
    }

    void delegateItemClick(File file, View v) {
      handleItemClick(file);
    }

    boolean handleLongClickSelection(File file, View v) {
      if (FileAdapter.this.options.isMultipleSelection()
          && FileAdapter.this.shouldSelectFile(file)) {
        toggleSelection(file);
        if (FileAdapter.this.listener != null) {
          FileAdapter.this.listener.onLongClick(file);
          return true;
        }
        return true;
      }
      return true;
    }

    private void bindListItem(final File file, boolean isHighlighted) {
      FileAdapter.this.cancelPreviousIconLoads(this.icon);
      int defaultIconRes = FileTypeUtils.getFileTypeIcon(file);
      if (this.iconContainer != null) {
        this.iconContainer.setCardBackgroundColor(FileAdapter.this.colorSecondaryContainer);
      }
      this.icon.setImageResource(defaultIconRes);
      this.icon.setContentDescription(file.getName());
      this.icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
      this.icon.setPadding(0, 0, 0, 0);
      this.icon.clearColorFilter();
      if (file.getName().toLowerCase(Locale.getDefault()).endsWith(".swb")) {
        this.icon.setColorFilter(FileAdapter.this.colorPrimary);
        this.icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
      } else {
        this.icon.setColorFilter(FileAdapter.this.colorOnSecondaryContainer);
      }
      if (FileIcon.canLoadCustomIcon(file)) {
        FileIcon.loadIconForFile(FileAdapter.this.context, this.icon, file);
      } else if (FileTypeUtils.isPreviewable(file)) {
        this.icon.clearColorFilter();
        this.icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        FilePreviewManager.getInstance().loadPreview(file, this.icon, FileAdapter.this.context);
      }
      FileAdapter.this.highlightSearchText(this.name, file.getName());
      if (FileAdapter.this.isSearching && FileAdapter.this.currentRoot != null) {
        this.details.setText(FileAdapter.this.getRelativePath(file));
      } else if (file.isDirectory()) {
        if (FileAdapter.this.options.isShowFolderInfo()) {
          this.details.setText(
              FileAdapter.this.formatDate(file.lastModified())
                  + " | "
                  + FileAdapter.this.getFolderInfo(file));
        } else {
          this.details.setText(FileAdapter.this.formatDate(file.lastModified()));
        }
      } else {
        this.details.setText(
            FileAdapter.this.formatDate(file.lastModified())
                + " | "
                + FileAdapter.this.getSize(file));
      }
      boolean showCheckbox = FileAdapter.this.shouldShowCheckbox(file);
      this.checkbox.setVisibility(showCheckbox ? 0 : 8);
      this.checkbox.setOnCheckedChangeListener(null);
      this.checkbox.setChecked(FileAdapter.this.selectedFiles.contains(file));

      this.checkbox.setContentDescription(file.getName());
      boolean isSelected = FileAdapter.this.selectedFiles.contains(file);
      if (this.selectionIndicatorBackground != null) {
        if (isHighlighted) {
          this.selectionIndicatorBackground.setVisibility(View.VISIBLE);
          this.selectionIndicatorBackground.setAlpha(0.12f);
          this.selectionIndicatorBackground
              .animate()
              .alpha(0.4f)
              .setDuration(300L)
              .setInterpolator(new AccelerateDecelerateInterpolator())
              .withEndAction(
                  new Runnable() {
                    @Override
                    public final void run() {
                      animateHighlightFadeOut();
                    }
                  })
              .start();
        } else if (isSelected) {
          this.selectionIndicatorBackground.setVisibility(View.VISIBLE);
          this.selectionIndicatorBackground.setAlpha(0.12f);
          this.selectionIndicatorBackground.animate().cancel();
        } else {
          this.selectionIndicatorBackground.animate().cancel();
          this.selectionIndicatorBackground.setVisibility(View.GONE);
        }
      }
      this.itemContainer.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
              handleItemClickFromRow(file, view);
            }
          });
      this.itemContainer.setOnLongClickListener(
          new View.OnLongClickListener() {
            @Override
            public final boolean onLongClick(View view) {
              return handleLongClickFromRow(file, view);
            }
          });
      this.checkbox.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
              toggleSelectionFromCheckbox(file, view);
            }
          });
    }

    void animateHighlightFadeOut() {
      this.selectionIndicatorBackground
          .animate()
          .alpha(0.12f)
          .setDuration(300L)
          .setInterpolator(new AccelerateDecelerateInterpolator())
          .withEndAction(
              new Runnable() {
                @Override
                public final void run() {
                  animateHighlightFadeIn();
                }
              })
          .start();
    }

    void animateHighlightFadeIn() {
      this.selectionIndicatorBackground
          .animate()
          .alpha(0.4f)
          .setDuration(300L)
          .setInterpolator(new AccelerateDecelerateInterpolator())
          .withEndAction(
              new Runnable() {
                @Override
                public final void run() {
                  animateHighlightFadeEnd();
                }
              })
          .start();
    }

    void animateHighlightFadeEnd() {
      this.selectionIndicatorBackground
          .animate()
          .alpha(0.12f)
          .setDuration(300L)
          .setInterpolator(new AccelerateDecelerateInterpolator())
          .withEndAction(
              new Runnable() {
                @Override
                public final void run() {
                  clearHighlightAfterPulse();
                }
              })
          .start();
    }

    void clearHighlightAfterPulse() {
      this.selectionIndicatorBackground.setVisibility(View.GONE);
      FileAdapter.this.highlightedFilePath = null;
    }

    void handleItemClickFromRow(File file, View v) {
      handleItemClick(file);
    }

    boolean handleLongClickFromRow(File file, View v) {
      if (FileAdapter.this.options.isMultipleSelection()
          && FileAdapter.this.shouldSelectFile(file)) {
        toggleSelection(file);
        if (FileAdapter.this.listener != null) {
          FileAdapter.this.listener.onLongClick(file);
          return true;
        }
        return true;
      }
      return true;
    }

    void toggleSelectionFromCheckbox(File file, View v) {
      toggleSelection(file);
    }

    private void handleItemClick(File file) {
      // Folder rows always navigate, even while files are selected. Otherwise a
      // file picker gets stuck: the matching toggleSelection() call rejects the
      // folder and the user cannot reach files in another directory.
      if (file.isDirectory()) {
        if (FileAdapter.this.listener != null) {
          FileAdapter.this.listener.onFolderClick(file);
        }
        return;
      }
      toggleSelection(file);
    }

    private void toggleSelection(File file) {
      int position;
      if (FileAdapter.this.shouldSelectFile(file)
          && (position = FileAdapter.this.files.indexOf(file)) != -1) {
        if (FileAdapter.this.selectedFiles.contains(file)) {
          FileAdapter.this.selectedFiles.remove(file);
        } else {
          if (!FileAdapter.this.options.isMultipleSelection()
              && !FileAdapter.this.selectedFiles.isEmpty()) {
            File oldFile = (File) FileAdapter.this.selectedFiles.get(0);
            int oldPos = FileAdapter.this.files.indexOf(oldFile);
            FileAdapter.this.selectedFiles.clear();
            if (oldPos != -1) {
              FileAdapter.this.notifyItemChanged(oldPos);
            }
          }
          FileAdapter.this.selectedFiles.add(file);
        }
        if (FileAdapter.this.selectedFiles.isEmpty()) {
          FileAdapter.this.isSelectionModeActive = false;
        } else if (!FileAdapter.this.isSelectionModeActive
            && FileAdapter.this.options.isMultipleSelection()) {
          FileAdapter.this.isSelectionModeActive = true;
        }
        this.itemView.performHapticFeedback(0);
        FileAdapter.this.notifyItemChanged(position);
        if (FileAdapter.this.listener != null) {
          FileAdapter.this.listener.onSelectionChanged(FileAdapter.this.selectedFiles.size());
        }
      }
    }
  }

  public void cancelPreviousIconLoads(ImageView iconView) {
    if (iconView == null) {
      return;
    }
    FilePreviewManager.getInstance().cancelPreview(iconView);
    iconView.setTag(null);
  }

  public String getRelativePath(File file) {
    if (this.currentRoot == null || file == null) {
      return "";
    }
    String rootPath = this.currentRoot.getAbsolutePath();
    String filePath = file.getParent();
    if (filePath == null) {
      return "";
    }
    if (filePath.equals(rootPath)) {
      return this.context.getString(R.string.in_current_folder);
    }
    if (filePath.startsWith(rootPath)) {
      String relative = filePath.substring(rootPath.length());
      if (relative.startsWith(File.separator)) {
        return relative.substring(1);
      }
      return relative;
    }
    return filePath;
  }

  public String getSize(File file) {
    long size = file.length();
    String[] units = {"B", "KiB", "MiB", "GiB", "TiB"};
    int unit = 0;
    double sizeD = size;
    while (sizeD > 1024.0d && unit < units.length - 1) {
      sizeD /= 1024.0d;
      unit++;
    }
    return String.format(Locale.getDefault(), "%.2f %s", Double.valueOf(sizeD), units[unit]);
  }

  public String getFolderInfo(File folder) {
    File[] files = folder.listFiles();
    int count = files == null ? 0 : files.length;
    return this.context.getResources().getQuantityString(R.plurals.folder_item_count, count, count);
  }
}

package com.expressive.filepicker.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Environment;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.expressive.filepicker.R;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BreadcrumbAdapter
    extends RecyclerView.Adapter<BreadcrumbAdapter.BreadcrumbViewHolder> {
  private final int colorOnSurface;
  private final int colorOnSurfaceVariant;
  private final int colorPrimary;
  private final Context context;
  private File homeDirectory;
  private String homeDirectoryPath;
  private final OnBreadcrumbClickListener listener;
  private List<File> pathNodes;

  public interface OnBreadcrumbClickListener {
    void onBreadcrumbClick(File file);
  }

  public BreadcrumbAdapter(Context context, OnBreadcrumbClickListener listener) {
    this(context, listener, null);
  }

  public BreadcrumbAdapter(
      Context context, OnBreadcrumbClickListener listener, File homeDirectory) {
    this.pathNodes = new ArrayList();
    if (context == null) {
      throw new IllegalArgumentException("Context cannot be null");
    }
    this.context = context;
    this.listener = listener;
    this.homeDirectory = homeDirectory;
    this.homeDirectoryPath = homeDirectory != null ? homeDirectory.getAbsolutePath() : null;
    this.colorPrimary =
        resolveColorAttr(
            context,
            R.attr.filePickerPrimaryColor,
            resolveColorAttr(
                context, androidx.appcompat.R.attr.colorPrimary, Color.parseColor("#6750A4")));
    this.colorOnSurface =
        resolveColorAttr(
            context,
            R.attr.filePickerOnSurfaceColor,
            resolveColorAttr(
                context,
                com.google.android.material.R.attr.colorOnSurface,
                ViewCompat.MEASURED_STATE_MASK));
    this.colorOnSurfaceVariant =
        resolveColorAttr(
            context,
            R.attr.filePickerOnSurfaceVariantColor,
            resolveColorAttr(
                context, com.google.android.material.R.attr.colorOnSurfaceVariant, -7829368));
  }

  public void setPath(File currentFile) {
    if (currentFile == null) {
      return;
    }
    this.pathNodes.clear();
    File temp = currentFile;
    int maxDepth = 50;
    File externalStorageRoot = Environment.getExternalStorageDirectory();
    String rootPath = externalStorageRoot != null ? externalStorageRoot.getAbsolutePath() : null;
    while (temp != null && maxDepth > 0) {
      this.pathNodes.add(temp);
      maxDepth--;
      if ((this.homeDirectoryPath != null && temp.getAbsolutePath().equals(this.homeDirectoryPath))
          || (rootPath != null && temp.getAbsolutePath().equals(rootPath))) {
        break;
      }
      temp = temp.getParentFile();
    }
    Collections.reverse(this.pathNodes);
    notifyDataSetChanged();
  }

  @Override
  public BreadcrumbViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext()).inflate(R.layout.item_breadcrumb, parent, false);
    return new BreadcrumbViewHolder(view);
  }

  @Override
  public void onBindViewHolder(BreadcrumbViewHolder holder, int position) {
    File file = this.pathNodes.get(position);
    boolean isLast = position == this.pathNodes.size() - 1;
    holder.bind(file, isLast);
  }

  @Override
  public int getItemCount() {
    return this.pathNodes.size();
  }

  class BreadcrumbViewHolder extends RecyclerView.ViewHolder {
    ImageView arrow;
    TextView name;

    BreadcrumbViewHolder(View itemView) {
      super(itemView);
      this.name = (TextView) itemView.findViewById(R.id.name);
      this.arrow = (ImageView) itemView.findViewById(R.id.arrow);
    }

    void bind(final File file, boolean isLast) {
      String text = file.getName();
      if (text.isEmpty() && file.getAbsolutePath().equals("/")) {
        text = BreadcrumbAdapter.this.context.getString(R.string.root);
      }
      File externalStorageDir = Environment.getExternalStorageDirectory();
      if (externalStorageDir != null
          && file.getAbsolutePath().equals(externalStorageDir.getAbsolutePath())) {
        text = BreadcrumbAdapter.this.context.getString(R.string.internal_storage);
      }
      this.name.setText(text.isEmpty() ? file.getAbsolutePath() : text);
      this.arrow.setVisibility(isLast ? 8 : 0);
      if (isLast) {
        this.name.setAlpha(1.0f);
        this.name.setTextSize(15.0f);
        this.name.setTypeface(Typeface.create(this.name.getTypeface(), Typeface.BOLD));
        this.name.setTextColor(BreadcrumbAdapter.this.colorOnSurface);
      } else {
        this.name.setAlpha(0.8f);
        this.name.setTextSize(14.0f);
        this.name.setTypeface(Typeface.create(this.name.getTypeface(), Typeface.NORMAL));
        this.name.setTextColor(BreadcrumbAdapter.this.colorOnSurfaceVariant);
      }
      String contentDescription =
          isLast
              ? BreadcrumbAdapter.this.context.getString(
                  R.string.content_description_current_folder, text)
              : BreadcrumbAdapter.this.context.getString(
                  R.string.content_description_navigate_to, text);
      this.name.setContentDescription(contentDescription);
      this.name.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
              notifyBreadcrumbClick(file, view);
            }
          });
      this.itemView.setOnClickListener(null);
    }

    void notifyBreadcrumbClick(File file, View v) {
      if (BreadcrumbAdapter.this.listener != null) {
        BreadcrumbAdapter.this.listener.onBreadcrumbClick(file);
      }
    }
  }

  private int resolveColorAttr(Context context, int attr, int defaultColor) {
    TypedValue typedValue = new TypedValue();
    if (context.getTheme().resolveAttribute(attr, typedValue, true)) {
      return typedValue.data;
    }
    return defaultColor;
  }
}

package com.expressive.filepicker.managers;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.media.ThumbnailUtils;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;
import androidx.recyclerview.widget.ItemTouchHelper;
import com.expressive.filepicker.utils.FileTypeUtils;
import java.io.File;
import java.lang.ref.WeakReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FilePreviewManager {
  private static volatile FilePreviewManager instance;
  private final ExecutorService executorService;
  private final LruCache<String, Drawable> iconCache;
  private final LruCache<String, Bitmap> memoryCache;

  private FilePreviewManager() {
    int maxMemory = (int) (Runtime.getRuntime().maxMemory() / 1024);
    int cacheSize = Math.min(maxMemory / 8, 4096);
    this.memoryCache =
        new LruCache<String, Bitmap>(cacheSize) {
          @Override
          public int sizeOf(String key, Bitmap bitmap) {
            return bitmap.getAllocationByteCount() / 1024;
          }
        };
    int iconCacheSize = Math.min(maxMemory / 12, 2048);
    this.iconCache =
        new LruCache<String, Drawable>(iconCacheSize) {
          @Override
          protected int sizeOf(String key, Drawable value) {
            if (value instanceof BitmapDrawable) {
              Bitmap bitmap = ((BitmapDrawable) value).getBitmap();
              return bitmap.getAllocationByteCount() / 1024;
            }
            return 32;
          }
        };
    this.executorService =
        Executors.newFixedThreadPool(Math.min(4, Runtime.getRuntime().availableProcessors()));
  }

  public static FilePreviewManager getInstance() {
    if (instance == null) {
      synchronized (FilePreviewManager.class) {
        if (instance == null) {
          instance = new FilePreviewManager();
        }
      }
    }
    return instance;
  }

  public void addIconToCache(String key, Drawable drawable) {
    if (key != null && drawable != null) {
      this.iconCache.put(key, drawable);
    }
  }

  public Drawable getIconFromCache(String key) {
    if (key != null) {
      return this.iconCache.get(key);
    }
    return null;
  }

  public void loadPreview(File file, ImageView imageView, Context context) {
    if (!FileTypeUtils.isPreviewable(file)) {
      return;
    }
    String key = file.getAbsolutePath() + ":" + file.lastModified();
    Bitmap bitmap = getBitmapFromMemCache(key);
    if (bitmap != null) {
      imageView.setImageBitmap(bitmap);
      return;
    }
    imageView.setImageResource(FileTypeUtils.getFileTypeIcon(file));
    PreviewTask task = new PreviewTask(file, imageView);
    imageView.setTag(task);
    this.executorService.execute(task);
  }

  public void cancelPreview(ImageView imageView) {
    PreviewTask task = getPreviewTask(imageView);
    if (task != null) {
      task.cancel();
    }
  }

  private PreviewTask getPreviewTask(ImageView imageView) {
    if (imageView != null) {
      Object tag = imageView.getTag();
      if (tag instanceof PreviewTask) {
        return (PreviewTask) tag;
      }
      return null;
    }
    return null;
  }

  public void addBitmapToMemoryCache(String key, Bitmap bitmap) {
    if (getBitmapFromMemCache(key) == null && bitmap != null) {
      this.memoryCache.put(key, bitmap);
    }
  }

  private Bitmap getBitmapFromMemCache(String key) {
    return this.memoryCache.get(key);
  }

  public void clearCache() {
    this.memoryCache.evictAll();
  }

  public void clearCacheForFile(File file) {
    this.memoryCache.remove(file.getAbsolutePath());
  }

  public void clearStaleCache(long maxAgeMillis) {
    this.memoryCache.evictAll();
  }

  public boolean isCacheValid(File file) {
    String key = file.getAbsolutePath() + ":" + file.lastModified();
    Bitmap cachedBitmap = this.memoryCache.get(key);
    return cachedBitmap != null && file.exists();
  }

  static class PreviewTask implements Runnable {
    private volatile boolean cancelled = false;
    private final File file;
    private final String fileKey;
    private final WeakReference<ImageView> imageViewReference;

    PreviewTask(File file, ImageView imageView) {
      this.file = file;
      this.imageViewReference = new WeakReference<>(imageView);
      this.fileKey = file.getAbsolutePath() + ":" + file.lastModified();
    }

    public void cancel() {
      this.cancelled = true;
    }

    @Override
    public void run() {
      if (this.cancelled || this.file == null || !this.file.exists()) {
        return;
      }
      FileTypeUtils.FileType type = FileTypeUtils.getFileType(this.file);
      Bitmap bitmap = null;
      if (type == FileTypeUtils.FileType.IMAGE) {
        bitmap = loadImagePreview(this.file);
      }
      if (!this.cancelled && bitmap != null) {
        final Bitmap finalBitmap = bitmap;
        new Handler(Looper.getMainLooper())
            .post(
                new Runnable() {
                  @Override
                  public final void run() {
                    applyPreviewToImageView(finalBitmap);
                  }
                });
      }
    }

    void applyPreviewToImageView(Bitmap finalBitmap) {
      ImageView imageView = this.imageViewReference.get();
      if (imageView != null) {
        PreviewTask task = getPreviewTask(imageView);
        if (this == task) {
          imageView.setImageBitmap(finalBitmap);
          FilePreviewManager.getInstance().addBitmapToMemoryCache(this.fileKey, finalBitmap);
        }
        if (this == task) {
          imageView.setTag(null);
        }
      }
    }

    private PreviewTask getPreviewTask(ImageView imageView) {
      if (imageView != null) {
        Object tag = imageView.getTag();
        if (tag instanceof PreviewTask) {
          return (PreviewTask) tag;
        }
        return null;
      }
      return null;
    }

    private Bitmap applyExifRotation(File file, Bitmap bitmap) {
      try {
        android.media.ExifInterface exif = new android.media.ExifInterface(file.getAbsolutePath());
        int orientation =
            exif.getAttributeInt(
                android.media.ExifInterface.TAG_ORIENTATION,
                android.media.ExifInterface.ORIENTATION_NORMAL);
        android.graphics.Matrix matrix = new android.graphics.Matrix();
        switch (orientation) {
          case android.media.ExifInterface.ORIENTATION_ROTATE_90:
            matrix.postRotate(90);
            break;
          case android.media.ExifInterface.ORIENTATION_ROTATE_180:
            matrix.postRotate(180);
            break;
          case android.media.ExifInterface.ORIENTATION_ROTATE_270:
            matrix.postRotate(270);
            break;
          default:
            return bitmap;
        }
        Bitmap rotated =
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        bitmap.recycle();
        return rotated;
      } catch (Exception e) {
        return bitmap;
      }
    }

    private Bitmap loadImagePreview(File file) {
      try {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        if (options.outWidth > 0 && options.outHeight > 0) {
          options.inJustDecodeBounds = false;
          options.inSampleSize =
              calculateInSampleSize(
                  options,
                  ItemTouchHelper.Callback.DEFAULT_DRAG_ANIMATION_DURATION,
                  ItemTouchHelper.Callback.DEFAULT_DRAG_ANIMATION_DURATION);
          options.inPreferredConfig = Bitmap.Config.ARGB_8888;
          Bitmap bitmap = null;
          try {
            bitmap = BitmapFactory.decodeFile(file.getAbsolutePath(), options);
          } catch (OutOfMemoryError e) {
            options.inSampleSize *= 2;
            try {
              bitmap = BitmapFactory.decodeFile(file.getAbsolutePath(), options);
            } catch (OutOfMemoryError e2) {
            }
          }
          if (bitmap != null) {
            bitmap = applyExifRotation(file, bitmap);
            return ThumbnailUtils.extractThumbnail(
                bitmap,
                ItemTouchHelper.Callback.DEFAULT_DRAG_ANIMATION_DURATION,
                ItemTouchHelper.Callback.DEFAULT_DRAG_ANIMATION_DURATION,
                2);
          }
          return null;
        }
        return null;
      } catch (Exception e3) {
      }
      return null;
    }

    private int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
      int height = options.outHeight;
      int width = options.outWidth;
      int inSampleSize = 1;
      if (height > reqHeight || width > reqWidth) {
        int halfHeight = height / 2;
        int halfWidth = width / 2;
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
          inSampleSize *= 2;
        }
      }
      return inSampleSize;
    }
  }
}

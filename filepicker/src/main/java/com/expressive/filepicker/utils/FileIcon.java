package com.expressive.filepicker.utils;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import com.expressive.filepicker.managers.FilePreviewManager;
import java.io.File;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class FileIcon {
  private static final ExecutorService executor = Executors.newFixedThreadPool(4);
  private static final Handler mainHandler = new Handler(Looper.getMainLooper());

  public static boolean canLoadCustomIcon(File file) {
    if (file == null || file.isDirectory()) {
      return false;
    }
    String name = file.getName().toLowerCase();
    return name.endsWith(".apk") || name.endsWith(".swb");
  }

  public static void loadIconForFile(Context context, final ImageView icon, final File file) {
    if (context == null || icon == null) {
      return;
    }
    if (file != null && canLoadCustomIcon(file)) {
      final String fileKey = file.getAbsolutePath();
      final String requestKey = "FileIcon:" + fileKey;
      Drawable cached = FilePreviewManager.getInstance().getIconFromCache(fileKey);
      if (cached != null) {
        icon.setImageDrawable(cached);
        icon.clearColorFilter();
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setTag(requestKey);
        return;
      }
      icon.setTag(requestKey);
      final Context appContext = context.getApplicationContext();
      executor.execute(
          new Runnable() {
            @Override
            public final void run() {
              FileIcon.applyLoadedIcon(appContext, file, fileKey, icon, requestKey);
            }
          });
    }
  }

  static void applyLoadedIcon(
      Context appContext,
      File file,
      String fileKey,
      final ImageView icon,
      final String requestKey) {
    try {
      final Drawable result = loadIconInBackground(appContext, file);
      if (result != null) {
        FilePreviewManager.getInstance().addIconToCache(fileKey, result);
      }
      mainHandler.post(
          new Runnable() {
            @Override
            public final void run() {
              FileIcon.applyIconIfTagMatches(icon, requestKey, result);
            }
          });
    } catch (Exception e) {
    }
  }

  static void applyIconIfTagMatches(ImageView icon, String requestKey, Drawable result) {
    if (icon == null) {
      return;
    }
    Object tag = icon.getTag();
    String currentTag = tag != null ? tag.toString() : "";
    if (requestKey.equals(currentTag) && result != null) {
      icon.setImageDrawable(result);
      icon.clearColorFilter();
      icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
    }
  }

  private static Drawable loadIconInBackground(Context context, File file) {
    try {
      String filePath = file.getAbsolutePath();
      String fileName = file.getName().toLowerCase();
      if (fileName.endsWith(".apk")) {
        return loadApkIcon(context, filePath);
      }
      if (fileName.endsWith(".swb")) {
        return loadSwbIcon(context, filePath);
      }
      if (!fileName.endsWith(".zip") && !fileName.endsWith(".swb")) {
        return null;
      }
      return loadZipIcon(context, filePath, fileName);
    } catch (Exception e) {
      return null;
    }
  }

  private static Drawable loadApkIcon(Context context, String apkPath) {
    try {
      PackageManager pm = context.getPackageManager();
      PackageInfo packageInfo = pm.getPackageArchiveInfo(apkPath, 0);
      if (packageInfo != null) {
        packageInfo.applicationInfo.sourceDir = apkPath;
        packageInfo.applicationInfo.publicSourceDir = apkPath;
        return packageInfo.applicationInfo.loadIcon(pm);
      }
      return null;
    } catch (Exception e) {
      return null;
    }
  }

  private static Drawable loadSwbIcon(Context context, String swbPath) {
    return loadZipIcon(context, swbPath, "icon.png");
  }

  private static Drawable loadZipIcon(Context context, String zipPath, String targetEntry) {
    ZipEntry iconEntry;
    try {
      try {
        ZipFile zipFile = new ZipFile(zipPath);
        ZipEntry iconEntry2 = null;
        try {
          String lowerPath = zipPath.toLowerCase();
          int i = 0;
          if (lowerPath.endsWith(".swb")) {
            String[] possiblePaths = {
              "resources/icons/icon.png",
              "resources/icon.png",
              "res/icons/icon.png",
              "res/icon.png",
              "assets/icons/icon.png",
              "assets/icon.png",
              "icon.png",
              "icons/icon.png",
              "app_icon.png",
              "app.png"
            };
            int length = possiblePaths.length;
            while (i < length) {
              String path = possiblePaths[i];
              iconEntry2 = zipFile.getEntry(path);
              if (iconEntry2 != null) {
                break;
              }
              i++;
            }
            if (iconEntry2 == null && targetEntry != null) {
              iconEntry2 = zipFile.getEntry(targetEntry);
            }
            iconEntry = iconEntry2;
          } else {
            String[] iconNames = {
              "icon.png", "app_icon.png", "icon.jpg", "icon.jpeg", "icon.webp", "icon.bmp"
            };
            if (targetEntry != null && !targetEntry.equals(zipPath.toLowerCase())) {
              iconEntry2 = zipFile.getEntry(targetEntry);
            }
            if (iconEntry2 != null) {
              iconEntry = iconEntry2;
            } else {
              int length2 = iconNames.length;
              while (true) {
                if (i >= length2) {
                  iconEntry = iconEntry2;
                  break;
                }
                String iconName = iconNames[i];
                ZipEntry iconEntry3 = zipFile.getEntry(iconName);
                if (iconEntry3 == null) {
                  iconEntry3 = zipFile.getEntry("icons/" + iconName);
                }
                if (iconEntry3 == null) {
                  iconEntry3 = zipFile.getEntry("resources/" + iconName);
                }
                if (iconEntry3 == null) {
                  iconEntry3 = zipFile.getEntry("assets/" + iconName);
                }
                if (iconEntry3 != null) {
                  iconEntry2 = iconEntry3;
                } else {
                  iconEntry2 = zipFile.getEntry("res/" + iconName);
                }
                if (iconEntry2 == null) {
                  i++;
                } else {
                  iconEntry = iconEntry2;
                  break;
                }
              }
            }
          }
          if (iconEntry != null && !iconEntry.isDirectory()) {
            InputStream is = zipFile.getInputStream(iconEntry);
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(is, null, bounds);
            is.close();
            if (bounds.outWidth > 4096 || bounds.outHeight > 4096) {
              zipFile.close();
              return null;
            }
            int sampleSize = 1;
            int maxDisplayed = 512;
            while (bounds.outWidth / sampleSize > maxDisplayed
                && bounds.outHeight / sampleSize > maxDisplayed) {
              sampleSize *= 2;
            }
            BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
            decodeOptions.inSampleSize = sampleSize;
            is = zipFile.getInputStream(iconEntry);
            try {
              Bitmap bitmap = BitmapFactory.decodeStream(is, null, decodeOptions);
              if (bitmap != null) {
                return new BitmapDrawable(context.getResources(), bitmap);
              }
              return null;
            } finally {
              is.close();
              zipFile.close();
            }
          }
          zipFile.close();
          return null;
        } catch (Throwable th4) {
          zipFile.close();
          throw th4;
        }
      } catch (Exception e) {
        return null;
      }
    } catch (Exception e2) {
      return null;
    }
  }
}

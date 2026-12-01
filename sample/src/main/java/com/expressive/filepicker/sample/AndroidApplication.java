package com.expressive.filepicker.sample;

import android.app.Application;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Process;
import android.provider.MediaStore;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

public class AndroidApplication extends Application {
  private static Context mApplicationContext;

  public static Context getContext() {
    return mApplicationContext;
  }

  @Override
  public void onCreate() {
    super.onCreate();
    mApplicationContext = getApplicationContext();
    Thread.setDefaultUncaughtExceptionHandler(
        new Thread.UncaughtExceptionHandler() {
          @Override
          public void uncaughtException(Thread thread, Throwable throwable) {
            String stackTrace = Log.getStackTraceString(throwable);
            try {
              byte[] data = stackTrace.getBytes("UTF-8");
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, "FilePicker_crash.txt");
                values.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri =
                    getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                  OutputStream out = getContentResolver().openOutputStream(uri);
                  if (out != null) {
                    out.write(data);
                    out.close();
                  }
                }
              } else {
                File dir =
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (dir != null) {
                  FileOutputStream out =
                      new FileOutputStream(new File(dir, "FilePicker_crash.txt"), false);
                  out.write(data);
                  out.close();
                }
              }
            } catch (Throwable ignored) {
            }
            Intent intent =
                new Intent(AndroidApplication.mApplicationContext, (Class<?>) DebugActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            intent.putExtra("error", stackTrace);
            AndroidApplication.this.startActivity(intent);
            Logger.broadcastLog(stackTrace);
            Process.killProcess(Process.myPid());
            System.exit(1);
          }
        });
  }
}

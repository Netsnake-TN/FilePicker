package com.expressive.filepicker.managers;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import com.expressive.filepicker.R;
import com.google.android.material.snackbar.Snackbar;

public class PermissionManager {
  private static final int PERMISSION_REQUEST_CODE = 1001;
  private Activity activity;
  private PermissionCallback callback;
  private final Context context;
  private Fragment fragment;

  public interface PermissionCallback {
    void onPermissionDenied();

    void onPermissionGranted();
  }

  public PermissionManager(Context context, Activity activity) {
    this.context = context;
    this.activity = activity;
  }

  public PermissionManager(Fragment fragment) {
    this.context = fragment.requireContext();
    this.fragment = fragment;
    this.activity = fragment.getActivity();
  }

  public void setPermissionCallback(PermissionCallback callback) {
    this.callback = callback;
  }

  public boolean hasStoragePermission() {
    if (Build.VERSION.SDK_INT >= 30) {
      return Environment.isExternalStorageManager();
    }
    return ActivityCompat.checkSelfPermission(
            this.context, "android.permission.READ_EXTERNAL_STORAGE")
        == 0;
  }

  public void requestStoragePermission() {
    if (hasStoragePermission()) {
      if (this.callback != null) {
        this.callback.onPermissionGranted();
      }
    } else if (Build.VERSION.SDK_INT >= 30) {
      requestManageAllFilesPermission();
    } else {
      requestLegacyStoragePermission();
    }
  }

  private void requestManageAllFilesPermission() {
    try {
      Intent intent = new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION");
      intent.setData(Uri.parse("package:" + this.context.getPackageName()));
      if (this.fragment != null) {
        this.fragment.startActivity(intent);
      } else {
        this.activity.startActivity(intent);
      }
    } catch (Exception e) {
      Intent intent2 = new Intent("android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION");
      if (this.fragment != null) {
        this.fragment.startActivity(intent2);
      } else {
        this.activity.startActivity(intent2);
      }
    }
  }

  private void requestLegacyStoragePermission() {
    if (this.fragment != null) {
      this.fragment.requestPermissions(
          new String[] {"android.permission.READ_EXTERNAL_STORAGE"}, 1001);
    } else {
      ActivityCompat.requestPermissions(
          this.activity, new String[] {"android.permission.READ_EXTERNAL_STORAGE"}, 1001);
    }
  }

  public void onRequestPermissionsResult(
      int requestCode, String[] permissions, int[] grantResults) {
    if (requestCode == 1001) {
      if (grantResults.length > 0 && grantResults[0] == 0) {
        if (this.callback != null) {
          this.callback.onPermissionGranted();
        }
      } else if (this.callback != null) {
        this.callback.onPermissionDenied();
      }
    }
  }

  public void showPermissionDeniedMessage(View rootView) {
    if (rootView == null) {
      return;
    }
    Snackbar.make(rootView, this.context.getString(R.string.permission_denied_message), 0)
        .setAction(
            this.context.getString(R.string.open_settings),
            new View.OnClickListener() {
              @Override
              public final void onClick(View view) {
                openAppSettings(view);
              }
            })
        .show();
  }

  void openAppSettings(View v) {
    try {
      Intent intent = new Intent("android.settings.APPLICATION_DETAILS_SETTINGS");
      intent.setData(Uri.parse("package:" + this.context.getPackageName()));
      this.activity.startActivity(intent);
    } catch (Exception e) {
      Toast.makeText(this.context, R.string.cannot_open_settings, Toast.LENGTH_SHORT).show();
    }
  }

  public void showPermissionRationale() {
    AlertDialog.Builder builder = new AlertDialog.Builder(this.context);
    builder.setTitle(R.string.permission_needed);
    builder.setMessage(R.string.storage_permission_rationale);
    builder.setPositiveButton(
        R.string.grant_permission,
        new DialogInterface.OnClickListener() {
          @Override
          public final void onClick(DialogInterface dialogInterface, int which) {
            handleRequestStoragePermission(dialogInterface, which);
          }
        });
    builder.setNegativeButton(
        R.string.cancel,
        new DialogInterface.OnClickListener() {
          @Override
          public final void onClick(DialogInterface dialogInterface, int which) {
            denyPermissionAndDismiss(dialogInterface, which);
          }
        });
    builder.show();
  }

  void handleRequestStoragePermission(DialogInterface dialog, int which) {
    requestStoragePermission();
  }

  void denyPermissionAndDismiss(DialogInterface dialog, int which) {
    dialog.dismiss();
    if (this.callback != null) {
      this.callback.onPermissionDenied();
    }
  }

  public void cleanup() {
    this.callback = null;
    this.activity = null;
    this.fragment = null;
  }
}

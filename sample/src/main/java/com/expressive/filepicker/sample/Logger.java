package com.expressive.filepicker.sample;

import android.content.Context;
import android.content.Intent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class Logger {
  private static volatile boolean isRunning = false;
  private static Thread loggerThread;

  public static synchronized void startLogging() {
    if (isRunning) {
      broadcastLog("Logger already running");
      return;
    }
    isRunning = true;
    loggerThread =
        new Thread(
            new Runnable() {
              @Override
              public void run() {
                String logLine;
                try {
                  try {
                    Runtime.getRuntime().exec("logcat -c");
                    Process process = Runtime.getRuntime().exec("logcat");
                    BufferedReader bufferedReader =
                        new BufferedReader(new InputStreamReader(process.getInputStream()));
                    while (Logger.isRunning && (logLine = bufferedReader.readLine()) != null) {
                      try {
                        Logger.broadcastLog(logLine);
                      } catch (Throwable th) {
                        try {
                          bufferedReader.close();
                        } catch (Throwable th2) {
                          th.addSuppressed(th2);
                        }
                        throw th;
                      }
                    }
                    bufferedReader.close();
                  } catch (IOException e) {
                    Logger.broadcastLog("Logger error: " + e.getMessage());
                  }
                  boolean unused = Logger.isRunning = false;
                  Logger.broadcastLog("Logger stopped.");
                } catch (Throwable th3) {
                  boolean unused2 = Logger.isRunning = false;
                  Logger.broadcastLog("Logger stopped.");
                  throw th3;
                }
              }
            },
            "LoggerThread");
    loggerThread.start();
  }

  public static synchronized void stopLogging() {
    isRunning = false;
    if (loggerThread != null) {
      loggerThread.interrupt();
      loggerThread = null;
    }
  }

  public static void broadcastLog(String log) {
    Context context = AndroidApplication.getContext();
    if (context == null) {
      return;
    }
    Intent intent = new Intent();
    intent.setAction("ACTION_NEW_DEBUG_LOG");
    intent.putExtra("log", log);
    intent.putExtra("packageName", context.getPackageName());
    context.sendBroadcast(intent);
  }
}

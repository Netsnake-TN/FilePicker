package com.expressive.filepicker.sample;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.internal.view.SupportMenu;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.appbar.AppBarLayout;
import java.util.HashMap;
import java.util.Map;

public class DebugActivity extends AppCompatActivity {
  private static final Map<String, String> exceptionMap =
      new HashMap<String, String>() {
        {
          put("StringIndexOutOfBoundsException", "Invalid string operation\n");
          put("IndexOutOfBoundsException", "Invalid list operation\n");
          put("ArithmeticException", "Invalid arithmetical operation\n");
          put("NumberFormatException", "Invalid toNumber block operation\n");
          put("ActivityNotFoundException", "Invalid intent operation\n");
        }
      };

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_debug);
    WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
    Toolbar toolbar = (Toolbar) findViewById(R.id.toolbar);
    setSupportActionBar(toolbar);
    toolbar.setNavigationOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleFinish(view);
          }
        });
    View rootView = findViewById(R.id.rootView);
    final AppBarLayout appBarLayout = (AppBarLayout) findViewById(R.id.app_bar_layout);
    ViewCompat.setOnApplyWindowInsetsListener(
        rootView,
        new OnApplyWindowInsetsListener() {
          @Override
          public final WindowInsetsCompat onApplyWindowInsets(
              View view, WindowInsetsCompat windowInsetsCompat) {
            return DebugActivity.handleGetInsets(appBarLayout, view, windowInsetsCompat);
          }
        });
    SpannableStringBuilder formattedMessage = new SpannableStringBuilder();
    Intent intent = getIntent();
    String errorMessage = "";
    if (intent != null && intent.hasExtra("error")) {
      errorMessage = intent.getStringExtra("error");
    }
    if (errorMessage != null && !errorMessage.isEmpty()) {
      String[] split = errorMessage.split("\n");
      String firstLine = split[0];
      String messagePrefix = "";
      for (Map.Entry<String, String> entry : exceptionMap.entrySet()) {
        if (firstLine.contains(entry.getKey())) {
          String messagePrefix2 = entry.getValue();
          messagePrefix = messagePrefix2;
          break;
        }
      }
      if (!messagePrefix.isEmpty()) {
        int start = formattedMessage.length();
        formattedMessage.append((CharSequence) messagePrefix);
        formattedMessage.setSpan(
            new ForegroundColorSpan(SupportMenu.CATEGORY_MASK),
            start,
            formattedMessage.length(),
            33);
        formattedMessage.setSpan(new StyleSpan(1), start, formattedMessage.length(), 33);
      }
      int startFirstLine = formattedMessage.length();
      formattedMessage.append((CharSequence) firstLine);
      formattedMessage.setSpan(new StyleSpan(1), startFirstLine, formattedMessage.length(), 33);
      formattedMessage.append("\n\n");
      for (int i = 1; i < split.length; i++) {
        formattedMessage.append((CharSequence) split[i]);
        formattedMessage.append("\n");
      }
    } else {
      formattedMessage.append(
          "No error message available.\nThis activity is shown when the app crashes.");
    }
    TextView errorView = (TextView) findViewById(R.id.errorView);
    errorView.setText(formattedMessage);
  }

  void handleFinish(View v) {
    finish();
  }

  static WindowInsetsCompat handleGetInsets(
      AppBarLayout appBarLayout, View v, WindowInsetsCompat insets) {
    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
    appBarLayout.setPadding(0, systemBars.top, 0, 0);
    v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
    return insets;
  }
}

package com.expressive.filepicker.sample;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class ResultActivity extends AppCompatActivity {
  private TextView resultTextView;
  private Toolbar toolbar;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_result);
    WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
    this.toolbar = (Toolbar) findViewById(R.id.toolbar);
    this.resultTextView = (TextView) findViewById(R.id.resultTextView);
    View rootView = findViewById(R.id.rootView);
    final View appBarLayout = findViewById(R.id.app_bar_layout);
    ViewCompat.setOnApplyWindowInsetsListener(
        rootView,
        new OnApplyWindowInsetsListener() {
          @Override
          public final WindowInsetsCompat onApplyWindowInsets(
              View view, WindowInsetsCompat windowInsetsCompat) {
            return ResultActivity.handleGetInsets(appBarLayout, view, windowInsetsCompat);
          }
        });
    this.toolbar.setNavigationOnClickListener(
        new View.OnClickListener() {
          @Override
          public final void onClick(View view) {
            handleOnBackPressed(view);
          }
        });
    String result = getIntent().getStringExtra("result");
    if (result != null) {
      this.resultTextView.setText(result);
    } else {
      this.resultTextView.setText(getString(R.string.no_selection_yet));
    }
  }

  static WindowInsetsCompat handleGetInsets(View appBarLayout, View v, WindowInsetsCompat insets) {
    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
    if (appBarLayout != null) {
      appBarLayout.setPadding(0, systemBars.top, 0, 0);
    }
    v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
    return insets;
  }

  void handleOnBackPressed(View v) {
    onBackPressed();
  }
}

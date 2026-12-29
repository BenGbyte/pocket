package de.geld.app;

import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
  @Override
  public void onCreate(Bundle savedInstanceState) {
    registerPlugin(AppLockPlugin.class);
    registerPlugin(LiveUpdatePlugin.class);
    registerPlugin(WidgetDataPlugin.class);
    registerPlugin(AppIconPlugin.class);
    registerPlugin(BackupPlugin.class);
    super.onCreate(savedInstanceState);
    if (Build.VERSION.SDK_INT >= 28) {
      getWindow().getAttributes().layoutInDisplayCutoutMode =
          WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
    }
    hideBars();
    // Tastatur: im Vollbild verkleinert Android die Seite nicht immer - die Hoehe geht deshalb an die Webseite (window.__kb)
    try {
      androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(getWindow().getDecorView(), (v, in) -> {
        int kb = in.isVisible(WindowInsetsCompat.Type.ime()) ? in.getInsets(WindowInsetsCompat.Type.ime()).bottom : 0;
        if (kb != lastKb) {
          lastKb = kb;
          final int dp = Math.round(kb / getResources().getDisplayMetrics().density);
          try {
            getBridge().getWebView().post(() -> getBridge().getWebView().evaluateJavascript("window.__kb&&window.__kb(" + dp + ")", null));
          } catch (Exception ignored) {}
        }
        return androidx.core.view.ViewCompat.onApplyWindowInsets(v, in);
      });
    } catch (Throwable ignored) {}
  }

  private int lastKb = 0;

  @Override
  public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    if (hasFocus) hideBars();
  }

  private void hideBars() {
    WindowInsetsControllerCompat c =
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
    c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    c.hide(WindowInsetsCompat.Type.systemBars());
  }
}

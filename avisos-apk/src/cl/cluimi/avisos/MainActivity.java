package cl.cluimi.avisos;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
  WebView wv;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    wv = new WebView(this);
    setContentView(wv);
    WebSettings s = wv.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setAllowFileAccess(true);
    wv.addJavascriptInterface(new Bridge(this), "Android");
    wv.setWebViewClient(new WebViewClient());
    wv.loadUrl("file:///android_asset/index.html");
    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
  }

  @Override protected void onResume() {
    super.onResume();
    wv.evaluateJavascript("window.__resume&&window.__resume()", null);
  }

  @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
    wv.evaluateJavascript("window.__resume&&window.__resume()", null);
  }

  @Override public void onBackPressed() {
    wv.evaluateJavascript("(window.__back&&window.__back())?'1':'0'", v -> { if (!"\"1\"".equals(v)) finish(); });
  }
}

package lk.polodesk.app;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.webkit.*;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.OutputStream;

public class MainActivity extends Activity {
    // Your hosted index.html address
    static final String APP_URL = "https://polodesk.vercel.app";
    private WebView web;
    private ValueCallback<Uri[]> fileCallback;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        FrameLayout root = new FrameLayout(this);
        root.addView(web);
        final View splash = makeSplash();
        root.addView(splash);
        setContentView(root);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView v, String url) {
                splash.postDelayed(() -> splash.setVisibility(View.GONE), 1500);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (Uri.parse(APP_URL).getHost().equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest r) {
                if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                    r.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                else r.deny();
            }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                startActivityForResult(i, 1);
                return true;
            }
        });
        String[] perms = Build.VERSION.SDK_INT >= 33
                ? new String[]{Manifest.permission.CAMERA, Manifest.permission.POST_NOTIFICATIONS}
                : new String[]{Manifest.permission.CAMERA};
        requestPermissions(perms, 2);
        Reminder.schedule(this);
        web.loadUrl(APP_URL);
    }

    // Loading screen: logo in the middle, developer name at the bottom
    private View makeSplash() {
        float d = getResources().getDisplayMetrics().density;
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(0xFF0F3D2E);
        f.setClickable(true);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        f.addView(logo, new FrameLayout.LayoutParams((int) (160 * d), (int) (160 * d), Gravity.CENTER));
        TextView by = new TextView(this);
        by.setText("Developed by Janindu Sithum");
        by.setTextColor(0xFFF2C14E);
        by.setTextSize(15);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        p.bottomMargin = (int) (40 * d);
        f.addView(by, p);
        return f;
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            fileCallback = null;
        }
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    class Bridge {
        @JavascriptInterface public void setUnpaid(String month, int count) {
            getSharedPreferences("fees", MODE_PRIVATE).edit().putString("month", month).putInt("count", count).apply();
        }
        @JavascriptInterface public void notifyNow(String text) { Reminder.show(MainActivity.this, text); }
        @JavascriptInterface public void printPage() {
            runOnUiThread(() -> ((PrintManager) getSystemService(PRINT_SERVICE))
                    .print("PoloDesk", web.createPrintDocumentAdapter("PoloDesk"), null));
        }
        @JavascriptInterface public void saveFile(String name, String mime, String base64) {
            String msg = "Saved to Downloads: " + name;
            try {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                v.put(MediaStore.Downloads.MIME_TYPE, mime);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    out.write(Base64.decode(base64, Base64.DEFAULT));
                }
            } catch (Exception e) { msg = "Save failed"; }
            final String m = msg;
            runOnUiThread(() -> Toast.makeText(MainActivity.this, m, Toast.LENGTH_LONG).show());
        }
    }
}

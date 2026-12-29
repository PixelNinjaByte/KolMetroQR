package in.pixelninjabyte.metroqr;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.SslErrorHandler;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String BASE_URL =
            "https://kmafc.indianrailways.gov.in/webQRTicketing/kolkatametro/home";
    private static final int LIST = 0, WEB = 1, TICKET = 2;

    private final List<String[]> stations = new ArrayList<String[]>();   // {name, value}
    private final List<String[]> shown = new ArrayList<String[]>();
    private SharedPreferences prefs;
    private ArrayAdapter<String> adapter;
    private View listScreen, webScreen, ticketScreen, errorPanel;
    private TextView errorText, ticketTime;
    private ImageView ticketImage;
    private WebView web;
    private int screen = LIST;
    private boolean bright, clearOnLoad;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("metro", MODE_PRIVATE);
        loadStations();

        FrameLayout root = new FrameLayout(this);
        root.setFitsSystemWindows(true);
        root.addView(listScreen = buildList());
        root.addView(webScreen = buildWeb());
        root.addView(ticketScreen = buildTicket());
        setContentView(root);

        if (state != null && state.getInt("screen") == WEB && web.restoreState(state) != null) {
            show(WEB);
        } else {
            show(LIST);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("screen", screen);
        if (screen == WEB) web.saveState(out);
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    public void onBackPressed() {
        if (screen == WEB && errorPanel.getVisibility() != View.VISIBLE && web.canGoBack()) {
            web.goBack();
        } else if (screen != LIST) {
            show(LIST);
        } else {
            super.onBackPressed();
        }
    }

    // ---------- screens ----------

    private View buildList() {
        LinearLayout box = column();
        TextView title = text("Choose your source station", 20);
        box.addView(title);
        box.addView(text("Tap to open. Long press to favourite or fix a station. Unofficial app.", 13));
        box.addView(button("Saved ticket", new View.OnClickListener() {
            public void onClick(View v) { openSaved(); }
        }));
        ListView list = new ListView(this);
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1);
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int i, long id) { open(shown.get(i)); }
        });
        list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            public boolean onItemLongClick(AdapterView<?> p, View v, int i, long id) {
                options(shown.get(i));
                return true;
            }
        });
        box.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        return box;
    }

    private View buildWeb() {
        LinearLayout box = column();
        LinearLayout bar = new LinearLayout(this);
        bar.addView(button("Stations", new View.OnClickListener() {
            public void onClick(View v) { show(LIST); }
        }), weight());
        bar.addView(button("Reload", new View.OnClickListener() {
            public void onClick(View v) { retry(); }
        }), weight());
        bar.addView(button("Bright", new View.OnClickListener() {
            public void onClick(View v) { setBright(!bright); }
        }), weight());
        bar.addView(button("Save QR", new View.OnClickListener() {
            public void onClick(View v) { saveTicket(); }
        }), weight());
        box.addView(bar);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);   // payment gateways
        web.setWebViewClient(new Client());
        web.setDownloadListener(new DownloadListener() {
            public void onDownloadStart(String url, String ua, String cd, String mime, long len) {
                if (url.startsWith("https:")) {
                    start(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } else {
                    toast("Can't download this here. Use Save QR instead.");
                }
            }
        });

        LinearLayout error = column();
        error.setGravity(Gravity.CENTER);
        error.setBackgroundColor(Color.WHITE);
        errorText = text("", 16);
        errorText.setGravity(Gravity.CENTER);
        error.addView(errorText);
        error.addView(button("Retry", new View.OnClickListener() {
            public void onClick(View v) { retry(); }
        }));
        error.addView(button("Show saved ticket", new View.OnClickListener() {
            public void onClick(View v) { openSaved(); }
        }));
        errorPanel = error;

        FrameLayout page = new FrameLayout(this);
        page.addView(web);
        page.addView(errorPanel);
        box.addView(page, new LinearLayout.LayoutParams(-1, 0, 1));
        return box;
    }

    private View buildTicket() {
        LinearLayout box = column();
        box.setBackgroundColor(Color.WHITE);
        box.addView(button("Stations", new View.OnClickListener() {
            public void onClick(View v) { show(LIST); }
        }));
        ticketTime = text("", 13);
        box.addView(ticketTime);
        ticketImage = new ImageView(this);
        box.addView(ticketImage, new LinearLayout.LayoutParams(-1, 0, 1));
        return box;
    }

    private void show(int which) {
        screen = which;
        listScreen.setVisibility(which == LIST ? View.VISIBLE : View.GONE);
        webScreen.setVisibility(which == WEB ? View.VISIBLE : View.GONE);
        ticketScreen.setVisibility(which == TICKET ? View.VISIBLE : View.GONE);
        setBright(which == TICKET);
        if (which == LIST) refreshList();
    }

    // ---------- stations ----------

    private void loadStations() {
        try {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(getAssets().open("stations.txt"), "UTF-8"));
            for (String line; (line = in.readLine()) != null; ) {
                String[] p = line.split("\\|");
                if (p.length == 2) stations.add(p);
            }
            in.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private Set<String> favourites() {
        return new HashSet<String>(prefs.getStringSet("fav", new HashSet<String>()));
    }

    private String valueOf(String[] station) {
        return prefs.getString("value:" + station[0], station[1]);
    }

    /** Order: last used, then favourites, then the rest. */
    private void refreshList() {
        String last = prefs.getString("last", "");
        Set<String> fav = favourites();
        shown.clear();
        for (String[] s : stations) if (s[0].equals(last)) shown.add(s);
        for (String[] s : stations) if (!s[0].equals(last) && fav.contains(s[0])) shown.add(s);
        for (String[] s : stations) if (!s[0].equals(last) && !fav.contains(s[0])) shown.add(s);
        adapter.clear();
        for (String[] s : shown) {
            adapter.add((fav.contains(s[0]) ? "\u2605 " : "") + s[0]
                    + (s[0].equals(last) ? "  (last used)" : ""));
        }
    }

    private void open(String[] station) {
        prefs.edit().putString("last", station[0]).apply();
        clearOnLoad = true;
        show(WEB);
        load(BASE_URL + "?src_station=" + Uri.encode(valueOf(station)));
    }

    private void options(final String[] station) {
        final boolean isFav = favourites().contains(station[0]);
        String[] items = {isFav ? "Remove favourite" : "Add favourite", "Edit link value"};
        new AlertDialog.Builder(this).setTitle(station[0])
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        if (which == 1) {
                            editValue(station);
                            return;
                        }
                        Set<String> fav = favourites();
                        if (isFav) fav.remove(station[0]); else fav.add(station[0]);
                        prefs.edit().putStringSet("fav", fav).apply();
                        refreshList();
                    }
                }).show();
    }

    private void editValue(final String[] station) {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(valueOf(station));
        new AlertDialog.Builder(this).setTitle("Text after src_station=").setView(input)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String v = input.getText().toString().trim().replace("%20", " ");
                        if (!v.isEmpty()) prefs.edit().putString("value:" + station[0], v).apply();
                    }
                })
                .setNeutralButton("Reset", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        prefs.edit().remove("value:" + station[0]).apply();
                    }
                })
                .setNegativeButton("Cancel", null).show();
    }

    // ---------- web ----------

    private void load(String url) {
        errorPanel.setVisibility(View.GONE);
        web.loadUrl(url);
    }

    private void retry() {
        errorPanel.setVisibility(View.GONE);
        web.reload();
    }

    private void fail(String message) {
        errorText.setText(message);
        errorPanel.setVisibility(View.VISIBLE);
    }

    private class Client extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            if (url.startsWith("https:")) return false;
            openExternal(url);
            return true;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            if (clearOnLoad) {          // Back should not walk into the previous station
                view.clearHistory();
                clearOnLoad = false;
            }
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError err) {
            if (req.isForMainFrame()) {
                fail("Couldn't load the page. Check your internet.\n" + err.getDescription());
            }
        }

        @Override
        public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
            handler.cancel();
            if (error.getUrl().equals(view.getUrl()) || view.getProgress() < 100) {
                fail("The site's security certificate could not be verified.");
            }
        }
    }

    /** Hands UPI and other app links to the matching app. */
    private void openExternal(String url) {
        String scheme = Uri.parse(url).getScheme();
        if (scheme == null || scheme.equals("http") || scheme.equals("file")
                || scheme.equals("content") || scheme.equals("javascript") || scheme.equals("data")) {
            toast("Blocked an unsafe link");
            return;
        }
        if (!scheme.equals("intent")) {
            start(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            return;
        }
        try {
            Intent i = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
            i.addCategory(Intent.CATEGORY_BROWSABLE);
            i.setComponent(null);
            i.setSelector(null);
            i.setFlags(0);
            try {
                startActivity(i);
            } catch (Exception e) {
                String fallback = i.getStringExtra("browser_fallback_url");
                if (fallback != null && fallback.startsWith("https:")) load(fallback);
                else toast("No app found for this payment option");
            }
        } catch (Exception e) {
            toast("Couldn't open that link");
        }
    }

    private void start(Intent intent) {
        try {
            startActivity(intent);
        } catch (Exception e) {
            toast("No app found to open this");
        }
    }

    // ---------- ticket ----------

    private File ticketFile() {
        return new File(getFilesDir(), "ticket.png");
    }

    /** Saves what is visible on the page, so the QR works without internet. */
    private void saveTicket() {
        if (web.getWidth() == 0 || errorPanel.getVisibility() == View.VISIBLE) {
            toast("Nothing to save");
            return;
        }
        Bitmap b = Bitmap.createBitmap(web.getWidth(), web.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(Color.WHITE);
        c.translate(-web.getScrollX(), -web.getScrollY());
        web.draw(c);
        try {
            FileOutputStream out = new FileOutputStream(ticketFile());
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
            toast("Saved. Open 'Saved ticket' to check the QR is clear.");
        } catch (IOException e) {
            toast("Couldn't save");
        }
        b.recycle();
    }

    private void openSaved() {
        if (!ticketFile().exists()) {
            toast("No saved ticket yet");
            return;
        }
        ticketImage.setImageBitmap(BitmapFactory.decodeFile(ticketFile().getPath()));
        ticketTime.setText("Saved " + DateFormat.getDateTimeInstance()
                .format(new Date(ticketFile().lastModified())));
        show(TICKET);
    }

    // ---------- helpers ----------

    private void setBright(boolean on) {
        bright = on;
        WindowManager.LayoutParams p = getWindow().getAttributes();
        p.screenBrightness = on ? 1f : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        getWindow().setAttributes(p);
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, -2, 1);
    }

    private TextView text(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        t.setPadding(pad, pad / 2, pad, pad / 2);
        return t;
    }

    private Button button(String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(click);
        return b;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}

package br.lume.calc;

import android.app.*;
import android.app.admin.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.math.*;
import java.net.URL;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

public class Main extends Activity {
  final int bg = Color.BLACK,
      panel = 0x42afddff,
      mint = 0xffa4edff,
      dim = 0xffd1dfef,
      white = 0xfff4faf9;
  SharedPreferences p;
  LinearLayout root;
  TextView display, hint, title;
  String entry = "", first = "", op = "", folder = "", query = "";
  boolean unlocked, done, setup, picking, busy;
  BigDecimal left;
  Set<String> folders;

  Dialog dialog;

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  LinearLayout box(boolean vertical) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(vertical ? 1 : 0);
    l.setGravity(Gravity.CENTER);
    return l;
  }

  TextView label(String s, int size, int color) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextColor(color);
    t.setTextSize(size);
    t.setGravity(17);
    t.setPadding(dp(4), 0, dp(4), 0);
    return t;
  }

  GradientDrawable shape(int color, int radius) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(radius));
    return d;
  }

  TextView button(String s, int size, int color, int ink, Runnable action) {
    TextView t = label(s, size, ink);
    GradientDrawable glass =
        new GradientDrawable(
            GradientDrawable.Orientation.TL_BR, new int[] {0x64e8ffff, color, 0x31d3f3ff});
    glass.setCornerRadius(dp(26));
    glass.setStroke(dp(1), 0x64ffffff);
    t.setBackground(
        new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44668888), glass, null));
    t.setOnClickListener(v -> action.run());
    return t;
  }

  void cell(LinearLayout row, View v, int h) {
    LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, h < 0 ? -1 : dp(h), 1);
    a.setMargins(dp(4), dp(4), dp(4), dp(4));
    row.addView(v, a);
  }

  void toast(String s) {
    Toast.makeText(this, s, Toast.LENGTH_LONG).show();
  }

  public void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    p = getSharedPreferences("local", 0);

    initCatalog();
    root = box(true);
    getWindow().setStatusBarColor(Color.BLACK);
    getWindow().setNavigationBarColor(Color.BLACK);
    root.setBackgroundColor(Color.BLACK);
    setContentView(root);
    root.setOnApplyWindowInsetsListener(
        (v, i) -> {
          v.setPadding(
              i.getSystemWindowInsetLeft(),
              i.getSystemWindowInsetTop(),
              i.getSystemWindowInsetRight(),
              i.getSystemWindowInsetBottom());
          return i;
        });
    calc();
  }

  protected void onStop() {
    super.onStop();
    if (!isFinishing() && (busy || unlocked || !entry.isEmpty() || !first.isEmpty())) {
      removeGlass();
      calc();
    }
  }

  protected void onDestroy() {
    removeGlass();
    closeWeb();
    super.onDestroy();
  }

  public void onBackPressed() {
    if (playOpen && web != null && web.canGoBack()) {
      web.goBack();
      return;
    }
    if (immersive && web != null) {
      setVmFullscreen(false);
      web.evaluateJavascript("displayMode(false)", null);
      return;
    }
    if (unlocked) {
      if (web != null) screen(folder, picking);
      else if (picking || !folder.isEmpty() || !query.isEmpty()) home("");
      else calc();
    } else if (pinMode && !setup) calc();
    else super.onBackPressed();
  }

  boolean pinMode;
  WebView web;

  boolean immersive;

  void setVmFullscreen(boolean enabled) {
    if (immersive == enabled) return;
    immersive = enabled;
    for (int i = 0; i < root.getChildCount(); i++) {
      View child = root.getChildAt(i);
      if (child != web) child.setVisibility(enabled ? View.GONE : View.VISIBLE);
    }
    if (Build.VERSION.SDK_INT >= 30) {
      WindowInsetsController controller = getWindow().getInsetsController();
      if (controller != null) {
        if (enabled) {
          controller.setSystemBarsBehavior(
              WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
          controller.hide(WindowInsets.Type.systemBars());
        } else {
          controller.show(WindowInsets.Type.systemBars());
          controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_DEFAULT);
        }
      }
    } else {
      getWindow()
          .getDecorView()
          .setSystemUiVisibility(
              enabled
                  ? View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                      | View.SYSTEM_UI_FLAG_FULLSCREEN
                      | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                  : View.SYSTEM_UI_FLAG_VISIBLE);
    }
    root.requestApplyInsets();
  }

  void closeWeb() {
    playOpen = false;
    setVmFullscreen(false);
    if (web != null) {
      root.removeView(web);
      web.stopLoading();
      web.destroy();
      web = null;
    }
  }

  void calc() {
    keyboard(!p.contains("hash"));
  }

  void keyboard(boolean secret) {
    if (unlocked) removeGlass();
    unlocked = false;
    closeWeb();
    if (dialog != null) dialog.dismiss();
    setup = !p.contains("hash");
    pinMode = secret;
    first = "";
    reset();
    title = label(setup ? "Crie seu PIN" : "Digite seu PIN", 20, white);
    hint =
        label(
            setup ? "Use 4 a 8 números e toque em =" : secret ? "Toque em = para entrar" : "",
            15,
            dim);
    display = label(secret ? dots() : "0", 24, white);
    showGlass();
  }

  String dots() {
    String s = "";
    for (int i = 0; i < 8; i++) s += (i < entry.length() ? "●" : "○") + " ";
    return s.trim();
  }

  void reset() {
    entry = op = "";
    left = null;
    done = false;
  }

  String fmt(BigDecimal n) {
    return n.round(MathContext.DECIMAL64).stripTrailingZeros().toString();
  }

  void press(String k) {
    if (busy) return;
    try {
      if (k.equals("AC")) {
        reset();
        if (!pinMode) hint.setText("");
      } else if (k.equals("⌫")) {
        if (!entry.isEmpty()) entry = entry.substring(0, entry.length() - 1);
        done = false;
        if (entry.equals("-")) entry = "";
      } else if (k.matches("[0-9]")) {
        if (done) {
          reset();
          hint.setText("");
        }
        if (entry.length() < (pinMode ? 8 : 16)) entry += k;
      } else if (pinMode) {
        if (!k.equals("=")) return;
        if (entry.length() < 4) {
          toast("Use de 4 a 8 números");
          return;
        }
        if (!setup) {
          verify(false);
          return;
        }
        if (first.isEmpty()) {
          first = entry;
          entry = "";
          title.setText("Confirme seu PIN");
          hint.setText("Repita os números e toque em =");
        } else if (!first.equals(entry)) {
          toast("Os números são diferentes. Tente de novo.");
          calc();
          return;
        } else {
          verify(true);
          return;
        }
      } else if (k.equals(",")) {
        if (done) reset();
        if (entry.isEmpty()) entry = "0";
        if (!entry.contains(".")) entry += ".";
      } else if (k.equals("±")) {
        if (!entry.isEmpty()) entry = entry.startsWith("-") ? entry.substring(1) : "-" + entry;
      } else if (k.equals("%")) {
        BigDecimal n = new BigDecimal(entry).movePointLeft(2);
        if (op.equals("+") || op.equals("−")) n = n.multiply(left);
        entry = fmt(n);
      } else if (k.equals("=") && op.isEmpty()) {
        if (!done && entry.matches("[0-9]{4,8}")) {
          verify(false);
          return;
        }
        done = true;
      } else {
        if (entry.isEmpty() && left != null && !k.equals("=")) {
          op = k;
          hint.setText(fmt(left) + " " + op);
          return;
        }
        BigDecimal n = new BigDecimal(entry.isEmpty() ? "0" : entry);
        if (left != null) {
          hint.setText((fmt(left) + " " + op + " " + entry + " =").replace('.', ','));
          switch (op) {
            case "+":
              n = left.add(n);
              break;
            case "−":
              n = left.subtract(n);
              break;
            case "×":
              n = left.multiply(n);
              break;
            case "÷":
              n = left.divide(n, MathContext.DECIMAL64);
          }
        }
        reset();
        if (k.equals("=")) {
          entry = fmt(n);
          done = true;
        } else {
          left = n;
          op = k;
          hint.setText(fmt(n).replace('.', ',') + " " + k);
        }
      }
      display.setText(pinMode ? dots() : entry.isEmpty() ? "0" : entry.replace('.', ','));
    } catch (Exception e) {
      reset();
      hint.setText("");
      display.setText("Erro");
    }
  }

  void verify(boolean create) {
    long wait = p.getLong("until", 0) - System.currentTimeMillis();
    if (wait > 0) {
      toast("Aguarde " + (wait / 1000 + 1) + " s");
      return;
    }
    String pin = entry;
    TextView old = display;
    busy = true;
    display.setText("••••");
    new Thread(
            () -> {
              try {
                byte[] salt =
                    create ? new byte[16] : Base64.getDecoder().decode(p.getString("salt", ""));
                if (create) new SecureRandom().nextBytes(salt);
                byte[] key =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                        .generateSecret(new PBEKeySpec(pin.toCharArray(), salt, 120000, 256))
                        .getEncoded();
                boolean ok =
                    create
                        || MessageDigest.isEqual(
                            key, Base64.getDecoder().decode(p.getString("hash", "")));
                runOnUiThread(
                    () -> {
                      busy = false;
                      if (old != display || isFinishing() || isDestroyed()) return;
                      if (create)
                        p.edit()
                            .putString("salt", Base64.getEncoder().encodeToString(salt))
                            .putString("hash", Base64.getEncoder().encodeToString(key))
                            .apply();
                      if (ok) {
                        p.edit().remove("fails").remove("until").apply();
                        reset();
                        first = "";
                        unlocked = true;
                        home("");
                        if (create) toast("Para voltar, digite o PIN e toque em =");
                      } else {
                        int f = p.getInt("fails", 0) + 1;
                        p.edit()
                            .putInt("fails", f)
                            .putLong("until", f % 5 == 0 ? System.currentTimeMillis() + 30000 : 0)
                            .apply();
                        if (pinMode) {
                          entry = "";
                          display.setText(dots());
                          hint.setText("PIN incorreto. Tente novamente.");
                        } else display.setText(pin);
                        done = true;
                        render();
                      }
                    });
              } catch (Exception e) {
                runOnUiThread(
                    () -> {
                      busy = false;
                      calc();
                      toast("Erro ao validar o PIN");
                    });
              }
            })
        .start();
  }

  void home(String name) {
    screen(name, false);
  }

  WebView shell;
  boolean ready;

  void showGlass() {
    if (shell == null) {
      WebView w = new WebView(this);
      shell = w;
      ready = false;
      w.setBackgroundColor(bg);
      WebSettings cfg = w.getSettings();
      cfg.setJavaScriptEnabled(true);
      cfg.setAllowFileAccess(false);
      cfg.setAllowContentAccess(false);
      cfg.setBlockNetworkLoads(true);
      w.setLongClickable(false);
      w.addJavascriptInterface(
          new Object() {
            @JavascriptInterface
            public void act(String action, String value) {
              runOnUiThread(
                  () -> {
                    if (shell != w || busy || isFinishing() || isDestroyed()) return;
                    if (!unlocked) {
                      if (action.equals("keyboard") && pinMode) keyboard(setup);
                      else if (action.equals("press")
                          && Arrays.asList("AC ± % ÷ 7 8 9 × 4 5 6 − 1 2 3 + , 0 ⌫ =".split(" "))
                              .contains(value)) {
                        press(value);
                        render();
                      }
                      return;
                    }
                    switch (action) {
                      case "home":
                        home("");
                        break;
                      case "back":
                        home(picking ? folder : "");
                        break;
                      case "shop":
                        screen(folder, true);
                        break;
                      case "lock":
                        calc();
                        break;
                      case "new":
                        newFolder();
                        break;
                      case "delete":
                        if (!folder.isEmpty()) deleteFolder();
                        break;
                      case "folder":
                        if (folders.contains(value)) home(value);
                        break;
                      case "ask":
                      case "msgr":
                      case "vm":
                        removeGlass();
                        feature(
                            action,
                            action.equals("vm")
                                ? "Android x86"
                                : action.equals("ask") ? "Ask Me" : "Msgr");
                        break;
                      case "sync":
                        if (picking) refreshCatalog();
                        break;
                      case "play":
                        if (picking) playPage(value);
                        break;
                      case "upgrade":
                      case "manage":
                      case "app":
                        if (loading.contains(value)) break;
                        Store.App item = store == null ? null : store.items.get(value);
                        if (item != null) {
                          boolean installed = getFileStreamPath(value).isFile();
                          if (picking
                              && (!installed
                                  || action.equals("upgrade")
                                      && p.getInt("release." + value, 0) < item.v)) download(item);
                          else if (installed && action.equals("manage")) manage(value, item.title);
                          else if (installed) {
                            removeGlass();
                            launch(value, item.title);
                          }
                          break;
                        }
                        int i = Arrays.asList(ids).indexOf(value);
                        if (i < 0 || loading.contains(value)) break;
                        if (getFileStreamPath(value).isFile()) {
                          if (action.equals("manage")) manage(value, names[i]);
                          else {
                            removeGlass();
                            launch(value, names[i]);
                          }
                        } else if (picking) install(value, folder);
                        break;
                    }
                  });
            }
          },
          "Glass");
      w.setWebViewClient(
          new WebViewClient() {
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
              return true;
            }

            public void onPageFinished(WebView v, String url) {
              if (shell == v) {
                ready = true;
                render();
              }
            }
          });
      root.removeAllViews();
      root.addView(w, -1, -1);
      try {
        w.loadDataWithBaseURL(
            "https://glass.invalid/",
            new String(read(getAssets().open("glass.html")), "UTF-8"),
            "text/html",
            "UTF-8",
            null);
      } catch (IOException e) {
        toast("Interface indisponível");
      }
    }
    render();
  }

  void removeGlass() {
    if (shell == null) return;
    WebView prev = shell;
    shell = null;
    ready = false;
    root.removeView(prev);
    prev.removeJavascriptInterface("Glass");
    prev.destroy();
  }

  Store store;
  boolean refreshing, playOpen;
  String storeStatus = "Catálogo local", lastError = "";
  byte[] storeKey;

  void initCatalog() {
    try {
      storeKey = read(getAssets().open("loja.der"));
      store = new Store(read(getAssets().open("loja.txt")), storeKey);
      File cache = getFileStreamPath("catalog.bin");
      if (cache.exists()) {
        Store saved = new Store(read(new FileInputStream(cache)), storeKey);
        if (saved.successor(store)) store = saved;
      }
    } catch (Exception ignored) {
      storeStatus = "Usando catálogo de reserva";
    }
  }

  void refreshCatalog() {
    if (store == null || refreshing) return;
    refreshing = true;
    storeStatus = "Buscando novidades…";
    render();
    Store prev = store;
    new Thread(
            () -> {
              try {
                byte[] bytes = Store.fetch("catalog.txt");
                Store next = new Store(bytes, storeKey);
                boolean update = next.successor(prev);
                if (update) Store.replace(getFileStreamPath("catalog.bin"), bytes);
                runOnUiThread(
                    () -> {
                      if (update) store = next;
                      storeStatus = update ? "Novidades disponíveis" : "Catálogo sincronizado";
                      refreshing = false;
                      render();
                    });
              } catch (Exception e) {
                runOnUiThread(
                    () -> {
                      refreshing = false;
                      storeStatus = "Sem sincronização • catálogo salvo";
                      render();
                    });
              }
            })
        .start();
  }

  void download(Store.App app) {
    String id = app.id, dest = folder;
    loading.add(id);
    lastError = "";
    render();
    boolean update = getFileStreamPath(id).isFile();
    new Thread(
            () -> {
              try {
                byte[] data = Store.fetch(id + "-" + app.v + ".html");
                app.check(data);
                Store.replace(getFileStreamPath(id), data);
                runOnUiThread(
                    () -> {
                      loading.remove(id);
                      p.edit()
                          .putString("verified." + id, app.sha)
                          .putInt("release." + id, app.v)
                          .apply();
                      if (!update)
                        move(
                            "mini/" + id,
                            p.getStringSet("folders", Collections.emptySet()).contains(dest)
                                ? dest
                                : "");
                      if (unlocked && web == null) {
                        render();
                        toast(app.title + (update ? " atualizado" : " instalado"));
                      }
                    });
              } catch (Exception e) {
                runOnUiThread(
                    () -> {
                      loading.remove(id);
                      lastError =
                          "Não foi possível baixar "
                              + app.title
                              + ". Verifique a conexão e tente novamente.";
                      render();
                    });
              }
            })
        .start();
  }

  void playPage(String term) {
    removeGlass();
    WebView w = new WebView(this);
    web = w;
    playOpen = true;
    root.removeAllViews();
    LinearLayout bar = box(false);
    cell(bar, button("‹ Loja", 14, panel, mint, () -> screen(folder, true)), 44);
    cell(bar, label("Google Play", 14, white), 44);
    cell(bar, button("Bloquear", 14, panel, mint, this::calc), 44);
    root.addView(bar, -1, dp(56));
    root.addView(
        label("play.google.com  •  Instala no dispositivo vinculado", 12, dim), -1, dp(34));
    root.addView(w, new LinearLayout.LayoutParams(-1, 0, 1));
    navigationHandle();
    WebSettings cfg = w.getSettings();
    cfg.setAllowFileAccess(false);
    cfg.setAllowContentAccess(false);
    cfg.setJavaScriptEnabled(true);
    cfg.setDomStorageEnabled(true);
    cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    w.setWebViewClient(
        new WebViewClient() {
          public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest r) {
            android.net.Uri u = r.getUrl();
            boolean allowed =
                "https".equals(u.getScheme()) && "play.google.com".equals(u.getHost());
            if (!allowed && r.isForMainFrame())
              toast("Somente páginas da loja. O login do Google não é compatível nesta janela.");
            return !allowed;
          }

          public void onReceivedError(WebView view, WebResourceRequest r, WebResourceError error) {
            if (r.isForMainFrame()) toast("Não foi possível carregar o Google Play.");
          }
        });
    w.loadUrl(
        "https://play.google.com/store/"
            + (term.trim().isEmpty()
                ? "apps?hl=pt_BR"
                : "search?c=apps&hl=pt_BR&q=" + android.net.Uri.encode(term.trim())));
  }

  void render() {
    if (!ready || shell == null) return;
    try {
      org.json.JSONObject o = new org.json.JSONObject();
      o.put("folder", unlocked ? folder : "");
      if (unlocked) {
        o.put("mode", picking ? "store" : folder.isEmpty() ? "home" : "folder");
        o.put("folders", new org.json.JSONArray(folders));
        org.json.JSONArray list = new org.json.JSONArray();
        for (String id : ids)
          list.put(
              new org.json.JSONObject()
                  .put("id", id)
                  .put("installed", getFileStreamPath(id).isFile())
                  .put("folder", p.getString("mini/" + id, ""))
                  .put("loading", loading.contains(id)));
        if (store != null)
          for (Store.App a : store.items.values()) {
            boolean installed = getFileStreamPath(a.id).isFile();
            list.put(
                new org.json.JSONObject()
                    .put("id", a.id)
                    .put("title", a.title)
                    .put("group", a.group)
                    .put("icon", a.icon)
                    .put("desc", a.desc)
                    .put("size", a.size)
                    .put("v", a.v)
                    .put("upgrade", installed && p.getInt("release." + a.id, 0) < a.v)
                    .put("folder", p.getString("mini/" + a.id, ""))
                    .put("installed", installed)
                    .put("loading", loading.contains(a.id)));
          }
        o.put("apps", list)
            .put("status", storeStatus)
            .put("refreshing", refreshing)
            .put("failure", lastError);
      } else {
        o.put("mode", pinMode ? "pin" : "calc")
            .put("title", title.getText().toString())
            .put("hint", hint.getText().toString())
            .put("display", pinMode ? "" : display.getText().toString())
            .put("count", entry.length())
            .put("setup", setup);
      }
      shell.evaluateJavascript("update(" + o.toString() + ")", null);
    } catch (org.json.JSONException e) {
      toast("Erro de interface");
    }
  }

  void screen(String name, boolean pick) {
    closeWeb();
    folder = name;
    picking = pick;
    query = "";
    folders = new TreeSet<>(p.getStringSet("folders", Collections.emptySet()));
    showGlass();
    if (pick) refreshCatalog();
  }

  void navigationHandle() {
    FrameLayout area = new FrameLayout(this);
    View line = new View(this);
    line.setBackground(shape(0xeef4fbff, 6));
    area.addView(line, new FrameLayout.LayoutParams(dp(125), dp(5), 17));
    area.setContentDescription("Voltar à tela inicial");
    area.setOnClickListener(v -> home(""));
    area.setOnTouchListener(
        new View.OnTouchListener() {
          float start;

          public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
              case MotionEvent.ACTION_DOWN:
                start = e.getRawY();
                return true;
              case MotionEvent.ACTION_UP:
                if (e.getRawY() <= start + dp(8)) v.performClick();
                return true;
              default:
                return true;
            }
          }
        });
    root.addView(area, -1, dp(26));
  }

  void feature(String id, String title) {
    try {
      WebView w = new WebView(this);
      web = w;
      root.removeAllViews();
      LinearLayout bar = box(false);
      cell(bar, button("‹ Voltar", 14, panel, mint, () -> screen(folder, picking)), 44);
      cell(bar, label(title, 16, white), 44);
      cell(bar, button("Bloquear", 14, panel, mint, this::calc), 44);
      root.addView(bar, -1, dp(56));
      root.addView(w, new LinearLayout.LayoutParams(-1, 0, 1));
      navigationHandle();
      WebSettings cfg = w.getSettings();
      cfg.setAllowFileAccess(false);
      cfg.setAllowContentAccess(false);
      cfg.setDomStorageEnabled(true);
      cfg.setJavaScriptEnabled(true);
      cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
      w.setBackgroundColor(bg);
      if (id.equals("vm")) {
        w.setKeepScreenOn(true);
        w.addJavascriptInterface(
            new Object() {
              @JavascriptInterface
              public void full(boolean enabled) {
                runOnUiThread(
                    () -> {
                      if (web == w && unlocked) setVmFullscreen(enabled);
                    });
              }
            },
            "VmWindow");
      }
      String host = id + ".invalid";
      w.setWebViewClient(
          new WebViewClient() {
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
              return true;
            }

            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
              android.net.Uri uri = r.getUrl();
              String path = uri.getPath();
              if ("https".equals(uri.getScheme()) && host.equals(uri.getHost()) && path != null) {
                try {
                  if (id.equals("vm") && path.matches("/disc/[0-9]{1,9}-[0-9]{1,9}[.]iso"))
                    return new WebResourceResponse(
                        "application/octet-stream", null, chunk(path.substring(6)));
                  if (id.equals("vm")
                      && (path.equals("/apps.bin")
                          || path.equals("/lista.bin")
                          || path.equals("/foco.bin"))) {
                    byte[] data = read(getAssets().open("vm" + path));
                    try {
                      java.net.URLConnection c =
                          new URL(
                                  "https://raw.githubusercontent.com/brayantenani06-design/calculadora-launcher/main/projeto/catalogo/vm"
                                      + path)
                              .openConnection();
                      c.setConnectTimeout(4000);
                      c.setReadTimeout(8000);
                      byte[] got = read(c.getInputStream());
                      if (Arrays.equals(got, data)) data = got;
                    } catch (IOException ignored) {
                    }
                    return new WebResourceResponse(
                        "application/octet-stream", null, new ByteArrayInputStream(data));
                  }
                  if (path.matches("/[a-zA-Z0-9_-]+[.](html|js|bin|wasm)")) {
                    String mime =
                        path.endsWith(".html")
                            ? "text/html"
                            : path.endsWith(".js")
                                ? "application/javascript"
                                : path.endsWith(".wasm")
                                    ? "application/wasm"
                                    : "application/octet-stream";
                    return new WebResourceResponse(
                        mime,
                        mime.contains("html") || mime.contains("javascript") ? "UTF-8" : null,
                        getAssets().open(id + path));
                  }
                } catch (Exception ignored) {
                }
              }
              if (id.equals("ask")
                  && "https".equals(uri.getScheme())
                  && ("pt.wikipedia.org".equals(uri.getHost())
                      || "generativelanguage.googleapis.com".equals(uri.getHost()))) return null;
              return new WebResourceResponse(
                  "text/plain",
                  "UTF-8",
                  404,
                  "Unavailable",
                  Collections.emptyMap(),
                  new ByteArrayInputStream(new byte[0]));
            }

            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail d) {
              if (web == view) {
                setVmFullscreen(false);
                root.removeView(view);
                web = null;
                view.destroy();
                calc();
                toast("O WebView foi encerrado. Confira a memória disponível.");
              }
              return true;
            }
          });
      w.loadUrl("https://" + host + "/index.html");
    } catch (Exception ex) {
      calc();
      toast("Atualize o Android System WebView.");
    }
  }

  InputStream chunk(String part) throws Exception {
    int start = Integer.parseInt(part.split("-")[0]);
    if (start % 1048576 != 0
        || start >= 247463936
        || !part.equals(start + "-" + (start + 1048576) + ".iso")) throw new IOException();
    File file = new File(getCacheDir(), "android4-" + part);
    byte[] hashes = read(getAssets().open("vm/chunks.sha256"));
    int offset = start / 1048576 * 32;
    byte[] expected = Arrays.copyOfRange(hashes, offset, offset + 32);
    byte[] bytes = new byte[1048576];
    if (file.length() == bytes.length) {
      try (DataInputStream in = new DataInputStream(new FileInputStream(file))) {
        in.readFully(bytes);
      }
      if (Arrays.equals(expected, MessageDigest.getInstance("SHA-256").digest(bytes)))
        return bootConfig(start, bytes);
    }
    java.net.URLConnection c =
        new URL("https://i.copy.sh/android_x86_nonsse3_4.4r1_20140904/" + part).openConnection();
    c.setConnectTimeout(12000);
    c.setReadTimeout(30000);

    try (DataInputStream input = new DataInputStream(c.getInputStream())) {
      input.readFully(bytes);
    }
    if (!Arrays.equals(expected, MessageDigest.getInstance("SHA-256").digest(bytes)))
      throw new IOException();
    try {
      File tmp = File.createTempFile("disc", ".part", getCacheDir());
      try (FileOutputStream out = new FileOutputStream(tmp)) {
        out.write(bytes);
      }
      if (!tmp.renameTo(file)) tmp.delete();
    } catch (IOException ignored) {
    }
    return bootConfig(start, bytes);
  }

  // Set the Live CD to VESA graphics and use the virtual disk as /data.
  InputStream bootConfig(int start, byte[] bytes) throws IOException {
    if (start == 246415360) {
      byte[] cfg = read(getAssets().open("vm/boot.cfg"));
      Arrays.fill(bytes, 368640, 369778, (byte) 32);
      System.arraycopy(cfg, 0, bytes, 368640, cfg.length);
    }
    return new ByteArrayInputStream(bytes);
  }

  void manage(String id, String name) {
    ArrayList<String> choices = new ArrayList<>();
    choices.add("Desinstalar");
    choices.add("Tela inicial");
    choices.addAll(folders);
    dialog =
        new AlertDialog.Builder(this)
            .setTitle(name)
            .setItems(
                choices.toArray(new String[0]),
                (d, n) -> {
                  if (n == 0) {
                    dialog =
                        new AlertDialog.Builder(this)
                            .setMessage("Desinstalar " + name + " e apagar seus dados?")
                            .setNegativeButton("Cancelar", null)
                            .setPositiveButton(
                                "Desinstalar",
                                (z, k) -> {
                                  if (deleteFile(id)) {
                                    p.edit()
                                        .remove("release." + id)
                                        .remove("verified." + id)
                                        .apply();
                                    WebStorage.getInstance().deleteOrigin(origin(id));
                                    p.edit()
                                        .putString("instance_" + id, UUID.randomUUID().toString())
                                        .apply();
                                    move("mini/" + id, null);
                                    render();
                                  } else toast("Erro ao remover");
                                })
                            .show();
                  } else {
                    move("mini/" + id, n == 1 ? "" : choices.get(n));
                    render();
                  }
                })
            .show();
  }

  final String[] ids = {"pares", "luz", "pulso", "notas"},
      names = {"Pares", "Constelação", "Pulso", "Notas"},
      symbols = {"🍒", "✦", "◎", "✎"};
  Set<String> loading = new HashSet<>();

  byte[] read(InputStream stream) throws IOException {
    try (InputStream input = stream;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
      byte[] chunk = new byte[4096];
      int n;
      while ((n = input.read(chunk)) != -1) {
        if (buffer.size() + n > 262144) throw new IOException();
        buffer.write(chunk, 0, n);
      }
      return buffer.toByteArray();
    }
  }

  byte[] bundled(String id) throws IOException {
    return read(getAssets().open(id + ".html"));
  }

  void install(String id, String dest) {
    loading.add(id);
    render();
    new Thread(
            () -> {
              String result;
              try {
                byte[] trusted = bundled(id), data = trusted;
                result = "Instalado com a cópia offline";
                try {
                  java.net.URLConnection conn =
                      new URL(
                              "https://raw.githubusercontent.com/brayantenani06-design/calculadora-launcher/main/projeto/catalogo/"
                                  + id
                                  + ".html")
                          .openConnection();
                  conn.setConnectTimeout(3500);
                  conn.setReadTimeout(4500);
                  byte[] download = read(conn.getInputStream());
                  if (Arrays.equals(download, trusted)) {
                    data = download;
                    result = "Download concluído • Instalado";
                  }
                } catch (IOException ignored) {
                }
                File temp = File.createTempFile("install", ".tmp", getFilesDir());
                try (FileOutputStream out = new FileOutputStream(temp)) {
                  out.write(data);
                }
                if (!temp.renameTo(getFileStreamPath(id))) throw new IOException();
              } catch (Exception ex) {
                result = "Falha na instalação";
              }
              String msg = result;
              runOnUiThread(
                  () -> {
                    loading.remove(id);
                    if (getFileStreamPath(id).exists())
                      move(
                          "mini/" + id,
                          p.getStringSet("folders", Collections.emptySet()).contains(dest)
                              ? dest
                              : "");
                    if (unlocked && web == null) {
                      render();
                      toast(msg);
                    }
                  });
            })
        .start();
  }

  String origin(String id) {
    return "https://" + id + p.getString("instance_" + id, "") + ".invalid";
  }

  void launch(String id, String name) {
    try {
      byte[] data = read(openFileInput(id));
      Store.App current = store == null ? null : store.items.get(id);
      if (current != null) {
        String digest = Store.hash(data);
        if (!digest.equals(current.sha) && !digest.equals(p.getString("verified." + id, "")))
          throw new IOException();
      } else if (!Arrays.equals(data, bundled(id))) throw new IOException();
      WebView w = new WebView(this);
      web = w;
      root.removeAllViews();
      LinearLayout bar = box(false);
      cell(bar, button("‹ Voltar", 15, panel, mint, () -> screen(folder, picking)), 44);
      cell(bar, label(name, 14, white), 44);
      cell(bar, button("Bloquear", 14, panel, mint, this::calc), 44);
      root.addView(bar, -1, dp(56));
      root.addView(w, new LinearLayout.LayoutParams(-1, 0, 1));
      navigationHandle();
      w.setBackgroundColor(bg);
      WebSettings cfg = w.getSettings();
      cfg.setAllowFileAccess(false);
      cfg.setAllowContentAccess(false);
      cfg.setBlockNetworkLoads(true);
      cfg.setDomStorageEnabled(true);
      cfg.setJavaScriptEnabled(true);
      w.setWebViewClient(
          new WebViewClient() {
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest r) {
              return true;
            }
          });
      w.loadDataWithBaseURL(
          origin(id) + "/",
          "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none';script-src"
              + " 'unsafe-inline';style-src 'unsafe-inline';img-src data:\">"
              + new String(data, "UTF-8"),
          "text/html",
          "UTF-8",
          null);
    } catch (Exception ex) {
      home("");
      toast("Verifique o Android System WebView ou reinstale o miniapp");
    }
  }

  void move(String id, String dest) {
    p.edit().putString(id, dest).apply();
  }

  void newFolder() {
    EditText input = new EditText(this);
    input.setSingleLine();
    input.setHint("Nome da pasta");
    input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(24)});
    dialog =
        new AlertDialog.Builder(this)
            .setTitle("Nova pasta")
            .setView(input)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton(
                "Criar",
                (d, i) -> {
                  String f = input.getText().toString().trim();
                  if (f.isEmpty() || !folders.add(f)) {
                    toast("Escolha um nome novo");
                    return;
                  }
                  p.edit().putStringSet("folders", new HashSet<>(folders)).apply();
                  home(f);
                })
            .show();
  }

  void deleteFolder() {
    dialog =
        new AlertDialog.Builder(this)
            .setMessage("Excluir a pasta e mover seus atalhos para a tela inicial?")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton(
                "Excluir",
                (d, i) -> {
                  for (Map.Entry<String, ?> e : p.getAll().entrySet())
                    if (e.getKey().contains("/") && folder.equals(e.getValue()))
                      move(e.getKey(), "");
                  folders.remove(folder);
                  p.edit().putStringSet("folders", folders).apply();
                  home("");
                })
            .show();
  }
}

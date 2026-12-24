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
  final int bg = 0xff101619,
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
  GridLayout grid;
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
    t.setBackground(
        new RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x44668888), shape(color, 26), null));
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

    root = box(true);
    root.setBackground(
        new Drawable() {
          public void draw(Canvas c) {
            float w = getBounds().width(), h = getBounds().height();
            if (w * h == 0) return;
            Paint q = new Paint(1);
            q.setShader(
                new LinearGradient(0, 0, w, h, 0xff143452, 0xff090d23, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, q);
            for (float[] a : new float[][] {{.12f, .32f, .84f}, {1, .72f, .88f}, {.8f, 0, .58f}}) {
              q.setShader(
                  new RadialGradient(
                      w * a[0],
                      h * a[1],
                      w * a[2],
                      a[0] == 1 ? 0x996449ce : a[1] == 0 ? 0x995086ef : 0x9924b2bf,
                      0,
                      Shader.TileMode.CLAMP));
              c.drawRect(0, 0, w, h, q);
            }
          }

          public int getOpacity() {
            return PixelFormat.OPAQUE;
          }

          public void setAlpha(int a) {}

          public void setColorFilter(ColorFilter f) {}
        });
    setContentView(root);
    root.setOnApplyWindowInsetsListener(
        (v, i) -> {
          v.setPadding(
              dp(12) + i.getSystemWindowInsetLeft(),
              dp(10) + i.getSystemWindowInsetTop(),
              dp(12) + i.getSystemWindowInsetRight(),
              dp(12) + i.getSystemWindowInsetBottom());
          return i;
        });
    calc();
  }

  protected void onStop() {
    super.onStop();
    if (busy || unlocked || !entry.isEmpty() || !first.isEmpty()) calc();
  }

  public void onBackPressed() {
    if (unlocked) {
      if (web != null) screen(folder, picking);
      else if (picking || !folder.isEmpty() || !query.isEmpty()) home("");
      else calc();
    } else if (pinMode && !setup) calc();
    else super.onBackPressed();
  }

  boolean pinMode;
  WebView web;

  void closeWeb() {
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
    unlocked = false;
    closeWeb();
    if (dialog != null) dialog.dismiss();
    setup = !p.contains("hash");
    pinMode = secret;
    first = "";
    reset();
    root.removeAllViews();
    title = label(setup ? "Crie seu PIN" : secret ? "Digite seu PIN" : "Calculadora", 20, white);
    root.addView(title, -1, dp(38));
    hint =
        label(
            setup ? "Use 4 a 8 números e toque em =" : secret ? "Toque em = para entrar" : "",
            15,
            dim);
    root.addView(hint, -1, dp(34));
    display = label(secret ? dots() : "0", secret ? 24 : 64, white);
    display.setSingleLine();
    if (!secret) {
      display.setGravity(21);
      display.setAutoSizeTextTypeUniformWithConfiguration(14, 64, 2, 2);
    }
    root.addView(display, new LinearLayout.LayoutParams(-1, 0, 1.2f));
    String[] letters = {"", "", "ABC", "DEF", "GHI", "JKL", "MNO", "PQRS", "TUV", "WXYZ"};
    for (String line :
        secret
            ? new String[] {"1 2 3", "4 5 6", "7 8 9", "⌫ 0 ="}
            : new String[] {"AC ± % ÷", "1 2 3 ×", "4 5 6 −", "7 8 9 +", ", 0 ⌫ ="}) {
      LinearLayout row = box(false);
      root.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
      for (String key : line.split(" ")) {
        boolean num = key.matches("[0-9]"), eq = key.equals("=");
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout disk = box(true);
        GradientDrawable glass =
            new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                eq
                    ? new int[] {0xffe1ffff, 0xff81e2ef, 0xffb3a6ff}
                    : num
                        ? new int[] {0x55ffffff, 0x0cffffff, 0x28c4efff}
                        : new int[] {0x778decff, 0x274ea5d5, 0x479c98fd});
        glass.setShape(GradientDrawable.OVAL);
        glass.setStroke(dp(1), 0xaff0ffff);
        disk.setBackground(
            new RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x80ffffff), glass, null));
        TextView n = label(key, 30, eq ? bg : white);
        n.setTypeface(Typeface.create("sans-serif-light", 0));
        n.setIncludeFontPadding(false);
        disk.addView(n);
        String sub = num ? letters[Integer.parseInt(key)] : "";
        if (!sub.isEmpty()) {
          TextView t = label(sub, 9, white);
          t.setLetterSpacing(.16f);
          t.setIncludeFontPadding(false);
          disk.addView(t);
        }
        disk.setContentDescription(key);
        disk.setOnClickListener(v -> press(key));
        wrap.addView(disk, new FrameLayout.LayoutParams(1, 1, 17));
        wrap.addOnLayoutChangeListener(
            (v, l, t, r, b, ol, ot, or, ob) -> {
              int s = Math.min(dp(secret ? 94 : 84), Math.min(r - l, b - t) - dp(7));
              if (s < 1) return;
              n.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, s * .41f);
              if (disk.getLayoutParams().width != s)
                disk.post(() -> disk.setLayoutParams(new FrameLayout.LayoutParams(s, s, 17)));
            });
        row.addView(wrap, new LinearLayout.LayoutParams(0, -1, 1));
      }
    }
    root.addView(
        button(
            setup ? "Limpar" : secret ? "Voltar à calculadora" : "Entrar com PIN",
            15,
            0,
            white,
            () -> {
              if (!busy) keyboard(setup || !secret);
            }),
        -1,
        dp(48));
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
                        if (create) toast("Para voltar, toque em Entrar com PIN");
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

  void screen(String name, boolean pick) {
    closeWeb();
    folder = name;
    picking = pick;
    query = "";
    root.removeAllViews();
    folders = new TreeSet<>(p.getStringSet("folders", Collections.emptySet()));
    LinearLayout top = box(false);
    root.addView(top, -1, dp(58));
    boolean main = name.isEmpty() && !pick;
    TextView h = label(pick ? "Loja interna" : main ? "Meu espaço" : name, 23, white);
    h.setGravity(19);
    h.setSingleLine();
    top.addView(h, new LinearLayout.LayoutParams(0, -1, 1));
    top.addView(
        button(
            main ? "Bloquear" : "Voltar",
            14,
            panel,
            mint,
            () -> {
              if (main) calc();
              else home(pick ? name : "");
            }),
        dp(96),
        dp(42));
    EditText search = new EditText(this);
    search.setSingleLine();
    search.setHint("Pesquisar apps");
    search.setHintTextColor(dim);
    search.setTextColor(white);
    search.setBackground(shape(panel, 24));
    search.setPadding(dp(18), 0, dp(12), 0);
    root.addView(search, -1, dp(48));
    LinearLayout bar = box(false);
    root.addView(bar, -1, dp(60));
    if (!pick) {
      cell(bar, button("Loja", 15, mint, bg, () -> screen(name, true)), -1);
      cell(
          bar,
          button(
              main ? "+ Pasta" : "Excluir pasta",
              14,
              panel,
              white,
              () -> {
                if (main) newFolder();
                else deleteFolder();
              }),
          -1);
    } else cell(bar, label("Miniapps offline e kit Android de teste", 14, dim), -1);
    ScrollView scroll = new ScrollView(this);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    grid = new GridLayout(this);
    grid.setColumnCount(2);
    scroll.addView(grid, -1, -2);
    if (main) {
      root.addView(label("Segure um miniapp instalado para organizá-lo", 13, dim), -1, dp(32));
    }
    search.addTextChangedListener(
        new TextWatcher() {
          public void onTextChanged(CharSequence s, int a, int b, int c) {
            query = s.toString().trim().toLowerCase();
            render();
          }

          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void afterTextChanged(Editable e) {}
        });
    render();
  }

  void tile(View t, int columns) {
    GridLayout.LayoutParams lp =
        new GridLayout.LayoutParams(
            GridLayout.spec(GridLayout.UNDEFINED),
            GridLayout.spec(GridLayout.UNDEFINED, columns, (float) columns));
    lp.width = 0;
    lp.height = dp(108);
    lp.setMargins(3, 6, 3, 6);
    grid.addView(t, lp);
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
      WebSettings cfg = w.getSettings();
      cfg.setAllowFileAccess(false);
      cfg.setAllowContentAccess(false);
      cfg.setDomStorageEnabled(true);
      cfg.setJavaScriptEnabled(true);
      cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
      w.setBackgroundColor(bg);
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

  void render() {
    grid.removeAllViews();
    if (picking && "android x86 foco lista apk".contains(query))
      tile(
          button(
              "Android x86   •   Foco + Lista\nAbrir kit de teste",
              16,
              panel,
              mint,
              () -> feature("vm", "Android x86")),
          2);
    if (!picking && folder.isEmpty()) {
      for (String[] app :
          new String[][] {
            {"msgr", "Msgr", "✉", "Conversas"},
            {"ask", "Ask Me", "✦", "Pesquisa e IA"},
            {"vm", "Android x86", "▣", "Experimental"}
          }) {
        if (!app[1].toLowerCase().contains(query)) continue;
        LinearLayout item = box(true);
        item.setBackground(shape(panel, 22));
        item.addView(label(app[2], 24, mint));
        item.addView(label(app[1], 17, white));
        item.addView(label(app[3], 13, dim));
        item.setOnClickListener(v -> feature(app[0], app[1]));
        tile(item, 1);
      }
      if (query.isEmpty())
        tile(button("＋ Loja interna", 16, panel, mint, () -> screen("", true)), 1);
    }

    if (!picking && folder.isEmpty())
      for (String f : folders)
        if (f.toLowerCase().contains(query)) {
          TextView t = button("📁\n" + f, 16, panel, mint, () -> home(f));
          t.setMaxLines(3);
          tile(t, 1);
        }
    for (int i = 0; i < ids.length; i++) {
      String id = ids[i], name = names[i], loc = p.getString("mini/" + id, "");
      boolean installed = getFileStreamPath(id).isFile();
      if (!name.toLowerCase().contains(query)
          || (!picking
              && (!installed || (!loc.equals(folder) && !(folder.isEmpty() && !query.isEmpty())))))
        continue;
      LinearLayout card = box(true);
      card.setBackground(shape(panel, 22));
      card.addView(label(symbols[i], 24, mint));
      card.addView(label(name, 17, white));
      card.addView(
          label(
              loading.contains(id) ? "Instalando…" : installed ? "Abrir" : "↓  Instalar",
              14,
              mint));
      card.setOnClickListener(
          v -> {
            if (loading.contains(id)) return;
            if (installed) launch(id, name);
            else install(id, folder);
          });
      if (installed)
        card.setOnLongClickListener(
            v -> {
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
                                              WebStorage.getInstance().deleteOrigin(origin(id));
                                              p.edit()
                                                  .putString(
                                                      "instance_" + id,
                                                      UUID.randomUUID().toString())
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
              return true;
            });
      tile(card, 1);
    }
    if (grid.getChildCount() == 0) {
      if (query.isEmpty() && !picking)
        tile(
            button(
                "Abra a Loja para instalar jogos\n e ferramentas neste espaço",
                16,
                panel,
                mint,
                () -> screen(folder, true)),
            2);
      else tile(label("Nenhum resultado", 16, dim), 2);
    } else if (grid.getChildCount() % 2 != 0) tile(new View(this), 1);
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
      if (!Arrays.equals(data, bundled(id))) throw new IOException();
      WebView w = new WebView(this);
      web = w;
      root.removeAllViews();
      LinearLayout bar = box(false);
      cell(bar, button("‹ Voltar", 15, panel, mint, () -> screen(folder, picking)), 44);
      cell(bar, label(name, 14, white), 44);
      cell(bar, button("Bloquear", 14, panel, mint, this::calc), 44);
      root.addView(bar, -1, dp(56));
      root.addView(w, new LinearLayout.LayoutParams(-1, 0, 1));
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
          origin(id) + "/", new String(data, "UTF-8"), "text/html", "UTF-8", null);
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

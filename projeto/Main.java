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
import android.widget.*;
import java.math.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

public class Main extends Activity {
  final int bg = 0xff101619,
      panel = 0xff222b30,
      mint = 0xff99f4c5,
      dim = 0xffadbec3,
      white = 0xfff4faf9;
  SharedPreferences p;
  LinearLayout root;
  TextView display, hint, title;
  String entry = "", first = "", op = "", folder = "", query = "";
  boolean unlocked, done, setup, picking, busy;
  BigDecimal left;
  LauncherApps launcher;
  Map<String, LauncherActivityInfo> apps = new LinkedHashMap<>();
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
    launcher = getSystemService(LauncherApps.class);
    root = box(true);
    root.setBackgroundColor(bg);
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
      if (picking || !folder.isEmpty() || !query.isEmpty()) home("");
      else calc();
    } else super.onBackPressed();
  }

  void calc() {
    unlocked = false;
    if (dialog != null) dialog.dismiss();
    apps.clear();
    setup = !p.contains("hash");
    first = "";
    reset();
    root.removeAllViews();
    title = label(setup ? "Crie seu PIN" : "Calculadora", 20, mint);
    title.setGravity(19);
    root.addView(title, -1, dp(44));
    hint = label(setup ? "Escolha 4 a 8 números e toque em =" : "", 16, dim);
    hint.setGravity(21);
    root.addView(hint, -1, dp(44));
    display = label("0", 64, white);
    display.setGravity(21);
    display.setSingleLine();
    display.setAutoSizeTextTypeUniformWithConfiguration(14, 64, 2, 2);
    root.addView(display, new LinearLayout.LayoutParams(-1, 0, 1.45f));
    for (String line : new String[] {"AC ± % ÷", "7 8 9 ×", "4 5 6 −", "1 2 3 +", "0 , ⌫ ="}) {
      LinearLayout row = box(false);
      root.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
      for (String k : line.split(" ")) {
        boolean eq = k.equals("="), special = "÷×−+".contains(k);
        TextView t =
            button(
                k,
                k.equals("AC") ? 21 : 28,
                eq ? mint : special ? 0xff22453f : panel,
                eq ? bg : special || line.startsWith("AC") ? mint : white,
                () -> press(k));
        if (setup && !k.matches("[0-9]|AC|⌫|=")) t.setAlpha(.28f);
        cell(row, t, -1);
      }
    }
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
        if (!setup) hint.setText("");
      } else if (k.equals("⌫")) {
        if (!entry.isEmpty()) entry = entry.substring(0, entry.length() - 1);
        done = false;
        if (entry.equals("-")) entry = "";
      } else if (k.matches("[0-9]")) {
        if (done) {
          reset();
          hint.setText("");
        }
        if (entry.length() < (setup ? 8 : 16)) entry += k;
      } else if (setup) {
        if (!k.equals("=")) return;
        if (entry.length() < 4) {
          toast("Use de 4 a 8 números");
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
      display.setText(
          entry.isEmpty()
              ? "0"
              : setup ? "••••••••".substring(0, entry.length()) : entry.replace('.', ','));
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
                        if (create) toast("Para voltar, digite o PIN na calculadora e toque em =");
                      } else {
                        int f = p.getInt("fails", 0) + 1;
                        p.edit()
                            .putInt("fails", f)
                            .putLong("until", f % 5 == 0 ? System.currentTimeMillis() + 30000 : 0)
                            .apply();
                        display.setText(pin);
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
    folder = name;
    picking = pick;
    query = "";
    root.removeAllViews();
    apps.clear();
    folders = new TreeSet<>(p.getStringSet("folders", Collections.emptySet()));
    List<LauncherActivityInfo> list = new ArrayList<>();
    for (UserHandle u : launcher.getProfiles())
      try {
        list.addAll(launcher.getActivityList(null, u));
      } catch (SecurityException ignored) {
      }
    Collections.sort(
        list, (a, b) -> a.getLabel().toString().compareToIgnoreCase(b.getLabel().toString()));
    for (LauncherActivityInfo a : list)
      if (!a.getComponentName().getPackageName().equals(getPackageName()))
        apps.put(
            getSystemService(UserManager.class).getSerialNumberForUser(a.getUser())
                + "/"
                + a.getComponentName().flattenToString(),
            a);
    LinearLayout top = box(false);
    root.addView(top, -1, dp(58));
    boolean main = name.isEmpty() && !pick;
    TextView h = label(pick ? "Adicionar apps" : main ? "Meu espaço" : name, 23, white);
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
      cell(bar, button("+ Apps", 15, mint, bg, () -> screen(name, true)), -1);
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
      if (main) cell(bar, button("Perfis", 15, panel, mint, this::profiles), -1);
    } else cell(bar, label("Toque para adicionar ou remover", 14, dim), -1);
    ScrollView scroll = new ScrollView(this);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    grid = new GridLayout(this);
    grid.setColumnCount(4);
    scroll.addView(grid, -1, -2);
    if (main) {
      root.addView(label("Segure um app para mover ou remover", 13, dim), -1, dp(32));
      LinearLayout dock = box(false);
      root.addView(dock, -1, dp(64));
      cell(dock, button("Chrome", 16, panel, mint, () -> open("com.android.chrome")), -1);
      cell(dock, button("Play Store", 16, panel, mint, () -> open("com.android.vending")), -1);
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

  void render() {
    grid.removeAllViews();
    if (!picking && folder.isEmpty())
      for (String f : folders)
        if (f.toLowerCase().contains(query)) {
          TextView t = button("📁\n" + f, 16, panel, mint, () -> home(f));
          t.setMaxLines(3);
          tile(t, 1);
        }
    for (String id : apps.keySet()) {
      LauncherActivityInfo a = apps.get(id);
      String name = a.getLabel().toString();
      String loc = p.getString(id, null);
      if (!name.toLowerCase().contains(query)
          || (!picking
              && (loc == null || (!folder.equals(loc) && !(folder.isEmpty() && !query.isEmpty())))))
        continue;
      boolean selected = picking && folder.equals(loc);
      LinearLayout item = box(true);
      item.setBackground(shape(selected ? 0xff21453a : bg, 18));
      ImageView icon = new ImageView(this);
      icon.setImageDrawable(a.getBadgedIcon(0));
      item.addView(icon, dp(46), dp(46));
      TextView caption = label((selected ? "✓ " : "") + name, 13, white);
      caption.setMaxLines(2);
      caption.setEllipsize(TextUtils.TruncateAt.END);
      item.addView(caption, -1, dp(42));
      item.setOnClickListener(
          v -> {
            if (picking) {
              move(id, selected ? null : folder);
              render();
            } else
              try {
                launcher.startMainActivity(a.getComponentName(), a.getUser(), null, null);
                calc();
              } catch (Exception e) {
                toast("Ative o perfil ou verifique se o app está disponível");
              }
          });
      if (!picking)
        item.setOnLongClickListener(
            v -> {
              ArrayList<String> opts = new ArrayList<>();
              opts.add("Remover atalho");
              opts.add("Tela inicial");
              opts.addAll(folders);
              dialog =
                  new AlertDialog.Builder(this)
                      .setTitle(name)
                      .setItems(
                          opts.toArray(new String[0]),
                          (d, i) -> {
                            move(id, i == 0 ? null : i == 1 ? "" : opts.get(i));
                            render();
                          })
                      .show();
              return true;
            });
      tile(item, 1);
    }
    if (grid.getChildCount() > 0) {
      while (grid.getChildCount() % 4 != 0) tile(new View(this), 1);
    } else
      tile(
          label(
              query.isEmpty() && !picking
                  ? "Toque em + Apps para escolher\nseus primeiros atalhos."
                  : "Nenhum app encontrado",
              16,
              dim),
          4);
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

  void open(String pkg) {
    String url = pkg.endsWith("chrome") ? "details?id=com.android.chrome" : "search?q=apps&c=apps";
    Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
    if (i == null)
      i =
          new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://" + url))
              .setPackage("com.android.vending");
    try {
      startActivity(i);
      calc();
    } catch (Exception e) {
      try {
        startActivity(
            new Intent(
                Intent.ACTION_VIEW,
                android.net.Uri.parse("https://play.google.com/store/apps/" + url)));
        calc();
      } catch (Exception ex) {
        toast("Instale a Play Store ou um navegador neste perfil");
      }
    }
  }

  void profiles() {
    DevicePolicyManager d = getSystemService(DevicePolicyManager.class);
    String action = DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE;
    AlertDialog.Builder b =
        new AlertDialog.Builder(this)
            .setTitle("Instalações separadas")
            .setNegativeButton("Fechar", null);
    if (getSystemService(UserManager.class).isManagedProfile())
      b.setMessage(
          "Você está no perfil de trabalho. Use a Play Store daqui para instalar apps com dados"
              + " separados. Configure o bloqueio do perfil nos ajustes do Android.");
    else {
      b.setMessage(
          "Os atalhos do perfil pessoal continuam acessíveis fora da calculadora.\n\n"
              + "Para ter cópias independentes, crie um perfil de trabalho. A Calculadora será a"
              + " administradora desse perfil. Abra a Calculadora com a maleta, crie outro PIN e"
              + " reinstale seus apps pela Play Store de lá, se disponível.\n\n"
              + "O PIN protege apenas esta tela. Configure também o bloqueio do perfil no Android."
              + " Remover o perfil apaga os dados dele.\n\n"
              + (d.isProvisioningAllowed(action)
                  ? "O Android pedirá sua confirmação."
                  : "Criação indisponível. Verifique se já existe um perfil de trabalho."));
      if (d.isProvisioningAllowed(action))
        b.setPositiveButton(
            "Configurar",
            (x, y) -> {
              try {
                startActivityForResult(
                    new Intent(action)
                        .putExtra(
                            DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                            new ComponentName(this, Admin.class)),
                    42);
                calc();
              } catch (Exception e) {
                toast("Não foi possível iniciar a configuração");
              }
            });
    }
    dialog = b.show();
  }
}

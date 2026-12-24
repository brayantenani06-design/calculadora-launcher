package br.lume.guest;

import android.app.*;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.widget.*;

public class Main extends Activity {
  LinearLayout root;
  Handler timer = new Handler();
  long end;
  TextView clock;

  TextView add(String s, int size) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(Color.WHITE);
    t.setGravity(17);
    t.setPadding(10, 16, 10, 16);
    root.addView(t, -1, -2);
    return t;
  }

  void action(String s, Runnable r) {
    TextView t = add(s, 18);
    t.setBackgroundColor(0xff215a68);
    t.setOnClickListener(v -> r.run());
  }

  void tick() {
    long remaining = Math.max(0, (end - SystemClock.elapsedRealtime() + 999) / 1000);
    clock.setText(String.format("%02d:%02d", remaining / 60, remaining % 60));
    if (remaining > 0) timer.postDelayed(this::tick, 500);
  }

  protected void onDestroy() {
    timer.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    root = new LinearLayout(this);
    root.setOrientation(1);
    root.setBackgroundColor(0xff19253a);
    root.setPadding(28, 20, 28, 20);
    setContentView(root);
    if (getPackageName().endsWith("foco")) {
      add("Foco", 28);
      clock = add("25:00", 54);
      for (int minutes : new int[] {5, 15, 25}) {
        action(
            "Iniciar " + minutes + " minutos",
            () -> {
              timer.removeCallbacksAndMessages(null);
              end = SystemClock.elapsedRealtime() + minutes * 60000;
              tick();
            });
        add("", 1);
      }
      action(
          "Parar",
          () -> {
            end = 0;
            tick();
          });
    } else {
      add("Minha lista", 28);
      EditText input = new EditText(this);
      input.setHint("Nova tarefa");
      input.setTextColor(Color.WHITE);
      root.addView(input, -1, -2);
      LinearLayout items = new LinearLayout(this);
      items.setOrientation(1);
      action(
          "Adicionar",
          () -> {
            String s = input.getText().toString().trim();
            if (s.isEmpty()) return;
            CheckBox item = new CheckBox(this);
            item.setText(s);
            item.setTextColor(Color.WHITE);
            item.setOnLongClickListener(
                v -> {
                  items.removeView(item);
                  return true;
                });
            items.addView(item);
            input.setText("");
          });
      add("Segure uma tarefa para excluir", 14);
      ScrollView sc = new ScrollView(this);
      sc.addView(items);
      root.addView(sc, -1, -1);
    }
  }
}

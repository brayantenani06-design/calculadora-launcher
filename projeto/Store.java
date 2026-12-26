package br.lume.calc;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import org.json.*;

final class Store {
  static final String BASE =
      "https://raw.githubusercontent.com/brayantenani06-design/calculadora-launcher/main/loja/";

  static final class App {
    final String id, title, group, icon, desc, sha;
    final int v, size;

    App(JSONObject row) throws Exception {
      id = row.getString("id");
      title = row.getString("title");
      group = row.getString("group");
      icon = row.getString("icon");
      desc = row.getString("desc");
      sha = row.getString("sha");
      size = row.getInt("size");
      v = row.getInt("v");
      if (!id.matches("[a-z][a-z0-9]{1,25}")
          || Arrays.asList(
                  "vm",
                  "ask",
                  "msgr",
                  "glass",
                  "pares",
                  "pulso",
                  "notas",
                  "luz",
                  "constructor",
                  "prototype",
                  "shop",
                  "search",
                  "lock",
                  "folder",
                  "add")
              .contains(id)
          || v < 1
          || size < 1
          || size > 262144
          || !sha.matches("[0-9a-f]{64}")) throw new IOException();
    }

    void check(byte[] data) throws Exception {
      if (data.length != size || !sha.equals(hash(data))) throw new IOException("Invalid download");
    }
  }

  static String hash(byte[] data) throws Exception {
    StringBuilder b = new StringBuilder();
    for (byte value : MessageDigest.getInstance("SHA-256").digest(data))
      b.append(String.format(Locale.ROOT, "%02x", value & 255));
    return b.toString();
  }

  final LinkedHashMap<String, App> items = new LinkedHashMap<>();
  final int revision;

  Store(byte[] bytes, byte[] key) throws Exception {
    String[] parts = new String(bytes, StandardCharsets.UTF_8).split("\n", 2);
    Signature sig = Signature.getInstance("SHA256withRSA");
    sig.initVerify(KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(key)));
    sig.update(parts[1].getBytes(StandardCharsets.UTF_8));
    if (!sig.verify(Base64.getDecoder().decode(parts[0]))) throw new SignatureException();
    JSONObject doc = new JSONObject(parts[1]);
    revision = doc.getInt("revision");
    JSONArray list = doc.getJSONArray("apps");
    if (list.length() > 150) throw new IOException();
    for (int i = 0; i < list.length(); i++) {
      App a = new App(list.getJSONObject(i));
      if (items.put(a.id, a) != null) throw new IOException();
    }
  }

  boolean successor(Store previous) {
    if (revision <= previous.revision) return false;
    for (App old : previous.items.values()) {
      App next = items.get(old.id);
      if (next == null || next.v < old.v || next.v == old.v && !next.sha.equals(old.sha))
        return false;
    }
    return true;
  }

  static byte[] fetch(String file) throws Exception {
    HttpURLConnection c = (HttpURLConnection) new URL(BASE + file).openConnection();
    c.setInstanceFollowRedirects(false);
    c.setConnectTimeout(9000);
    c.setReadTimeout(15000);
    c.setUseCaches(false);
    try {
      if (c.getResponseCode() != 200) throw new IOException();
      try (InputStream in = c.getInputStream();
          ByteArrayOutputStream b = new ByteArrayOutputStream()) {
        byte[] block = new byte[8192];
        int n;
        while ((n = in.read(block)) != -1) {
          if (b.size() + n > 262144) throw new IOException();
          b.write(block, 0, n);
        }
        return b.toByteArray();
      }
    } finally {
      c.disconnect();
    }
  }

  static void replace(File target, byte[] data) throws IOException {
    File tmp = File.createTempFile("store", ".tmp", target.getParentFile());
    try {
      try (FileOutputStream out = new FileOutputStream(tmp)) {
        out.write(data);
        out.getFD().sync();
      }
      if (!tmp.renameTo(target)) throw new IOException();
    } finally {
      if (tmp.exists()) tmp.delete();
    }
  }
}

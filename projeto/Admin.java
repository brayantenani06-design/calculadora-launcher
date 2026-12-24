package br.lume.calc;

import android.app.admin.*;
import android.content.*;

public class Admin extends DeviceAdminReceiver {
  static void enable(Context c) {
    DevicePolicyManager d = c.getSystemService(DevicePolicyManager.class);
    ComponentName n = new ComponentName(c, Admin.class);
    if (!d.isProfileOwnerApp(c.getPackageName())) return;
    try {
      d.enableSystemApp(n, "com.android.vending");
    } catch (Exception ignored) {
    }
    try {
      d.setProfileName(n, "Meu espaço");
      d.setProfileEnabled(n);
    } catch (Exception ignored) {
    }
  }

  public void onProfileProvisioningComplete(Context c, Intent i) {
    enable(c);
  }
}

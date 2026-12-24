package br.lume.calc;

import android.app.admin.DevicePolicyManager;
import android.content.Intent;

public class Setup extends android.app.Activity {
  protected void onCreate(android.os.Bundle b) {
    super.onCreate(b);
    Intent r = new Intent();
    if (DevicePolicyManager.ACTION_GET_PROVISIONING_MODE.equals(getIntent().getAction()))
      r.putExtra(
          DevicePolicyManager.EXTRA_PROVISIONING_MODE,
          DevicePolicyManager.PROVISIONING_MODE_MANAGED_PROFILE);
    else Admin.enable(this);
    setResult(RESULT_OK, r);
    finish();
  }
}

package com.resilient.oneuicompanion.shizuku;

interface IPrivilegedBridge {
    int getUid();
    boolean setWifiEnabled(boolean enabled);
    boolean setMobileDataEnabled(boolean enabled);
    boolean setBluetoothEnabled(boolean enabled);
    boolean setAirplaneModeEnabled(boolean enabled);
    boolean setDarkModeEnabled(boolean enabled);
    boolean setAnimationScale(float scale);
    boolean setStatusBarIconBlacklist(String blacklistCsv);
    boolean captureScreenToPath(String outputPath);
    boolean lockScreenNow();
    void destroy();
}

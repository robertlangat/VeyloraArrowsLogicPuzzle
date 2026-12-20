# Arrovexa R8 rules.
# Room entities/DAOs, Hilt and Compose ship their own consumer rules.

# Keep enum names: game modes and difficulties are persisted by name.
-keepclassmembers enum com.mobitech.arrovexa.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Google Mobile Ads / UMP ship consumer rules; silence optional-dependency warnings.
-dontwarn com.google.android.gms.**

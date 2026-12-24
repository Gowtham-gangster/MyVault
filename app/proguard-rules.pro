# MyVault ProGuard / R8 Rules (hardened)
# Goal: keep only what Android, Room and enum persistence need, and obfuscate everything else,
# including the security package (encryption, PIN and session code).

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# ---- Obfuscation hardening ----
# Move every class into one flat package with short names, so the original structure is not visible.
-repackageclasses 'a'
-allowaccessmodification
-overloadaggressively
# Do not ship source file names or line numbers (no SourceFile / LineNumberTable attributes are kept).

# ---- Room ----
# Room loads the generated VaultDatabase_Impl by name, so the database class itself must be kept.
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# ---- Enums persisted by name ----
# DocumentType is stored in the database by its constant name, so constants must not be renamed.
-keepclassmembers enum com.myvault.personal.domain.model.** { *; }

# ---- Libraries / platform ----
-keep class androidx.biometric.** { *; }
-keep class androidx.core.content.FileProvider { *; }

# ---- Strip logging in release builds ----
# Removes every Log call (verbose, debug, info, warning, error) so no internal details reach logcat.
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

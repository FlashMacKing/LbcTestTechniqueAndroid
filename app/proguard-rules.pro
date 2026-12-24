# The libraries bring their own rules, so only the needs of the app are here.

# Keeps line numbers, so that a crash report can be translated back with the mapping file.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Removes debug logs, such as the selected track. Warnings and errors stay.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

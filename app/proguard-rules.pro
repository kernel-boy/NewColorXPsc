# LibXposed API 102 entry point. These rules mirror the official API guidance:
# the entry class is listed in META-INF/xposed/java_init.list and must retain its
# public constructor after shrinking.
-dontwarn io.github.libxposed.annotation.**
-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}

# Manifest-declared provider, opened by system processes through reflection.
-keep public class com.oneplus.newcolorxpsc.system.AodMediaProvider {
    public <init>();
}

# SPDX-License-Identifier: GPL-3.0-or-later
# JNI resolves org.drinkless.tdlib classes and native methods by name.

-keep class org.drinkless.tdlib.** { *; }
-keepclassmembers class org.drinkless.tdlib.** {
    native <methods>;
}
-keepclasseswithmembernames,includedescriptorclasses class org.drinkless.tdlib.** {
    native <methods>;
}
-dontwarn org.drinkless.tdlib.**

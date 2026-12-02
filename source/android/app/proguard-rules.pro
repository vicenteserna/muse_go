# SPDX-License-Identifier: GPL-3.0-only
# MuseScore Android - ProGuard / R8 保留规则
#
# 适用于 release 构建启用 minify 后的混淆保护。当前 build.gradle.kts 中
# isMinifyEnabled = false,本文件作为未来启用混淆时的预留配置。
#
# 启用方式:在 build.gradle.kts 中:
#   release {
#       isMinifyEnabled = true
#       proguardFiles(
#           getDefaultProguardFile("proguard-android-optimize.txt"),
#           "proguard-rules.pro",
#       )
#   }
#
# 核心保留:JNI 反射调用 native 方法的类不能被混淆/重命名,否则
# System.loadLibrary 后 JNI 符号(Java_org_musescore_android_EngravingBridge_*)
# 无法找到对应的 Java/Kotlin 类。

# =============================================================================
# JNI 桥接类(必须保留:外部 native 库反射调用)
# =============================================================================
-keep class org.musescore.android.EngravingBridge { *; }
-keep class org.musescore.android.EngravingBridge$ScoreHandle { *; }
-keep class org.musescore.android.EngravingBridge$PartInfo { *; }
-keepclassmembers class org.musescore.android.EngravingBridge {
    public <methods>;
}

# AudioBridge(接入 FluidSynth 后含 external 方法,需保留)
-keep class org.musescore.android.AudioBridge { *; }

# JNI_OnLoad 与 external 方法签名必须保留
-keepclasseswithmembernames class * {
    native <methods>;
}

# =============================================================================
# Application / Activity / Service(被 AndroidManifest 引用,不可混淆)
# =============================================================================
-keep class org.musescore.android.MuseScoreApplication { *; }
-keep class org.musescore.android.MainActivity { *; }
-keep class org.musescore.android.MsczSaverService { *; }
-keep class org.musescore.android.MsczSaverService$Companion { *; }

# =============================================================================
# PPI / DeviceClassifier(被 Application 反射调用)
# =============================================================================
-keep class org.musescore.android.ppi.** { *; }
-keep class org.musescore.android.DeviceProfile { *; }
-keep class org.musescore.android.DeviceClassifier { *; }

# =============================================================================
# ViewModel(被 lifecycle-viewmodel-compose 反射创建)
# =============================================================================
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keep class org.musescore.android.ui.score.ScoreViewModel { *; }

# =============================================================================
# Compose 运行时(Material 3 / Foundation / UI 内部反射)
# R8 默认通过 androidx.compose.compiler 插入的规则自动处理,
# 但部分自定义 Composable 在反射场景下需要显式保留。
# =============================================================================
-keep class androidx.compose.runtime.** { *; }
-keepclassmembers class androidx.compose.runtime.** {
    public <methods>;
}

# =============================================================================
# Kotlin Metadata(反射读取 @Metadata)
# =============================================================================
-keep class kotlin.Metadata { *; }
-keep class kotlin.reflect.** { *; }
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}

# =============================================================================
# Coroutines(StateFlow / MutableStateFlow 内部状态机)
# =============================================================================
-keep class kotlinx.coroutines.android.AndroidExceptionPreHandler { *; }
-keep class kotlinx.coroutines.android.AndroidDispatcherFactory { *; }
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# =============================================================================
# Compose Theme 动态取色(Android 12+ Material You 反射调用)
# =============================================================================
-keep class androidx.compose.material3.dynamic* { *; }
-keep class android.app.SystemColors$Connection { *; }

# =============================================================================
# 数据类(用于 Parcelable / JSON 序列化的字段)
# =============================================================================
-keep class org.musescore.android.ui.home.RecentFile { *; }
-keep class org.musescore.android.ui.components.ExportOptions { *; }
-keep class org.musescore.android.ui.components.ExportFormat { *; }
-keep class org.musescore.android.ui.components.ExportRange { *; }
-keep class org.musescore.android.ui.settings.ThemeMode { *; }

# =============================================================================
# 通用规则:任何含 native 方法的类与其 external 方法
# =============================================================================
-keep,includedescriptorclasses class * {
    native <methods>;
}

# 不警告未解析的引用(stub 模式下部分 native 类未在 release 阶段链接)
-dontwarn org.musescore.android.**

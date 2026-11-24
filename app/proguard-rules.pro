# ЛР7. Правила R8 для release-збірки (isMinifyEnabled = true).
# Більшість бібліотек (Retrofit, OkHttp, Room, Hilt, Firebase, Compose) мають власні вбудовані правила,
# тут — лише те, що наш код робить через рефлексію.

# Gson перетворює ці класи на JSON / з JSON через рефлексію: імена полів мають лишитися як є,
# інакше в Firebase замість "value" полетить "a".
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod
-keep class com.lab.vibrationanalyzer.domain.model.** { <fields>; <init>(...); }
-keep class com.lab.vibrationanalyzer.data.remote.** { <fields>; <init>(...); }

# Retrofit + suspend-функції (рекомендація Retrofit для R8 full mode)
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# TensorFlow Lite: нативна частина звертається до Java-класів за іменами
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.lite.**

# Необов'язкові залежності OkHttp
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# У release прибираємо виклики android.util.Log, якщо десь лишилися поза AppLog
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

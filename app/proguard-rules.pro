# Retrofit, OkHttp and kotlinx.serialization ship their own consumer rules.
-keep class * extends androidx.room.RoomDatabase { *; }
-keepclassmembers class app.anibasic.android.data.remote.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
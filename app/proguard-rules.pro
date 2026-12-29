# Preserve diagnostics and JNI entry points.
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod
-keep class lol.stripes.groot.Native { *; }
-keep class lol.stripes.groot.** { *; }

# classes2.dex (exact groot WADB bytecode) links against kotlin-stdlib at runtime.
-keep class kotlin.** { *; }
-keep class com.trinadhthatakula.wadb.** { *; }

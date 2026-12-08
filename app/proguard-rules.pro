# Personal Vault R8 / ProGuard 规则
# 原则：只保留「必须靠名字工作」的东西，其余全部交给 R8 混淆。
#
# 注意与加壳工具的配合：XopProtector 靠 applicationId 包前缀识别业务类，
# 再把整类描述符从明文 DEX 中剥离、加密进 assets/protector 载荷。
# 若 R8 把类抹平到根包，工具就认不出业务代码（实测 business=21），
# 加固会退化成只加壳不加密。因此这里保留自有包的类名：
# 它们在静态分析阶段本就会被剥离加密，留名不构成实际泄露。
-keep class com.personalvault.vault.** { *; }

# ---------- 必须保留：靠字段名/类名做 JSON 序列化的数据模型 ----------
# 已落盘的 vault.enc 内部 JSON 用字段名作为 key，改名会导致老数据无法解密读取。
-keepclassmembers class com.personalvault.vault.data.model.** { *; }
-keepclassmembers class com.personalvault.vault.data.VaultMeta { *; }
-keepclassmembers class com.personalvault.vault.i18n.LanguagePackJson { *; }
-keepclassmembers class com.personalvault.vault.i18n.LanguageMeta { *; }

# kotlinx.serialization 生成的序列化器（按名字反射查找）
-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.personalvault.vault.**$$serializer { *; }
-keepclassmembers class com.personalvault.vault.** { *** Companion; }
-keepclasseswithmembers class com.personalvault.vault.** { kotlinx.serialization.KSerializer serializer(...); }

# ---------- 必须保留：清单/系统按名字实例化 ----------
-keep class com.personalvault.vault.MainActivity
-keep class androidx.core.content.FileProvider
-dontwarn androidx.core.content.FileProvider

# ---------- 加固壳（XopProtector）注入的类，打包阶段在 R8 之后，此处仅防御性保留 ----------
-keep class com.yqsh.protector.** { *; }

# ---------- 三方库自身已带 consumer rules，这里只压掉缺引用告警 ----------
-dontwarn com.google.mlkit.**
-dontwarn androidx.camera.**
-dontwarn io.github.suqi8.coui.**
-dontwarn org.jetbrains.annotations.**
-dontwarn java.lang.invoke.StringConcatFactory

# ---------- 主动收紧 ----------
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable

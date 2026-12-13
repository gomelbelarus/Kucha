# R8: сжатие, оптимизация и обфускация релизной сборки «Бурт».
# Приложение не использует рефлексию; компоненты из манифеста (Activity, TileService,
# BroadcastReceiver) R8 сохраняет автоматически.
# Расшифровка имён в отчётах о сбоях — по mapping.txt, приложенному к каждому релизу на GitHub.

# Номера строк и имена исходных файлов НЕ сохраняются (атрибуты SourceFile/LineNumberTable вырезаются)
-renamesourcefileattribute ''

# Все классы приложения и библиотек — в один безымянный пакет (меньше DEX, сложнее разбирать)
-repackageclasses ''
-allowaccessmodification

# Агрессивная перегрузка: разные методы и поля получают одинаковые короткие имена
-overloadaggressively

# Имена из похожих символов I, l, 1 — код труднее читать после декомпиляции
-obfuscationdictionary obfuscation-dictionary.txt
-classobfuscationdictionary obfuscation-dictionary.txt
-packageobfuscationdictionary obfuscation-dictionary.txt

# Убрать проверки Kotlin на null для параметров Java-вызовов (только служебные проверки компилятора)
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    public static void checkParameterIsNotNull(java.lang.Object, java.lang.String);
    public static void checkNotNullParameter(java.lang.Object, java.lang.String);
    public static void checkExpressionValueIsNotNull(java.lang.Object, java.lang.String);
    public static void checkNotNullExpressionValue(java.lang.Object, java.lang.String);
    public static void checkReturnedValueIsNotNull(java.lang.Object, java.lang.String);
    public static void checkFieldIsNotNull(java.lang.Object, java.lang.String);
}

# Убрать отладочные логи из релиза
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

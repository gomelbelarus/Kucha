# R8: сжатие, оптимизация и обфускация релизной сборки «Бурт».
# Приложение не использует рефлексию; компоненты из манифеста (Activity, TileService,
# BroadcastReceiver) R8 сохраняет автоматически.

# Читаемые стектрейсы: номера строк сохраняются, имя исходника скрыто.
# Расшифровка — по mapping.txt, приложенному к каждому релизу на GitHub.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Все классы приложения — в один безымянный пакет (меньше DEX, сложнее разбирать)
-repackageclasses ''
-allowaccessmodification

# Убрать отладочные логи из релиза
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

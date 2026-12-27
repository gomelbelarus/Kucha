#!/usr/bin/env bash
# Снимает актуальные скриншоты «Бурта» в эмуляторе (запускается из .github/workflows/screenshots.yml)
set -x
PKG=by.kucha.app
OUT=shots; mkdir -p $OUT
D=tools/screenshots
APK=app/build/outputs/apk/debug/app-debug.apk

# Дать системе «успокоиться» после загрузки, закрыть возможные ANR
sleep 60
adb shell input keyevent 3
sleep 5
dismiss
adb install -r $APK
adb shell cmd uimode night yes
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1042
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4
adb shell am broadcast -a com.android.systemui.demo -e command network -e mobile show -e datatype 4g -e level 4
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 0

seed() {
  adb shell am force-stop $PKG
  adb push $D/kucha.xml /data/local/tmp/kucha.xml
  adb push $D/$1 /data/local/tmp/kucha_onboarding.xml
  adb shell chmod 644 /data/local/tmp/kucha.xml /data/local/tmp/kucha_onboarding.xml
  adb shell run-as $PKG mkdir -p shared_prefs
  adb shell run-as $PKG cp /data/local/tmp/kucha.xml shared_prefs/kucha.xml
  adb shell run-as $PKG cp /data/local/tmp/kucha_onboarding.xml shared_prefs/kucha_onboarding.xml
  # Режим «Контейнеры», без буртов сыпучего продукта
  adb shell run-as $PKG rm -f shared_prefs/app_mode.xml shared_prefs/bulk.xml
}
# Закрыть системные окна «... isn't responding» (эмулятор в CI медленный)
dismiss() {
  for i in 1 2 3 4; do
    adb shell uiautomator dump /sdcard/d.xml >/dev/null 2>&1
    xy=$(adb shell cat /sdcard/d.xml | python3 $D/find.py /dev/stdin text "Wait")
    [ -z "$xy" ] && return 0
    echo "ANR dialog -> Wait $xy"; adb shell input tap $xy; sleep 2
  done
}
shot() { sleep ${2:-2}; dismiss; sleep 1; adb exec-out screencap -p > $OUT/$1.png; }
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml $OUT/ui-$1.xml >/dev/null 2>&1; }
# tap_node <имя дампа> <text|content-desc> <значение>
# tap_node <имя дампа> <text|content-desc> <значение> [x y — если узел не найден]
tap_node() {
  dismiss
  dump "$1"
  xy=$(python3 $D/find.py "$OUT/ui-$1.xml" "$2" "$3")
  [ -z "$xy" ] && xy="$4 $5"
  echo "tap $3 -> $xy"
  [ -n "${xy// /}" ] && adb shell input tap $xy
}

# 1. Знакомство (Highlight): 3 экрана
seed onboarding_new.xml
adb shell am start -W -n $PKG/.MainActivity
shot onboarding1 5
tap_node ob1 text "Далее" 900 2230; shot onboarding2 6
tap_node ob2 text "Далее" 900 2230; shot onboarding3 5

# 2. Главный экран
seed kucha_onboarding.xml
adb shell am start -W -n $PKG/.MainActivity
shot home 10
dump home

# 3. Бурт
tap_node home text "Бурт №1" 540 1470; shot pile 3
dump pile

# 3а. Корректировка: окно выбора и ввод значения (без применения)
tap_node c0 text "Корректировка" 820 560; shot corr1 3
tap_node c1 text "Прибавление" 380 1300; sleep 2; adb shell input text "2"; shot corr2 2
# корректировку не применяем — на рендерах все цифры строго по размерам
tap_node c2 text "Назад" 540 1180; sleep 2
tap_node c3 text "Отмена" 800 1557; sleep 2

# 4. Ввод с клавиатурой
tap_node pile2 text "22"; shot keyboard 3
adb shell input keyevent 4; sleep 1; adb shell input keyevent 4; sleep 2

# 5. Поделиться
tap_node home2 content-desc "Поделиться всеми буртами" 852 209; shot share 5
adb shell run-as $PKG ls cache/share
f=$(adb shell run-as $PKG ls cache/share | tr -d '\r' | tail -1)
[ -n "$f" ] && adb exec-out run-as $PKG cat "cache/share/$f" > $OUT/share-a4.png
adb shell input keyevent 4; sleep 2

# 6. Ландшафт
adb shell settings put system user_rotation 1
sleep 4
shot land0 3
tap_node land text "Бурт №1"; shot land 3  # верхний бурт (первая запись — сверху)

# Светлая тема (на всякий случай)
adb shell settings put system user_rotation 0
sleep 3; adb shell input keyevent 4  # из бурта — на главный экран
adb shell cmd uimode night no
sleep 4; shot home-light 4
tap_node hl text "Бурт №1" 540 1300; shot pile-light 3
adb shell input keyevent 4; sleep 2

# 7. Сыпучий продукт (тёмная тема)
adb shell cmd uimode night yes
seed kucha_onboarding.xml
adb shell am start -W -n $PKG/.MainActivity
sleep 8
tap_node b0 content-desc "Настройки" 990 209; shot settings 3
adb shell screenrecord --time-limit 8 /sdcard/bulk.mp4 &
REC=$!
sleep 1
adb shell input keyevent 4; sleep 2
tap_node b1 content-desc "Режим: сыпучий продукт" 990 330
adb exec-out screencap -p > $OUT/bulk-t0.png
sleep 0.5; adb exec-out screencap -p > $OUT/bulk-t1.png
sleep 0.7; adb exec-out screencap -p > $OUT/bulk-t2.png
sleep 0.8; adb exec-out screencap -p > $OUT/bulk-t3.png
shot bulk-empty 3
wait $REC; adb pull /sdcard/bulk.mp4 $OUT/bulk.mp4
tap_node b2 text "Новый бурт" 700 2200; shot bulk-new 3
tap_node b3 text "длина"; adb shell input text "22"; sleep 1
tap_node b4 text "ширина"; adb shell input text "7"; sleep 1
tap_node b5 text "высота"; adb shell input text "2.4"; sleep 1
shot bulk-keyboard 1
adb shell input keyevent 4; sleep 2
shot bulk-filled 2
tap_node b6 text "KCL гранулированный"; shot bulk-menu 2
tap_node b7 text "введите своё значение ρ"; sleep 2; adb shell input text "1.2"; shot bulk-custom 2
adb shell input keyevent 4; sleep 1
adb shell input keyevent 4; sleep 3
# Второй бурт для списка
tap_node b8 text "Новый бурт" 700 2200; sleep 3
tap_node b9 text "длина"; adb shell input text "40"; tap_node b10 text "ширина"; adb shell input text "12"; tap_node b11 text "высота"; adb shell input text "3.5"
adb shell input keyevent 4; sleep 1; adb shell input keyevent 4; sleep 3
shot bulk-list 3
tap_node b12 content-desc "Поделиться буртами сыпучего продукта" 852 209; shot bulk-share 5
f=$(adb shell run-as $PKG ls cache/share | tr -d '\r' | tail -1)
[ -n "$f" ] && adb exec-out run-as $PKG cat "cache/share/$f" > $OUT/bulk-a4.png
adb shell input keyevent 4; sleep 2
adb shell settings put system user_rotation 1; sleep 4
shot bulk-land0 3
tap_node bl text "Бурт №1"; shot bulk-land 3
adb shell settings put system user_rotation 0
adb shell cmd uimode night no
sleep 4; shot bulk-light 4
tap_node bl2 text "Бурт №1"; shot bulk-pile-light 3
ls -la $OUT

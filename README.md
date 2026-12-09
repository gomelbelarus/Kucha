<p align="center">
  <img src="docs/images/banner.jpg" alt="Бурт — подсчёт контейнеров в пирамидальном бурте" width="100%"/>
</p>

<p align="center">
  <a href="https://github.com/gomelbelarus/Kucha/releases/latest">
    <img src="https://img.shields.io/badge/%D0%A1%D0%BA%D0%B0%D1%87%D0%B0%D1%82%D1%8C-APK-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Скачать APK" height="48"/>
  </a>
</p>

<h1 align="center">Бурт</h1>

<p align="center">
  Приложение для быстрого и удобного подсчёта контейнеров массой 1 т и 0,5 т,<br/>
  складированных в пирамидальном виде.<br/>
  <sub>Бесплатное Android-приложение с открытым исходным кодом на Kotlin и Jetpack Compose.</sub>
</p>

<p align="center">
  <a href="https://developer.android.com/about/versions/12"><img src="https://img.shields.io/badge/API-31%2B-brightgreen.svg?style=flat" alt="API 31+"></a>
  <a href="https://github.com/gomelbelarus/Kucha/releases/latest"><img src="https://img.shields.io/github/v/release/gomelbelarus/Kucha?label=%D0%B2%D0%B5%D1%80%D1%81%D0%B8%D1%8F&color=informational" alt="Версия"></a>
  <a href="https://github.com/gomelbelarus/Kucha/actions/workflows/build.yml"><img src="https://github.com/gomelbelarus/Kucha/actions/workflows/build.yml/badge.svg" alt="Сборка"></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-100%25-7F52FF.svg?style=flat&logo=kotlin&logoColor=white" alt="Kotlin"></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4.svg?style=flat&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"></a>
  <a href="https://m3.material.io/"><img src="https://img.shields.io/badge/Material%203-Expressive-6750A4.svg?style=flat&logo=materialdesign&logoColor=white" alt="Material 3 Expressive"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/%D0%9B%D0%B8%D1%86%D0%B5%D0%BD%D0%B7%D0%B8%D1%8F-Apache%202.0-blue.svg" alt="Apache 2.0"></a>
</p>

---

## 📖 О приложении

**Бурт** — приложение для быстрого и удобного подсчёта контейнеров массой одна тонна и 0,5 тонны, складированных в пирамидальном виде.

Достаточно ввести длину и ширину **нижнего ряда**: верхний ряд приложение посчитает само, а итог сразу покажет в контейнерах и тоннах. Можно вести сколько угодно буртов, видеть общую сумму по всем, переименовывать бурты и делиться расчётом. Всё работает без интернета, аккаунта и рекламы, а данные хранятся только на телефоне.

### Коротко

- **Быстро.** Два числа — и готов итог в тоннах и контейнерах
- **Бесплатно.** Без рекламы, покупок и подписок
- **Без аккаунта.** Без регистрации и облака, работает офлайн
- **Приватно.** Никакой аналитики и трекеров. В интернет приложение выходит только чтобы проверить обновления на GitHub
- **Красиво.** Material 3 Expressive, цвета Material You, светлая и тёмная тема
- **Удобно.** Портрет, ландшафт и складные телефоны (Galaxy Fold)
- **Открытый код** под лицензией Apache 2.0

---

## 📋 Системные требования

| Параметр                | Требование                                                                 |
|-------------------------|----------------------------------------------------------------------------|
| **Операционная система** | Android 12 (API 31) и новее                                                |
| **Процессор**           | 64-битный ARM (`arm64-v8a`) — практически все современные смартфоны |
| **Свободное место**     | около 10 МБ (сам APK ≈ 2,6 МБ)                                             |
| **Экран**               | телефон в портрете или ландшафте, планшет, складной телефон                |
| **Интернет**            | не нужен для расчётов, только для проверки и загрузки обновлений          |
| **Аккаунт**             | не нужен                                                                   |

**Разрешения:**

| Разрешение                              | Зачем                                                      |
|-----------------------------------------|------------------------------------------------------------|
| `INTERNET`                              | проверить новую версию на GitHub Releases и скачать её     |
| `REQUEST_INSTALL_PACKAGES`              | установить скачанное обновление (Android спросит разрешение) |
| `UPDATE_PACKAGES_WITHOUT_USER_ACTION`   | последующие обновления без лишних подтверждений            |

---

## 📱 Скриншоты

<div align="center">

| Список буртов | Расчёт бурта | Ввод значений |
|:-------------:|:------------:|:-------------:|
| <img src="docs/images/screenshots/01-home.jpg" width="250px" alt="Список буртов и общий итог"/> | <img src="docs/images/screenshots/02-pile.jpg" width="250px" alt="Расчёт бурта"/> | <img src="docs/images/screenshots/03-input.jpg" width="250px" alt="Ввод значений с клавиатурой"/> |

</div>

<details open>
<summary><b>Ландшафтный вид</b></summary>
<br/>
<p align="center">
  <img src="docs/images/screenshots/04-landscape.jpg" width="780px" alt="Ландшафтный вид — удобство использования"/>
</p>
</details>

---

## ✨ Возможности

### 👋 Знакомство при первом запуске
- Живые слайды с кнопкой **«Далее»**: расчёт, свайп для удаления, переименование долгим нажатием, «Поделиться»
- Каждая функция показана в движении — «палец» сам выполняет жесты

### 🧮 Расчёт бурта
- Вводится только **нижний ряд**: длина × ширина (в контейнерах)
- **Верхний ряд считается автоматически**: (длина − 1) × (ширина − 1)
- **Масса контейнера** — переключатель **0,5 т / 1 т** (по умолчанию 1 т)
- Итог пересчитывается мгновенно, цифры меняются с анимацией
- Пока открыта клавиатура, на экране только итог и поля ввода

| Шаг               | Формула                                 | Пример: 22 × 7, контейнер 1 т |
|-------------------|-----------------------------------------|-------------------------------|
| Нижний ряд        | длина × ширина                          | 22 × 7 = 154                  |
| Верхний ряд       | (длина − 1) × (ширина − 1)              | 21 × 6 = 126                  |
| **Всего в бурте** | (нижний + верхний) × масса контейнера   | 280 × 1 т = **280 т**         |

### 📋 Список буртов
- Сколько угодно буртов и **общий итог** по всем
- **Долгое нажатие** — меню «Переименовать?»
- **Свайп** влево или вправо удаляет бурт, удаление можно отменить
- **«Очистить»** удаляет все бурты (с подтверждением)
- **Поделиться** расчётом текстом в мессенджер или заметки

### 📐 Под любой экран
- **Портрет:** анимированная пирамида, общий итог, кнопки «Очистить» и «Новый бурт» одного размера
- **Ландшафт:** бурт и ввод слева, список и кнопки справа — под большой палец, ничего не перекрывается
- **Складные телефоны и планшеты:** две панели, граница проходит по линии сгиба

### 🧩 Плитка в шторке
- Плитка **«Бурт»** в панели быстрых настроек (на HyperOS — в разделе «Ярлыки приложений»)
- Значок — пирамида из колец; плитка **подсвечивается, только пока приложение открыто**
- Нажатие открывает приложение, подпись показывает **общий итог** по всем буртам
- На Android 13+ плитку можно добавить прямо из приложения кнопкой рядом с кнопкой обновлений

### 🔄 Обновления
- При запуске приложение само проверяет, нет ли новой версии
- Есть обновление — появляется «Установить обновление?», APK скачивается и ставится в пару нажатий
- Кнопка ручной проверки: «Вы используете актуальную версию», если обновлений нет
- Подсказки встроены в экран и не закрывают содержимое

### 🎨 Дизайн
- **Material 3 Expressive**: морфинг фигур, пружинные анимации, волнистые индикаторы
- **Material You**: схема цветов строится системой из обоев или выбранной темы телефона
- **Уровни контраста** Android 14+: стандартный, средний и высокий — рамки и разделение карточек усиливаются автоматически
- **Светлая и тёмная тема** переключаются вслед за системой; контрастная светлая и мягкая тёмная
- **Тактильный отклик** на нажатия, переключатели, свайпы
- **Адаптивная иконка** в цветах палитры телефона (Material You) + тематические значки Android 13+

---

## 🏗 Архитектура и технологии

Небольшое приложение с одной Activity на Jetpack Compose. Состояние хранится в простом наблюдаемом хранилище и сохраняется в `SharedPreferences` в формате JSON. Отдельные библиотеки для DI, навигации или базы данных не нужны при таком объёме.

```
UI (Compose, Material 3 Expressive)
  └─ KuchaApp — одна или две панели в зависимости от размера окна
       ├─ PileListPane   — список, итог, свайпы, кнопки
       └─ PileDetailPane — расчёт бурта
Data
  └─ KuchaStore — mutableStateListOf + SharedPreferences (JSON)
Update
  └─ Updater — GitHub Releases API + PackageInstaller
```

| Область           | Библиотеки и инструменты                                                                                                                                         |
|-------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **UI**            | [Jetpack Compose](https://developer.android.com/jetpack/compose), [Material 3 Expressive](https://m3.material.io/) (`MaterialExpressiveTheme`, `MaterialShapes`, `ToggleButton`, `LoadingIndicator`) |
| **Адаптивность**  | Две панели от 600 dp, отдельная раскладка для ландшафта, `LazyVerticalGrid` с адаптивными колонками                                                              |
| **Хранение**      | `SharedPreferences` + `org.json`                                                                                                                                 |
| **Асинхронность** | [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html)                                                                                        |
| **Обновления**    | GitHub Releases API, `PackageInstaller`                                                                                                                          |
| **Сборка**        | Gradle 8.14, AGP 8.13, R8, только `arm64-v8a`                                                                                                                    |
| **CI/CD**         | GitHub Actions: сборка, подпись и публикация APK в Releases по тегу `v*`                                                                                         |
| **Язык**          | 100% [Kotlin](https://kotlinlang.org/)                                                                                                                           |

---

## 🚀 Начало работы

### Что нужно
- Android Studio (свежая версия)
- JDK 17+
- Android SDK 36
- Устройство или эмулятор с Android 12+

### Сборка и запуск

```bash
git clone https://github.com/gomelbelarus/Kucha.git
cd Kucha

# debug-версия
./gradlew assembleDebug
./gradlew installDebug

# release-версия
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

Release подписывается ключом из `keystore/signing.properties`, а если его нет — debug-ключом. Ключи в репозиторий **не** попадают.

---

## 📂 Структура проекта

```
Kucha/
├── app/src/main/java/by/kucha/app/
│   ├── MainActivity.kt          # Единственная Activity, edge-to-edge
│   ├── data/
│   │   ├── Model.kt             # Модель бурта и формулы
│   │   └── KuchaStore.kt        # Хранилище (SharedPreferences + JSON)
│   ├── ui/
│   │   ├── KuchaApp.kt          # Одна или две панели, ландшафт
│   │   ├── PileListPane.kt      # Список, итог, свайпы, кнопки
│   │   ├── PileDetailPane.kt    # Расчёт: нижний/верхний ряд, масса
│   │   ├── PyramidHeader.kt     # Анимированная пирамида 8 + 7
│   │   ├── UpdateButton.kt      # Кнопка и подсказки обновлений
│   │   ├── AddTileButton.kt     # «Добавить плитку в шторку»
│   │   ├── Haptics.kt           # Тактильный отклик
│   │   ├── Onboarding.kt        # Живые слайды знакомства при первом запуске
│   │   └── theme/               # Тема, Material You, уровни контраста
│   ├── tile/
│   │   └── KuchaTileService.kt  # Плитка в быстрых настройках
│   └── update/
│       ├── Updater.kt           # GitHub Releases, загрузка, установка
│       └── InstallReceiver.kt   # Статус установки
├── .github/workflows/build.yml  # CI: сборка, подпись, релиз
└── docs/images/                 # Баннер, иконка, скриншоты
```

---

## 📦 Выпуск новой версии

1. Увеличьте `versionCode` и `versionName` в `app/build.gradle.kts`
2. Добавьте раздел `## [X.Y] — дата` со списком изменений в [`CHANGELOG.md`](CHANGELOG.md)
3. Создайте и отправьте тег:
   ```bash
   git tag v2.0
   git push origin v2.0
   ```
4. GitHub Actions соберёт подписанный APK и опубликует релиз — описанием станет раздел версии из `CHANGELOG.md`
5. Установленные копии найдут обновление при следующем запуске и покажут список изменений в блоке «Что нового»

Для подписи в CI нужны секреты репозитория `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD` и `KEY_ALIAS`.

### 🗄 Исходный код каждого релиза

К каждому релизу автоматически прикладывается архив **`Burt-vX.Y-source.zip`** — полный исходный код
этой версии (ключи подписи в архив не входят). Восстановление:

1. Скачайте архив нужной версии на странице [Releases](https://github.com/gomelbelarus/Kucha/releases)
2. Распакуйте и откройте папку в Android Studio (или соберите `./gradlew assembleRelease`)
3. Для подписи положите свой ключ в `keystore/` и укажите его через переменные `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`

---

## 📝 Журнал изменений

История версий ведётся в [`CHANGELOG.md`](CHANGELOG.md) начиная с версии 1.9.
Изменения новой версии видны прямо в приложении — в окне обновления.

---

## 🤝 Участие

Предложения и исправления приветствуются.

1. Сделайте **fork** репозитория
2. Создайте ветку: `git checkout -b feature/my-feature`
3. Закоммитьте изменения и отправьте ветку
4. Откройте **Pull Request**

Об ошибках и идеях пишите в [Issues](https://github.com/gomelbelarus/Kucha/issues).

---

## 🗺 Планы

- [x] Расчёт бурта в 2 яруса, контейнеры 0,5 т и 1 т
- [x] Material 3 Expressive и Material You
- [x] Портрет, ландшафт и складные телефоны
- [x] Переименование, свайп-удаление, очистка
- [x] Автоматические обновления из GitHub Releases
- [x] Плитка в шторке (быстрые настройки)
- [x] Знакомство с функциями при первом запуске
- [x] Журнал изменений в окне обновления
- [x] Скриншоты и баннер
- [ ] Произвольное количество ярусов
- [ ] Экспорт расчётов (CSV/PDF)

---

## 📄 Лицензия

**Бурт** распространяется по лицензии Apache License 2.0. Подробности — в файле [LICENSE](LICENSE).

```
Copyright 2026 gomelbelarus

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0
```

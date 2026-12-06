<!-- Баннер добавим позже: ![Куча](docs/images/splash.png) -->

<h1 align="center">Куча</h1>

<p align="center">
  Быстрый расчёт массы бурта из контейнеров: ввёл нижний ряд, получил тонны.<br/>
  Простое, приватное приложение без рекламы с открытым исходным кодом на Kotlin и Jetpack Compose.
</p>

<p align="center">
  <a href="https://developer.android.com/about/versions/12"><img src="https://img.shields.io/badge/API-31%2B-brightgreen.svg?style=flat" alt="API 31+"></a>
  <img src="https://img.shields.io/badge/version-1.1-informational.svg?style=flat" alt="Version 1.1">
  <a href="https://github.com/gomelbelarus/Kucha/actions/workflows/build.yml"><img src="https://github.com/gomelbelarus/Kucha/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-100%25-7F52FF.svg?style=flat&logo=kotlin&logoColor=white" alt="Kotlin"></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4.svg?style=flat&logo=jetpackcompose&logoColor=white" alt="Compose"></a>
  <a href="https://m3.material.io/blog/building-with-m3-expressive"><img src="https://img.shields.io/badge/Material%203-Expressive-6750A4.svg?style=flat&logo=materialdesign&logoColor=white" alt="Material 3 Expressive"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-blue.svg" alt="License"></a>
</p>

<p align="center">
  <a href="https://github.com/gomelbelarus/Kucha/releases/latest"><b>⬇️ Скачать последнюю версию (APK)</b></a>
</p>

---

## О приложении

**Куча** считает массу бурта, уложенного из контейнеров в два яруса. Вводите длину и ширину нижнего ряда, выбираете массу контейнера, и приложение сразу показывает количество контейнеров и общий вес в тоннах. Можно вести сколько угодно буртов, переименовывать их и делиться расчётом. Все данные хранятся только на телефоне: без аккаунта и регистрации, работает офлайн.

### Коротко

- **Бесплатно.** Без рекламы, покупок и подписок
- **Без аккаунта.** Без регистрации и облака, работает офлайн
- **Приватно.** Ни аналитики, ни трекеров. В интернет приложение выходит только по кнопке проверки обновлений (GitHub Releases)
- **Современный дизайн.** Material 3 Expressive, динамические цвета Material You, светлая и тёмная тема
- **Складные телефоны.** На развёрнутом Galaxy Fold экран делится на две панели по линии сгиба
- **Открытый код** под лицензией Apache 2.0
- **Только Android** 12 и новее, arm64-v8a

---

## Скриншоты

> Скриншоты появятся позже.

<!--
|                                Главный экран                                 |                                 Бурт                                  |                               Тёмная тема                               |
|:----------------------------------------------------------------------------:|:---------------------------------------------------------------------:|:-----------------------------------------------------------------------:|
| <img src="docs/images/screenshots/home.png" width="250px" alt="Главный"/>    | <img src="docs/images/screenshots/pile.png" width="250px" alt="Бурт"/> | <img src="docs/images/screenshots/dark.png" width="250px" alt="Тёмная"/> |

<details>
<summary><b>Складной телефон</b> (две панели)</summary>
<br/>
<img src="docs/images/screenshots/fold.png" width="600px" alt="Galaxy Fold"/>
</details>
-->

---

## Возможности

### 🧮 Расчёт бурта
- Вводится только **нижний ряд**: длина × ширина (шт)
- **Верхний ряд считается автоматически**: (длина − 1) × (ширина − 1)
- **Масса контейнера** выбирается переключателем **0,5 т / 1 т**
- Итог пересчитывается мгновенно: тонны и количество контейнеров с анимацией цифр

| Шаг                 | Формула                                  | Пример (15 × 10, 0,5 т) |
|---------------------|------------------------------------------|-------------------------|
| Нижний ряд          | длина × ширина                           | 15 × 10 = 150           |
| Верхний ряд         | (длина − 1) × (ширина − 1)               | 14 × 9 = 126            |
| **Всего в бурте**   | (нижний + верхний) × масса контейнера    | 276 × 0,5 = **138 т**   |

### 📋 Список буртов
- Сколько угодно буртов с общей суммой по всем
- **Долгое нажатие**: контекстное меню «Переименовать?», можно задать любое короткое имя
- **Свайп влево или вправо** удаляет бурт, есть кнопка «Отменить»
- Кнопка **«Очистить»** удаляет все бурты (с подтверждением и отменой)
- **Поделиться** расчётом текстом в мессенджер или заметки

### ✨ Анимации и отклик
- Анимированная **пирамида из 15 кружков** (8 + 7) в шапке: падение с пружинкой и «волна», нажатие повторяет анимацию
- Expressive-анимации: морфинг фигур, пружинные переходы, волнистый индикатор прогресса
- **Тактильный отклик** на нажатия, переключатели, свайпы и долгое нажатие

### 🔄 Обновления
- Маленькая кнопка проверки обновлений с анимацией
- Есть новая версия: всплывает «Установить обновление?», приложение само скачивает и устанавливает APK
- Обновлений нет: подсказка «Вы используете актуальную версию»

### 🎨 Дизайн
- **Material 3 Expressive**, динамические цвета из обоев (Material You)
- **Адаптивная иконка** с поддержкой тематических значков Android 13+
- Адаптивная раскладка для телефонов, планшетов и **складных устройств**

---

## Архитектура и технологии

Небольшое одноэкранное приложение (single Activity) на Jetpack Compose. Состояние хранится в простом наблюдаемом хранилище (`mutableStateListOf`) и сохраняется в `SharedPreferences` в формате JSON. Отдельных библиотек для DI, навигации или базы данных нет: для такого объёма они не нужны.

| Область            | Библиотеки и инструменты                                                                                                                                                                      |
|--------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **UI**             | [Jetpack Compose](https://developer.android.com/jetpack/compose) (BOM 2025.10), [Material 3 Expressive](https://m3.material.io/) 1.5.0-alpha (`MaterialExpressiveTheme`, `MaterialShapes`, `ToggleButton`, `LoadingIndicator`) |
| **Адаптивность**   | Две панели при ширине ≥ 600 dp с делением по линии сгиба, `LazyVerticalGrid` с адаптивными колонками                                                                                          |
| **Хранение**       | `SharedPreferences` + `org.json`                                                                                                                                                              |
| **Асинхронность**  | [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html)                                                                                                                     |
| **Обновления**     | GitHub Releases API, `PackageInstaller` (сессионная установка APK)                                                                                                                            |
| **Сборка**         | Gradle 8.14, AGP 8.13, R8, только `arm64-v8a`                                                                                                                                                 |
| **Релизы**         | GitHub Actions: сборка, подпись и публикация APK в Releases по тегу `v*`                                                                                                                      |
| **Язык**           | 100% [Kotlin](https://kotlinlang.org/) 2.2                                                                                                                                                    |

---

## Начало работы

### Что нужно
- Свежий Android Studio
- JDK 17+
- Android SDK 36 (compile/target), устройство или эмулятор с Android 12+ (API 31)

### Сборка и запуск

```bash
# Клонировать репозиторий
git clone https://github.com/gomelbelarus/Kucha.git
cd Kucha

# Собрать и установить debug-версию
./gradlew assembleDebug
./gradlew installDebug
```

### Release-сборка

```bash
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

Release подписывается ключом из `keystore/signing.properties`. Если его нет, используется debug-ключ. Ключи в репозиторий **не** попадают.

---

## Структура проекта

```
Kucha/
├── app/src/main/java/by/kucha/app/
│   ├── MainActivity.kt          # Единственная Activity, edge-to-edge
│   ├── data/
│   │   ├── Model.kt             # Модель бурта и формулы расчёта
│   │   └── KuchaStore.kt        # Хранилище (SharedPreferences + JSON)
│   ├── ui/
│   │   ├── KuchaApp.kt          # Корневой экран: одна или две панели
│   │   ├── PileListPane.kt      # Список буртов, свайпы, контекстное меню
│   │   ├── PileDetailPane.kt    # Экран бурта: нижний/верхний ряд, масса
│   │   ├── PyramidHeader.kt     # Анимированная пирамида 8 + 7
│   │   ├── UpdateButton.kt      # Кнопка и всплывашки обновлений
│   │   ├── Haptics.kt           # Тактильный отклик
│   │   └── theme/Theme.kt       # MaterialExpressiveTheme + Material You
│   └── update/
│       ├── Updater.kt           # GitHub Releases, загрузка, PackageInstaller
│       └── InstallReceiver.kt   # Статус установки
├── .github/workflows/build.yml  # CI: сборка, подпись, релиз
└── docs/images/                 # Иконка и (позже) скриншоты
```

---

## Выпуск новой версии

1. Увеличьте `versionCode` и `versionName` в `app/build.gradle.kts`
2. Создайте и отправьте тег:
   ```bash
   git tag v1.2
   git push origin v1.2
   ```
3. GitHub Actions соберёт подписанный APK и прикрепит его к релизу
4. В приложении кнопка обновления найдёт новую версию и предложит её установить

Для подписи в CI в репозитории нужны секреты `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD` и `KEY_ALIAS`.

---

## Участие

Предложения и исправления приветствуются.

1. Сделайте **fork** репозитория
2. **Создайте** ветку (`git checkout -b feature/my-feature`)
3. **Закоммитьте** изменения и **отправьте** ветку
4. **Откройте** Pull Request

Об ошибках и идеях пишите в [Issues](https://github.com/gomelbelarus/Kucha/issues).

---

## Планы

- [x] Расчёт бурта в 2 яруса
- [x] Material 3 Expressive и Material You
- [x] Поддержка складных телефонов
- [x] Переименование, свайп-удаление, очистка
- [x] Обновления из GitHub Releases
- [ ] Скриншоты и баннер
- [ ] Произвольное количество ярусов
- [ ] Экспорт расчётов (CSV/PDF)

---

## Лицензия

**Куча** распространяется на условиях лицензии Apache License 2.0. Подробности в файле [LICENSE](LICENSE).

```
Copyright 2026 gomelbelarus

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0
```

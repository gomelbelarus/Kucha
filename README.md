<p align="center">
  <img src="docs/images/banner.jpg" alt="Бурт — подсчёт контейнеров в пирамидальном бурте и массы сыпучего продукта" width="100%"/>
</p>

<h1 align="center">Бурт</h1>

<p align="center">
  Приложение для быстрого и удобного подсчёта контейнеров, массой одна тонна и 0.5 тонны , складированных в пирамидальном виде.
</p>

<p align="center">
  <a href="https://github.com/gomelbelarus/Kucha/releases/latest">
    <img src="https://img.shields.io/badge/%D0%A1%D0%BA%D0%B0%D1%87%D0%B0%D1%82%D1%8C-APK-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Скачать APK" height="44"/>
  </a>
</p>

<p align="center">
  <a href="https://github.com/gomelbelarus/Kucha/releases/latest"><img src="https://img.shields.io/github/v/release/gomelbelarus/Kucha?label=%D0%B2%D0%B5%D1%80%D1%81%D0%B8%D1%8F&color=informational" alt="Версия"></a>
  <img src="https://img.shields.io/badge/Android-12%2B-brightgreen.svg?logo=android&logoColor=white" alt="Android 12+">
  <img src="https://img.shields.io/badge/Material%203-Expressive-6750A4.svg?logo=materialdesign&logoColor=white" alt="Material 3 Expressive">
  <a href="LICENSE"><img src="https://img.shields.io/badge/%D0%9B%D0%B8%D1%86%D0%B5%D0%BD%D0%B7%D0%B8%D1%8F-Apache%202.0-blue.svg" alt="Apache 2.0"></a>
</p>

## 📱 Скриншоты

<div align="center">

| Список буртов | Расчёт бурта | Ввод значений |
|:-------------:|:------------:|:-------------:|
| <img src="docs/images/screenshots/01-home.jpg" width="250px" alt="Список буртов"/> | <img src="docs/images/screenshots/02-pile.jpg" width="250px" alt="Расчёт бурта"/> | <img src="docs/images/screenshots/03-input.jpg" width="250px" alt="Ввод значений"/> |

| Сыпучий продукт | Масса по размерам | Плотность продукта |
|:---------------:|:-----------------:|:------------------:|
| <img src="docs/images/screenshots/05-bulk-list.jpg" width="250px" alt="Сыпучий продукт"/> | <img src="docs/images/screenshots/06-bulk-pile.jpg" width="250px" alt="Масса по размерам"/> | <img src="docs/images/screenshots/07-bulk-product.jpg" width="250px" alt="Плотность продукта"/> |

<img src="docs/images/screenshots/04-landscape.jpg" width="780px" alt="Удобство использования"/>

</div>

## ✨ Возможности

- Вводится только нижний ряд, верхний считается сам: **(Д − 1) × (Ш − 1)**; контейнер 0,5 т или 1 т
- **Режим «Сыпучий продукт»** (кнопка под настройками): масса бурта KCl по длине, ширине и высоте; плотность — средние значения ОАО «Беларуськалий» или своё значение ρ
- Сколько угодно буртов и общий итог; переименование, удаление свайпом
- **«Поделиться»** — лист (PNG) с таблицей всех буртов: A4, а при большом списке — длиннее
- Время суток и погода в шапке, темы (вкл. AMOLED), цвета Material You
- Плитка в шторке, обновления прямо в приложении

## 📋 Системные требования

| | |
|---|---|
| **Android** | 12 (API 31) и новее |
| **Процессор** | arm64-v8a |
| **Интернет** | только для погоды и обновлений |

## 🛠 Сборка

```bash
./gradlew assembleRelease
```

Новая версия: увеличить `versionCode`/`versionName`, дописать [`CHANGELOG.md`](CHANGELOG.md), затем `git tag v2.30 && git push origin v2.30` — GitHub Actions опубликует APK и исходный код релиза.

---

<sub>Лицензия [Apache 2.0](LICENSE) · Погода: фактические наблюдения аэропорта Гомель (METAR, [aviationweather.gov](https://aviationweather.gov)), запасной источник — [Open-Meteo.com](https://open-meteo.com) (CC BY 4.0)</sub>

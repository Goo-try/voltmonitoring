# Volt Monitoring

![Kotlin](https://shields.io)
![Android](https://shields.io)
![ESP32](https://shields.io)
![Architecture](https://shields.io)

## Содержание

- [О проекте](#о-проекте)
- [Возможности](#возможности)
- [Стек](#стек)
- [Запуск](#запуск)
- [Структура проекта](#структура-проекта)
- [Тесты](#тесты)
- [Сценарий демонстрации](#сценарий-демонстрации)
- [Ограничения](#ограничения)
- [Проверка](#проверка)
- [Частые проблемы](#частые-проблемы)

## О проекте

Android-приложение на **Kotlin + XML** для мониторинга напряжения в сети 220 В. Для работы необходимо специальное устройство для мониторинга на базе esp32. Устройство поднимает точку доступа и сервер, приложение связывается с устройством по сети Wi-Fi локально. При подключении к esp32 позволяет смотреть напряжение в реальном времени, осциллограмму, историю по дням и события. Без подключения к esp32 остаются доступны история и события ранее считанные с esp32.

<p align="center">
  <img src="docs/voltage.png" width="220" alt="Вкладка «Напряжение»">&nbsp;&nbsp;&nbsp;
  <img src="docs/demo.gif" width="220" alt="Демонстрация работы приложения">
</p>

## Возможности

- **Напряжение** — live-статус из WebSocket `ws://192.168.4.1:81/`, статус «Подключено / Нет связи», автопереподключение; минимум и максимум за сессию и день.
- **Осциллограмма** — Custom View + Canvas; RMS-напряжение считается раз в секунду.
- **История** — 30 дней из `/api/daysinfo` с кэшем в Room; при нажатии на день открывается детализация из `/api/day?date=...` (CSV): сводка, график по минутам и список отключений.
- **События** — отключения из `/api/events` в Room: RecyclerView + DiffUtil + MaterialCardView; заметки к событиям (сохранение и удаление в Room), FAB открывает заметку к последнему событию.
- **Настройки** — выбор темы (как в системе / светлая / тёмная) и калибровка коэффициента (0.10–1.00) с отправкой `/api/cal?value=...` и сохранением в SharedPreferences.
- **Каркас** — SplashScreen, BottomNavigationView + Navigation Component, 4 фрагмента, ViewBinding, MVVM (ViewModel + StateFlow + корутины), Material 3, светлая и тёмная темы, шрифт Manrope.

## Стек

| Область | Технологии | Версия |
| :--- | :--- | :--- |
| **Язык** | Kotlin | `2.0.21` |
| **UI** | XML, Material 3, ViewBinding | Material `1.14.0` |
| **Навигация** | Navigation Component + BottomNavigationView | `2.9.0` |
| **Архитектура** | MVVM: ViewModel + StateFlow + Coroutines | Lifecycle `2.9.0` / Coroutines `1.9.0` |
| **Сеть** | OkHttp (HTTP + WebSocket), `org.json` | `4.12.0` |
| **Хранение** | Room (KSP), SharedPreferences | Room `2.6.1` |
| **Графики** | Custom View + Canvas | — |
| **Тесты** | JUnit 4, Espresso, AndroidX Test | `4.13.2` / `3.7.0` / `1.3.0` |
| **Сборка** | Gradle (Kotlin DSL), AGP 8.13.2; minSdk 26, target/compile 36, Java 11 | — |

## Запуск

Нужны Android Studio (актуальная версия), JDK 17+ и эмулятор или телефон с Android 8.0 (API 26) и выше.

1. Откройте папку `voltmonitoring2` в Android Studio (**File → Open**).
2. Дождитесь окончания Gradle Sync.
3. Запустите конфигурацию `app` на эмуляторе или устройстве (проверено на Pixel 7, API 36).

Для live-данных подключите телефон к Wi-Fi esp32 `VoltMonitoring` (пароль `12345678`), запустите приложение: esp32 доступен по фиксированному адресу `192.168.4.1` (HTTP 80, WebSocket 81).

## Структура проекта

```text
app/src/
├── main/java/com/example/voltmonitoring/
│   ├── MainActivity.kt                               # BottomNavigationView + NavHostFragment, SplashScreen
│   ├── data/
│   │   ├── EspNetwork.kt                             # поиск и привязка к Wi-Fi esp32 (192.168.4.x)
│   │   ├── EspRepository.kt                          # WebSocket: статус и кадры осциллограммы
│   │   ├── HistoryRepository.kt                      # HTTP /api/*, JSON/CSV, кэш в Room
│   │   ├── AppDatabase.kt, HistoryDao.kt, HistoryEntities.kt  # Room, версия 2
│   │   ├── ThemePreferences.kt                       # тема в SharedPreferences
│   └── ui/
│       ├── voltage/                                  # VoltageFragment, VoltageViewModel, OscilloscopeView
│       ├── history/                                  # HistoryFragment, HistoryDetailFragment, HistoryChartView
│       ├── events/                                   # EventsFragment, EventsViewModel, EventsAdapter
│       └── settings/                                 # SettingsFragment: тема и калибровка
├── main/res/                                         # layout, values, navigation, drawable, font
├── test/                                             # JUnit: ThemeModeTest
└── androidTest/                                      # Espresso: SettingsFragmentTest
```

## Тесты

В проекте два собственных тестовых класса: unit-тест `ThemeModeTest` (JUnit, JVM, 3 теста) и UI-тест `SettingsFragmentTest` (Espresso, устройство, 2 теста).

### Unit-тесты (JUnit 4, JVM)

```powershell
.\gradlew.bat testDebugUnitTest
```

> **Отчёт:** `app/build/reports/tests/testDebugUnitTest/index.html`

| Класс | Тестов | Что проверяет |
| :--- | :---: | :--- |
| `ThemeModeTest` | `3` | `ThemeMode.fromValue`: `"dark"` → `DARK`, `"light"` → `LIGHT`, неизвестное значение и `null` → `SYSTEM` |

### UI-тесты (Espresso, эмулятор или телефон)

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

Только `SettingsFragmentTest`:

```powershell
.\gradlew.bat connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.voltmonitoring.ui.settings.SettingsFragmentTest
```

> **Отчёт:** `app/build/reports/androidTests/connected/debug/index.html`

| Тест | Что проверяет |
| :--- | :--- |
| `settingsOpened_calibrationField_showsDefault` | После перехода во вкладку «Настройки» поле калибровки содержит `0.3623` |
| `calibrationOutOfRange_showsInvalidMessage` | Ввод `0.05` → «Применить» → Snackbar «Коэффициент должен быть от 0.10 до 1.00»; запрос на esp32 не уходит |

> [!IMPORTANT]
> Перед запуском Espresso отключите анимации в «Параметрах разработчика» (масштаб анимации окна, масштаб анимации перехода, длительность анимации). Тесты можно провести без esp32 и Wi-Fi. Перед тестом очищается сохранённый коэффициент калибровки, а неверное значение отсекается локальной проверкой.

Соглашения: имя теста `метод_условие_ожидаемыйРезультат`, структура Arrange → Act → Assert, пакеты тестов повторяют пакеты основного кода, тексты в Espresso сверяются через `R.string...`.

## Сценарий демонстрации

1. Запустите `.\gradlew.bat testDebugUnitTest`. Все 3 теста `ThemeModeTest` зелёные.
2. В `ThemePreferences.kt` в строке `DARK("dark", ...)` замените `"dark"` на `"darkX"` и снова запустите тесты. Упадёт `fromValue_dark_returnsDark`, остальные два пройдут.
3. Верните `"dark"` на место.
4. Запустите `.\gradlew.bat connectedDebugAndroidTest`. На эмуляторе видно, как тесты идут по очереди: первый тест открывает «Настройки» и проверяет `0.3623`, второй вводит `0.05` и ждёт сообщение об ошибке.

## Ограничения

- **Без устройства с esp32 нет live-данных** → адрес `192.168.4.1` зашит в коде, а `EspNetwork.findEspNetwork()` ищет Wi-Fi сеть с адресом `192.168.4.x` → «Напряжение» показывает «- В» и «Нет связи», «История» и «События» работают только с кэшем Room.
- **При возникновении проблем с подключением попробуйте отключить мобильный интернет и vpn** → часто работает и с ними, но при некоторых сценариях могут быть проблемы.
- **UI-тесты покрывают только «Настройки»** → «Напряжение» требует живой WebSocket, а «История» и «События» — HTTP `/api/*` от esp32 → Espresso проверяет калибровку без сети, остальные экраны проверены вручную совместно с устройством на esp32.

## Проверка

- [x] Проект открыт в Android Studio, Gradle Sync прошёл, `app` запускается на эмуляторе или телефоне API 26+.
- [x] Все 4 вкладки открываются, тема переключается между светлой и тёмной.
- [x] `.\gradlew.bat testDebugUnitTest` — `ThemeModeTest` (3 теста) зелёный.
- [x] `.\gradlew.bat connectedDebugAndroidTest` — `SettingsFragmentTest` (2 теста) зелёный.
- [x] В `docs/` лежат GIF и скриншот «Напряжение», README отображается на GitHub с картинками.
- [x] В коде видны Room, RecyclerView + DiffUtil + CardView, Custom View + Canvas, MVVM, корутины/Flow, ViewBinding, Navigation и Material 3.

## Частые проблемы

> [!WARNING]
> Могут быть проблемы когда приложение не видит esp32 хотя телефон подключен к точке доступа, мобильный интернет или vpn при некоторых сценариях могут мешать работе приложения. Для стабильной связи приложения с устройством мониторинга на базе esp32 не включайте мобильный интернет и vpn во время работы приложения.

> [!NOTE]
> Паразитные наводки на esp32. Иногда вблизи трансформаторов, блоков питания и другого оборудования даже без подключения к 220 В на АЦП esp32 могут быть наводки и отображаться в приложении в виде напряжения от 30 до 70в и синусоиды. Это не реальное напряжение, а электромагнитные наводки на измерительный вход. При подключении к сети 220 В показания стабилизируются, а вот синусоида идеальной уже не будет.

<p align="center">
  <img src="src/main/resources/logo.png" alt="Логотип Project Gambling" width="160" height="160">
</p>

<p align="center"><a href="README.md">English</a> · <strong>Русский</strong></p>

<h1 align="center">Project Gambling</h1>

<p align="center">Мини-игры на EMC прямо в столе или планшете трансмутации ProjectE.</p>

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/projecte-gambling"><img src="https://img.shields.io/badge/CurseForge-Download-F16436?style=for-the-badge&amp;logo=curseforge&amp;logoColor=white" alt="Скачать на CurseForge"></a>
  <a href="https://github.com/LockDoor3/ProjectE-Gambling"><img src="https://img.shields.io/badge/GitHub-Source-24292F?style=for-the-badge&amp;logo=github" alt="Исходники на GitHub"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.20.1-4D7C36?style=flat-square" alt="Minecraft 1.20.1">
  <img src="https://img.shields.io/badge/Forge-47.4.0%2B-E09542?style=flat-square" alt="Forge от 47.4.0 в ветке 47.x">
  <img src="https://img.shields.io/badge/Java-17-C55530?style=flat-square" alt="Java 17">
  <img src="https://img.shields.io/badge/Release-1.0.5-8652C7?style=flat-square" alt="Версия 1.0.5">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-238357?style=flat-square" alt="Лицензия MIT"></a>
</p>

## Быстрый старт

Эта ветка собирает **Project Gambling 1.0.5** для **Minecraft 1.20.1** и **Forge**. Для Minecraft 1.21.1 есть [отдельная ветка](https://github.com/LockDoor3/ProjectE-Gambling/tree/NeoForge_1.21.1).

1. Скачай [Project Gambling с CurseForge][curseforge] и [ProjectE PE1.0.1][projecte].
2. Положи оба JAR в папку `mods/` профиля **Minecraft 1.20.1**, **Forge** и **Java 17**.
3. Открой **стол** или **планшет трансмутации** и нажми **«Азартные игры»**.

Подробности для одиночной игры, выделенного сервера и обновления со старой сборки есть в [инструкции по установке](docs/INSTALL.ru.md).

> Все ставки и выплаты используют только внутриигровой EMC.

## Мини-игры

| Режим | Как играть |
| --- | --- |
| **Краш** | Множитель растёт. Забери выплату до обвала или задай множитель для автовывода. |
| **Рулетка** | Выбери чётное, нечётное, ноль или одну из трёх дюжин. Когда лента остановится, появятся выпавшее число и чистый итог ставки. |
| **Апгрейдер** | Укажи желаемую выплату и посмотри шанс успеха. Можно выбрать готовый множитель или процент. |
| **Сапёр** | Выстави от 1 до 24 мин на поле 5×5. Открывай безопасные клетки для роста множителя и забери выплату, пока не попалась мина. Автооткрытие выбирает по одной клетке за раз. |
| **Кейсы** | Выбери одну из трёх сложностей и открой кейс за EMC. Множители и вероятности перечислены в [таблице восьми наград](docs/CASES.md) на английском. |
| **Слоты** | Шесть барабанов, 51 линия, каскады, Sticky Wild, бонус и супербонус. Купленный бонус можно повторить через подтверждение. [Правила Slots](docs/SLOTS.md) на английском. |
| **Лотерея** | Найди одинаковые предметы в «Счастливом билете» или открой пять клеток «Карты сокровищ». Частично стёртый билет можно продолжить. [Правила лотереи](docs/LOTTERY.md#лотерея). |
| **Plinko** | Выбери от 8 до 16 рядов и запусти один шарик или подтверди сброс 100 шариков по цене 99. [Таблицы выплат](docs/PLINKO.md). |

## История, настройки и языки

- **История и статистика.** До 100 последних раундов на игру и до 800 в общем списке. Статистика за всё время включает оборот, общую сумму выплат, чистый итог и процент побед. Из истории можно открыть завершённые билеты Лотереи и результаты Plinko.
- **Сокращения EMC.** Суффиксы K, M, B и T можно сочетать в любом порядке. Например, `1kk` = `1m`, а `1km` = `1b`. Поддерживаются кириллица и дробный ввод.
- **Настройки.** Доступны пять тем, настройка качества графики и полноэкранный режим. Можно менять длительность прокрутки рулетки и апгрейдера, регулировать громкость звуков и отдельно отключать звук прокрутки кейсов. Язык интерфейса берётся из настроек Minecraft.

Поддерживаются 15 языков, включая русский, английский, украинский, немецкий, французский, испанский, итальянский, польский, чешский, турецкий, бразильский португальский, японский, корейский и две версии китайского.

## Документация

| Раздел | Что внутри |
| --- | --- |
| [Установка](docs/INSTALL.ru.md) | Скачивание, версии, настройка клиента и сервера |
| [Руководство по игре](GUIDE.md) | Правила, управление, ввод ставок и настройки сервера · EN |
| [Список изменений](CHANGELOG.md) | Изменения в версиях Forge и NeoForge · EN |
| [Сторонние материалы](THIRD-PARTY.md) | Сведения об аудио и зависимостях · EN |

### Для разработчиков

Используй Java 17. Положи `ProjectE-1.20.1-PE1.0.1.jar` в `libs/`. Выполни `.\gradlew.bat clean build` в PowerShell или `./gradlew clean build` в Linux и macOS. JAR появится в `build/libs/`. Сборка проверяет игровые правила и ключи переводов.

Код распространяется по [лицензии MIT](LICENSE). Автор — **SSS_Loc**. Project Gambling — независимый неофициальный аддон для ProjectE. Проект не связан с разработчиками ProjectE.

[curseforge]: https://www.curseforge.com/minecraft/mc-mods/projecte-gambling
[projecte]: https://www.curseforge.com/minecraft/mc-mods/projecte/files/4901949

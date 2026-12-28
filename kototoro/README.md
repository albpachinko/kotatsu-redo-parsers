# Kotatsu-Redo для Kototoro

База [Kotatsu-Redo/kotatsu-parsers-redo](https://github.com/Kotatsu-Redo/kotatsu-parsers-redo/commit/df7873874d7cd28e4a7e3142ac2c930afdbd4bab). Ліцензія в LICENSE. Зміни від 28.12.2026 стосуються [Kototoro #1296](https://github.com/Kototoro-app/Kototoro/issues/1296).

У GroupleParser.getPages порівнюються назви джерел. Коли Kototoro загортає те саме джерело у PluginMangaSource, новий парсер не потрібен. Для іншого сайту створюється парсер призначення. Якщо його ідентифікатор відрізняється від запитаного, обробка зупиняється до повторного виклику getPages.

## Перевірка

GroupleCheck.kt викликає фабрику скомпільованого плагіна. Тестовий клієнт OkHttp повертає фіксовану HTML-сторінку. Перевіряються прямий і загорнутий варіанти для SeiManga, MintManga, ReadManga, Usagi, SelfManga, AllHentai, а також міжсайтовий перехід і помилковий вибір цільового парсера. Повторне створення парсера переривається лічильником.

На пристрої перевір відкриття раніше проблемного розділу саме з JAR. Перейди на наступну сторінку. Перевір інші джерела Grouple та збереження прогресу. Збережи резервну копію бібліотеки перед заміною пакета. Автоматичне оновлення зі стандартного репозиторію може замінити локальну збірку.

## Збірка з Git

Потрібні Linux, Bash, JDK 17, Kotlin CLI 2.2.x, Python 3.10+, Android SDK з платформою 34, build-tools і змінною ANDROID_HOME. Запусти з кореня робочої копії після коміту змін.

```bash
bash kototoro/build.sh
```

Скрипт бере HEAD, адаптує тимчасову копію до API Kototoro через [k-parsers-r](https://github.com/skepsun/k-parsers-r/commit/40c2f4a5fcef9b5098d39c49e84d75ca13292b32), перевіряє ABI та логіку перенаправлень і створює kototoro/out/Kotatsu-Redo-Grouple.jar з classes.dex. Доступ до GitHub і репозиторіїв залежностей потрібен під час збирання. Початкові сценарії GitHub Actions перенесено до upstream-workflows, щоб приватна копія не запускала публікацію та сповіщення оригінального проєкту.

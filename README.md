# LinguaLearn: мобільний застосунок для вивчення іноземних мов

Курсова робота з дисципліни «Розробка програмного забезпечення мобільних пристроїв».
Виконав: Лях Вадим Олександрович, група ТВ-33. КПІ ім. Ігоря Сікорського, 2026.

## Можливості
- Курси англійської, німецької та іспанської мов (уроки A1–B1, слова з транскрипцією і прикладами).
- Граматика: 12 тем (to be, Present Simple, артиклі, Past Simple, Present Perfect, порядок слів у німецькій, ser/estar тощо) з поясненням правила і прикладами.
- 7 типів вправ: вибір перекладу, вибір слова, введення перекладу, аудіювання (синтез мовлення), вимова (розпізнавання мовлення), **побудова речення зі слів** (за перекладом або на слух) і **вибір граматичної форми** для пропуску.
- Картки для запам'ятовування слів, тест визначення рівня (A1/A2/B1).
- Перекладач (MyMemory API) зі словником (Free Dictionary API), озвученням і голосовим вводом.
- Особистий словник з інтервальним повторенням (система Лейтнера).
- Статистика: XP, щоденна ціль, серія днів, точність, графік за 7 днів.
- Реєстрація/вхід (JWT), синхронізація прогресу з сервером, повноцінна робота офлайн.

## Структура
| Модуль | Опис |
|---|---|
| `app/` | Android-застосунок: Kotlin, Jetpack Compose, Material 3, MVVM, Room, DataStore, Retrofit, Navigation |
| `server/` | REST-сервер: Ktor, Exposed, H2/PostgreSQL, JWT, BCrypt |
| `shared/` | Спільний Kotlin-код: DTO, навчальний контент (слова і граматика), алгоритми статистики, перевірки відповідей і порядку слів |
| `docs/` | Діаграми (PlantUML) та опис API |

## Запуск
### Сервер
```bash
./gradlew :server:run            # http://localhost:8080, БД H2 у server/data/
./gradlew :server:test           # тести API
```
З PostgreSQL у Docker:
```bash
./gradlew :server:buildFatJar
cd server && docker compose up --build
```
Змінні оточення: `PORT`, `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`.

### Застосунок
Відкрити проєкт у Android Studio (Koala 2024.1 або новіше), запустити конфігурацію `app` на емуляторі.
Адреса сервера за замовчуванням `http://10.0.2.2:8080/` (комп'ютер-хост для емулятора);
на реальному телефоні змінити її в «Профіль → Сервер» на `http://<IP комп'ютера>:8080/`.
Без сервера застосунок працює офлайн з вбудованим контентом.

```bash
./gradlew :app:assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest :shared:test :server:test
```

## REST API
| Метод | Шлях | Опис |
|---|---|---|
| GET | `/health` | перевірка стану |
| POST | `/api/auth/register` | реєстрація → JWT |
| POST | `/api/auth/login` | вхід → JWT |
| GET | `/api/me` | поточний користувач (JWT) |
| GET | `/api/courses` | список курсів |
| GET | `/api/courses/{code}/lessons?words=true` | уроки курсу зі словами |
| GET | `/api/lessons/{id}` | урок |
| GET | `/api/courses/{code}/grammar` | граматичні теми курсу з прикладами і вправами |
| GET | `/api/grammar/{id}` | одна граматична тема |
| GET | `/api/courses/{code}/placement` | питання тесту рівня |
| POST | `/api/progress/sync` | відправка результатів (JWT, ідемпотентно) |
| GET | `/api/progress/results` | історія результатів (JWT) |
| GET | `/api/progress/stats?tz=120&days=7` | статистика (JWT) |

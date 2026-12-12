# Calendar Sync Server

REST-сервер синхронізації подій і задач для Android-додатка «Календар».
Python 3 + FastAPI + SQLite (файл `calendar.db`, окремий сервер БД не потрібен).

## Запуск (лише локально)

```powershell
cd server
python -m pip install -r requirements.txt
python -m uvicorn main:app --host 127.0.0.1 --port 8000
```

- Документація API (Swagger): http://127.0.0.1:8000/docs
- Перевірка стану: http://127.0.0.1:8000/health
- З емулятора Android сервер доступний за адресою `http://10.0.2.2:8000/`.

## Автентифікація

Усі ендпоінти `/events` і `/tasks` вимагають заголовок `X-API-Key`.
Ключ **не зберігається в git** і не має значення за замовчуванням: без нього сервер не стартує.

1. Згенеруйте ключ: `python -c "import secrets; print(secrets.token_urlsafe(32))"`
2. Сервер: скопіюйте `.env.example` у `.env` (у `.gitignore`) і вставте ключ у `CALENDAR_API_KEY=`
   (або задайте змінну середовища `CALENDAR_API_KEY`).
3. Додаток: додайте той самий ключ у `local.properties` (у корені, теж у `.gitignore`):
   `calendar.apiKey=<ключ>`.

Увага: ключ вшивається в APK, тому це захист лише для розробки. Хешувати його в клієнті
безглуздо: сервер отримує саме ключ, і хеш став би новим ключем.
## Ендпоінти

| Метод | Шлях | Опис |
|---|---|---|
| GET | `/events[?date=YYYY-MM-DD]` | список подій |
| GET | `/events/{id}` | одна подія |
| POST | `/events` | створити (201) |
| PUT | `/events/{id}` | оновити |
| DELETE | `/events/{id}` | видалити (204) |
| GET/POST/PUT/DELETE | `/tasks...` | те саме для задач (`isDone` — булеве поле) |

## Журнал і діагностика

Кожен запит пишеться в журнал (метод, шлях, код, час); заголовки й тіла не логуються.
Відповідь містить заголовок `X-Process-Time-Ms`. Помилки SQLite клієнту повертаються як
`500 {"detail":"Database error"}`, деталі лише в журналі.

## Тести

```powershell
python -m pytest -q   # 14 тестів
```

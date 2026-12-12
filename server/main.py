"""REST-сервер синхронізації для додатка «Календар» (FastAPI + SQLite).

Запуск (тільки локально):  uvicorn main:app --host 127.0.0.1 --port 8000
Документація API:          http://127.0.0.1:8000/docs
"""
import logging
import os
import secrets
import sqlite3
import time
from contextlib import asynccontextmanager
from datetime import date as Date
from typing import List, Optional

from fastapi import Depends, FastAPI, Header, HTTPException, Request, Response, status
from fastapi.responses import JSONResponse

import database
from schemas import EventIn, EventOut, TaskIn, TaskOut

def _load_dotenv() -> None:
    """Мінімальне читання server/.env (файл у .gitignore); змінні середовища мають пріоритет."""
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".env")
    if not os.path.isfile(path):
        return
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if line and not line.startswith("#") and "=" in line:
                key, value = line.split("=", 1)
                os.environ.setdefault(key.strip(), value.strip())


_load_dotenv()
# Ключ обов'язковий і не має значення за замовчуванням: без нього сервер не стартує.
API_KEY = os.environ.get("CALENDAR_API_KEY", "")
if len(API_KEY) < 16:
    raise RuntimeError(
        "CALENDAR_API_KEY is not set or too short (min 16 chars). "
        "Create server/.env, see server/.env.example"
    )


def require_api_key(x_api_key: Optional[str] = Header(default=None)) -> None:
    """Проста автентифікація: ключ у заголовку X-API-Key."""
    if x_api_key is None or not secrets.compare_digest(x_api_key, API_KEY):
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Invalid or missing API key")


@asynccontextmanager
async def lifespan(_: FastAPI):
    database.init_db()
    yield


app = FastAPI(title="Calendar Sync API", version="1.0", lifespan=lifespan)

logger = logging.getLogger("calendar.api")
if not logging.getLogger().handlers:
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")


@app.middleware("http")
async def log_requests(request: Request, call_next):
    """Журнал запитів: метод, шлях, код відповіді, час обробки. Заголовки (ключ) не логуються."""
    started = time.perf_counter()
    response = await call_next(request)
    elapsed_ms = (time.perf_counter() - started) * 1000
    response.headers["X-Process-Time-Ms"] = f"{elapsed_ms:.1f}"
    logger.info("%s %s -> %d (%.1f ms)", request.method, request.url.path,
                response.status_code, elapsed_ms)
    return response


@app.exception_handler(sqlite3.Error)
async def database_error_handler(request: Request, exc: sqlite3.Error):
    """Помилка БД не повинна розкривати деталі клієнту: деталі лише в журналі."""
    logger.exception("Database error on %s %s", request.method, request.url.path)
    return JSONResponse(status_code=500, content={"detail": "Database error"})


@app.get("/health")
def health() -> dict:
    return {"status": "ok"}


# ---------------------------- Events ----------------------------

def _event(row) -> EventOut:
    return EventOut(
        id=row["id"], title=row["title"], date=row["date"],
        time=row["time"], description=row["description"],
    )


@app.get("/events", response_model=List[EventOut], dependencies=[Depends(require_api_key)])
def list_events(date: Optional[Date] = None):
    with database.get_connection() as conn:
        if date is None:
            rows = conn.execute("SELECT * FROM events ORDER BY date, time").fetchall()
        else:
            rows = conn.execute(
                "SELECT * FROM events WHERE date = ? ORDER BY time", (date.isoformat(),)
            ).fetchall()
    return [_event(r) for r in rows]


@app.get("/events/{event_id}", response_model=EventOut, dependencies=[Depends(require_api_key)])
def get_event(event_id: int):
    with database.get_connection() as conn:
        row = conn.execute("SELECT * FROM events WHERE id = ?", (event_id,)).fetchone()
    if row is None:
        raise HTTPException(404, "Event not found")
    return _event(row)


@app.post("/events", response_model=EventOut, status_code=201, dependencies=[Depends(require_api_key)])
def create_event(body: EventIn):
    with database.get_connection() as conn:
        cur = conn.execute(
            "INSERT INTO events (title, date, time, description) VALUES (?, ?, ?, ?)",
            (body.title, body.date.isoformat(), body.time.isoformat(), body.description),
        )
        new_id = cur.lastrowid
    return EventOut(id=new_id, **body.model_dump())


@app.put("/events/{event_id}", response_model=EventOut, dependencies=[Depends(require_api_key)])
def update_event(event_id: int, body: EventIn):
    with database.get_connection() as conn:
        cur = conn.execute(
            "UPDATE events SET title = ?, date = ?, time = ?, description = ? WHERE id = ?",
            (body.title, body.date.isoformat(), body.time.isoformat(), body.description, event_id),
        )
        if cur.rowcount == 0:
            raise HTTPException(404, "Event not found")
    return EventOut(id=event_id, **body.model_dump())


@app.delete("/events/{event_id}", status_code=204, dependencies=[Depends(require_api_key)])
def delete_event(event_id: int):
    with database.get_connection() as conn:
        cur = conn.execute("DELETE FROM events WHERE id = ?", (event_id,))
        if cur.rowcount == 0:
            raise HTTPException(404, "Event not found")
    return Response(status_code=204)


# ----------------------------- Tasks -----------------------------

def _task(row) -> TaskOut:
    return TaskOut(id=row["id"], title=row["title"], date=row["date"], isDone=bool(row["is_done"]))


@app.get("/tasks", response_model=List[TaskOut], response_model_by_alias=True,
         dependencies=[Depends(require_api_key)])
def list_tasks(date: Optional[Date] = None):
    with database.get_connection() as conn:
        if date is None:
            rows = conn.execute("SELECT * FROM tasks ORDER BY date, id").fetchall()
        else:
            rows = conn.execute(
                "SELECT * FROM tasks WHERE date = ? ORDER BY id", (date.isoformat(),)
            ).fetchall()
    return [_task(r) for r in rows]


@app.get("/tasks/{task_id}", response_model=TaskOut, dependencies=[Depends(require_api_key)])
def get_task(task_id: int):
    with database.get_connection() as conn:
        row = conn.execute("SELECT * FROM tasks WHERE id = ?", (task_id,)).fetchone()
    if row is None:
        raise HTTPException(404, "Task not found")
    return _task(row)


@app.post("/tasks", response_model=TaskOut, status_code=201, dependencies=[Depends(require_api_key)])
def create_task(body: TaskIn):
    with database.get_connection() as conn:
        cur = conn.execute(
            "INSERT INTO tasks (title, date, is_done) VALUES (?, ?, ?)",
            (body.title, body.date.isoformat(), int(body.is_done)),
        )
        new_id = cur.lastrowid
    return TaskOut(id=new_id, title=body.title, date=body.date, isDone=body.is_done)


@app.put("/tasks/{task_id}", response_model=TaskOut, dependencies=[Depends(require_api_key)])
def update_task(task_id: int, body: TaskIn):
    with database.get_connection() as conn:
        cur = conn.execute(
            "UPDATE tasks SET title = ?, date = ?, is_done = ? WHERE id = ?",
            (body.title, body.date.isoformat(), int(body.is_done), task_id),
        )
        if cur.rowcount == 0:
            raise HTTPException(404, "Task not found")
    return TaskOut(id=task_id, title=body.title, date=body.date, isDone=body.is_done)


@app.delete("/tasks/{task_id}", status_code=204, dependencies=[Depends(require_api_key)])
def delete_task(task_id: int):
    with database.get_connection() as conn:
        cur = conn.execute("DELETE FROM tasks WHERE id = ?", (task_id,))
        if cur.rowcount == 0:
            raise HTTPException(404, "Task not found")
    return Response(status_code=204)

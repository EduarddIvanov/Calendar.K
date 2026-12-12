import os
import tempfile

import pytest
from fastapi.testclient import TestClient

_tmp = tempfile.NamedTemporaryFile(suffix=".db", delete=False)
_tmp.close()
os.environ["CALENDAR_DB_PATH"] = _tmp.name
os.environ["CALENDAR_API_KEY"] = "test-key-0123456789"

import database  # noqa: E402
from main import app  # noqa: E402

H = {"X-API-Key": "test-key-0123456789"}


@pytest.fixture()
def client():
    with TestClient(app) as c:
        yield c


def test_health_open(client):
    assert client.get("/health").json() == {"status": "ok"}


def test_requires_api_key(client):
    assert client.get("/events").status_code == 401
    assert client.get("/events", headers={"X-API-Key": "bad"}).status_code == 401


def test_event_crud(client):
    body = {"title": "Лекція", "date": "2026-12-01", "time": "10:30:00", "description": "ауд. 5"}
    r = client.post("/events", json=body, headers=H)
    assert r.status_code == 201
    eid = r.json()["id"]

    assert client.get(f"/events/{eid}", headers=H).json()["title"] == "Лекція"
    assert any(e["id"] == eid for e in client.get("/events?date=2026-12-01", headers=H).json())
    assert all(e["id"] != eid for e in client.get("/events?date=2026-12-02", headers=H).json())

    body["title"] = "Семінар"
    assert client.put(f"/events/{eid}", json=body, headers=H).json()["title"] == "Семінар"

    assert client.delete(f"/events/{eid}", headers=H).status_code == 204
    assert client.get(f"/events/{eid}", headers=H).status_code == 404
    assert client.delete(f"/events/{eid}", headers=H).status_code == 404


def test_event_validation(client):
    r = client.post("/events", json={"title": "   ", "date": "2026-12-01", "time": "10:00:00"}, headers=H)
    assert r.status_code == 422
    r = client.post("/events", json={"title": "x", "date": "not-a-date", "time": "10:00:00"}, headers=H)
    assert r.status_code == 422


def test_task_crud_uses_camel_case(client):
    r = client.post("/tasks", json={"title": "Здати курсову", "date": "2026-12-05", "isDone": False}, headers=H)
    assert r.status_code == 201
    t = r.json()
    assert t["isDone"] is False
    tid = t["id"]

    r = client.put(f"/tasks/{tid}", json={"title": "Здати курсову", "date": "2026-12-05", "isDone": True}, headers=H)
    assert r.json()["isDone"] is True
    assert client.get(f"/tasks/{tid}", headers=H).json()["isDone"] is True
    assert any(x["id"] == tid for x in client.get("/tasks?date=2026-12-05", headers=H).json())

    assert client.delete(f"/tasks/{tid}", headers=H).status_code == 204
    assert client.get(f"/tasks/{tid}", headers=H).status_code == 404


def test_task_blank_title_rejected(client):
    r = client.post("/tasks", json={"title": "", "date": "2026-12-05"}, headers=H)
    assert r.status_code == 422


# ---------------- Розділ 9-10: обробка запитів і взаємодія з БД ----------------

def test_update_and_delete_missing_return_404(client):
    ev = {"title": "x", "date": "2026-12-01", "time": "10:00:00"}
    assert client.put("/events/999999", json=ev, headers=H).status_code == 404
    assert client.delete("/events/999999", headers=H).status_code == 404
    tk = {"title": "x", "date": "2026-12-01", "isDone": False}
    assert client.put("/tasks/999999", json=tk, headers=H).status_code == 404
    assert client.delete("/tasks/999999", headers=H).status_code == 404


def test_events_sorted_by_date_then_time(client):
    for d, t in [("2031-01-02", "09:00:00"), ("2031-01-01", "15:00:00"), ("2031-01-01", "08:00:00")]:
        client.post("/events", json={"title": f"{d} {t}", "date": d, "time": t}, headers=H)
    mine = [e["title"] for e in client.get("/events", headers=H).json() if e["date"].startswith("2031-01")]
    assert mine == ["2031-01-01 08:00:00", "2031-01-01 15:00:00", "2031-01-02 09:00:00"]


def test_sql_injection_is_treated_as_data(client):
    evil = "x'); DROP TABLE events;--"
    r = client.post("/events", json={"title": evil, "date": "2026-12-01", "time": "10:00:00"}, headers=H)
    assert r.status_code == 201 and r.json()["title"] == evil
    assert client.get("/events", headers=H).status_code == 200      # таблиця на місці
    assert client.get("/events?date=2026-12-01' OR '1'='1", headers=H).status_code == 422


def test_field_length_limits(client):
    long_title = "a" * 201
    r = client.post("/events", json={"title": long_title, "date": "2026-12-01", "time": "10:00:00"}, headers=H)
    assert r.status_code == 422
    r = client.post("/events", json={"title": "ok", "date": "2026-12-01", "time": "10:00:00",
                                     "description": "d" * 2001}, headers=H)
    assert r.status_code == 422


def test_title_is_trimmed_and_time_normalized(client):
    r = client.post("/events", json={"title": "  Зустріч  ", "date": "2026-12-01", "time": "10:30"}, headers=H)
    assert r.status_code == 201
    assert r.json()["title"] == "Зустріч"
    assert r.json()["time"] == "10:30:00"


def test_sync_scenario_create_update_delete(client):
    """Сценарій, який виконує SyncManager: POST -> PUT -> повторний GET -> DELETE."""
    created = client.post("/tasks", json={"title": "Sync", "date": "2026-12-10", "isDone": False}, headers=H).json()
    client.put(f"/tasks/{created['id']}", json={"title": "Sync", "date": "2026-12-10", "isDone": True}, headers=H)
    listed = {t["id"]: t for t in client.get("/tasks", headers=H).json()}
    assert listed[created["id"]]["isDone"] is True
    assert client.delete(f"/tasks/{created['id']}", headers=H).status_code == 204
    assert created["id"] not in {t["id"] for t in client.get("/tasks", headers=H).json()}


def test_process_time_header_present(client):
    r = client.get("/health")
    assert float(r.headers["X-Process-Time-Ms"]) >= 0


def test_database_error_hides_details(client, monkeypatch):
    import sqlite3

    def boom():
        raise sqlite3.OperationalError("secret path C:/db/calendar.db is locked")

    monkeypatch.setattr(database, "get_connection", boom)   # після старту сервера
    r = client.get("/events", headers=H)
    assert r.status_code == 500
    assert r.json() == {"detail": "Database error"}
    assert "secret" not in r.text

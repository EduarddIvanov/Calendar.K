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

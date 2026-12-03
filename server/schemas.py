"""Pydantic-схеми (DTO) запитів та відповідей REST API."""
from datetime import date as Date, time as Time

from pydantic import BaseModel, Field, field_validator


class EventIn(BaseModel):
    title: str = Field(..., max_length=200)
    date: Date
    time: Time
    description: str = Field("", max_length=2000)

    @field_validator("title")
    @classmethod
    def title_not_blank(cls, v: str) -> str:
        if not v.strip():
            raise ValueError("title must not be blank")
        return v.strip()


class EventOut(EventIn):
    id: int


class TaskIn(BaseModel):
    title: str = Field(..., max_length=200)
    date: Date
    is_done: bool = Field(False, alias="isDone")

    model_config = {"populate_by_name": True}

    @field_validator("title")
    @classmethod
    def title_not_blank(cls, v: str) -> str:
        if not v.strip():
            raise ValueError("title must not be blank")
        return v.strip()


class TaskOut(TaskIn):
    id: int

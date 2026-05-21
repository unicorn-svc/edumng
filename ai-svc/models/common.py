from typing import Any, Generic, Optional, TypeVar

from pydantic import BaseModel, Field

T = TypeVar("T")


class ApiResponse(BaseModel, Generic[T]):
    """공통 응답 래퍼"""

    success: bool
    data: Optional[T] = None
    error: Optional["ErrorResponse"] = None
    correlation_id: Optional[str] = None


class ErrorResponse(BaseModel):
    """에러 응답"""

    code: str
    message: str
    detail: Optional[Any] = None
    correlation_id: Optional[str] = None

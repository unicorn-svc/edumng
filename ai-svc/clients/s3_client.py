"""S3 호환(오브젝트 스토리지) 클라이언트 — MinIO/AWS S3 모두 지원."""
from __future__ import annotations

import io
import logging

import boto3
from botocore.client import Config

from config import settings

logger = logging.getLogger(__name__)


def _client():
    return boto3.client(
        "s3",
        endpoint_url=settings.s3_endpoint_url,
        aws_access_key_id=settings.s3_access_key,
        aws_secret_access_key=settings.s3_secret_key,
        region_name=settings.s3_region,
        config=Config(signature_version="s3v4"),
    )


def download_bytes(object_key: str) -> bytes:
    """S3 객체를 메모리에 다운로드. 실패 시 예외."""
    buf = io.BytesIO()
    _client().download_fileobj(settings.s3_bucket, object_key, buf)
    buf.seek(0)
    return buf.read()


def upload_bytes(object_key: str, data: bytes, content_type: str = "application/octet-stream") -> str:
    """바이트 데이터를 S3에 업로드. object_key 반환."""
    _client().put_object(
        Bucket=settings.s3_bucket,
        Key=object_key,
        Body=data,
        ContentType=content_type,
    )
    return object_key


def ensure_bucket() -> None:
    """버킷 부재 시 생성 (개발 환경)."""
    s3 = _client()
    try:
        s3.head_bucket(Bucket=settings.s3_bucket)
    except Exception:
        logger.info("Creating bucket: %s", settings.s3_bucket)
        s3.create_bucket(Bucket=settings.s3_bucket)

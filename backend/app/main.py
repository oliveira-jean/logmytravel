"""
LogMyTravel Backend
Ponto de entrada da aplicação FastAPI.
"""

from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI, HTTPException, status
from sqlalchemy import text
from sqlalchemy.exc import SQLAlchemyError
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.database import engine, get_db


@asynccontextmanager
async def lifespan(app: FastAPI):
    """
    Gerencia os recursos durante o ciclo de vida da aplicação.
    """
    yield

    # Libera as conexões do pool ao desligar a API.
    await engine.dispose()


app = FastAPI(
    title="LogMyTravel API",
    description="Backend da plataforma LogMyTravel.",
    version="1.0.0",
    lifespan=lifespan,
)


@app.get("/health", tags=["Health"])
async def health_check() -> dict[str, str]:
    """
    Verifica se a aplicação está operacional.
    Não depende da disponibilidade do banco.
    """
    return {
        "status": "healthy",
        "service": "logmytravel-api",
    }


@app.get("/health/ready", tags=["Health"])
async def readiness_check(
    db: AsyncSession = Depends(get_db),
) -> dict[str, str]:
    """
    Verifica se a API consegue consultar o PostgreSQL.
    """
    try:
        await db.execute(text("SELECT 1"))

        return {
            "status": "ready",
            "service": "logmytravel-api",
            "database": "connected",
        }

    except SQLAlchemyError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Database unavailable",
        ) from exc

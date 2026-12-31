"""
Infraestrutura de conexão com PostgreSQL.
Utiliza SQLAlchemy 2 com operações assíncronas.
"""

from collections.abc import AsyncGenerator

from sqlalchemy.ext.asyncio import (
    AsyncSession,
    async_sessionmaker,
    create_async_engine,
)

from app.core.config import settings


# Engine compartilhada pela aplicação.
# pool_pre_ping verifica conexões antes de reutilizá-las.
engine = create_async_engine(
    settings.DATABASE_URL,
    echo=False,
    pool_pre_ping=True,
)


# Fábrica de sessões assíncronas.
# Cada requisição poderá receber sua própria sessão.
AsyncSessionLocal = async_sessionmaker(
    bind=engine,
    class_=AsyncSession,
    expire_on_commit=False,
)


async def get_db() -> AsyncGenerator[AsyncSession, None]:
    """
    Fornece uma sessão de banco de dados por requisição.

    A sessão é fechada automaticamente ao finalizar
    o processamento da requisição.
    """
    async with AsyncSessionLocal() as session:
        yield session

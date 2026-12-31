"""
Configurações centrais do LogMyTravel Backend.
"""

from functools import lru_cache

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """
    Configurações carregadas das variáveis de ambiente.
    """

    model_config = SettingsConfigDict(
        case_sensitive=True,
        extra="ignore",
    )

    API_PORT: int = 8000

    DATABASE_URL: str


@lru_cache
def get_settings() -> Settings:
    """
    Mantém uma única instância das configurações.
    """
    return Settings()


settings = get_settings()

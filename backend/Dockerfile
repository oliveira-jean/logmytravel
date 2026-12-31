# ==========================================
# LogMyTravel Backend
# Python 3.12
# ==========================================

FROM python:3.12-slim

# Evita arquivos .pyc e mantém logs visíveis
ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1

# Diretório de trabalho
WORKDIR /app

# Instala dependências primeiro para aproveitar cache
COPY requirements.txt .

RUN pip install --no-cache-dir -r requirements.txt

# Copia o código da aplicação
COPY app/ ./app/

# Executa como usuário sem privilégios de root
RUN useradd --create-home appuser \
    && chown -R appuser:appuser /app

USER appuser

# Porta da API
EXPOSE 8000

# Inicialização do servidor
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]

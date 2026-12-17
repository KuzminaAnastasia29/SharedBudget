import os
import psycopg2
from psycopg2.extras import RealDictCursor
from dotenv import load_dotenv

load_dotenv()

DATABASE_URL = os.getenv(
    "DATABASE_URL",
    "postgresql://postgres:nastya2901@localhost:5432/shared_budget"
)


def get_db_connection():
    """Створює підключення до PostgreSQL із поверненням рядків у вигляді словників."""
    conn = psycopg2.connect(DATABASE_URL, cursor_factory=RealDictCursor)
    return conn


def get_db():
    """Генератор залежності FastAPI для безпечного відкриття та закриття з'єднання."""
    conn = get_db_connection()
    try:
        yield conn
    finally:
        conn.close()
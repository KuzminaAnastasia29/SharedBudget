# SharedBudget — Мобільний додаток для спільного бюджету

Курсова робота з розробки мобільного додатка на платформі **Android (Kotlin + Jetpack Compose)** з підтримкою автоматичної конвертації валют через **API НБУ** та серверною базою даних **PostgreSQL**.

## Стек технологій
* **Mobile:** Kotlin, Jetpack Compose (Material Design 3), MVVM, Room (SQLite)
* **Backend / DB:** REST API, PostgreSQL (`database/schema.sql`)
* **Зовнішнє API:** API курсів валют Національного банку України (НБУ)

## Статус виконання (Розділи 1–8)
- [x] **Розділ 1:** Спроектовано архітектуру MVVM, створено діаграми компонентів, послідовності та класів (`docs/diagrams.md`).
- [x] **Розділ 2:** Розроблено структуру меню (Bottom Navigation Bar + FAB) та граф навігації (`docs/diagrams.md`).
- [x] **Розділ 3:** Реалізовано тему Material 3 (`ui/theme/Theme.kt`) та стилізовані UI-компоненти (`ui/components/TransactionItem.kt`).
- [x] **Розділ 4:** Реалізовано моделі даних Room (`BudgetEntities.kt`), мережеві DTO (`BudgetDtos.kt`) та схему PostgreSQL (`database/schema.sql`).
- [x] **Розділ 5:** Реалізовано мережевий шар Retrofit (`BudgetApiService.kt`), репозиторій (`BudgetRepository.kt`) та `BudgetViewModel.kt`.
- [x] **Розділ 6:** Реалізовано локальну БД Room (`BudgetDao.kt`, `AppDatabase.kt`) та ER-діаграму PostgreSQL.
- [x] **Розділ 7:** Інтегровано API курсів валют НБУ (`NetworkModule.kt`) та сервіс автоконвертації (`CurrencyConverter.kt`).
- [x] **Розділ 8:** Спроектовано серверну архітектуру FastAPI + PostgreSQL (`backend/app/database.py`, `schemas.py`, `requirements.txt`).
- [x] Розділ 9: Реалізовано обробники REST API, SQL-взаємодію та серверний сервіс конвертації (routers.py, services.py, main.py).
- [x] Розділ 10: Проведено модульне та інтеграційне тестування системи (backend/tests/test_api.py, Swagger UI).

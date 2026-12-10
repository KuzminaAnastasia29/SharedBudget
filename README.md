# SharedBudget — Мобільний додаток для спільного бюджету

Курсова робота з розробки мобільного додатка на платформі **Android (Kotlin + Jetpack Compose)** з підтримкою автоматичної конвертації валют через **API НБУ** та серверною базою даних **PostgreSQL**.

## Стек технологій
* **Mobile:** Kotlin, Jetpack Compose (Material Design 3), MVVM, Room (SQLite)
* **Backend / DB:** REST API, PostgreSQL (`database/schema.sql`)
* **Зовнішнє API:** API курсів валют Національного банку України (НБУ)

## Статус виконання (Розділи 1–4)
- [x] **Розділ 1:** Спроектовано архітектуру MVVM, створено діаграми компонентів, послідовності та класів (`docs/diagrams.md`).
- [x] **Розділ 2:** Розроблено структуру меню (Bottom Navigation Bar + FAB) та граф навігації (`docs/diagrams.md`).
- [x] **Розділ 3:** Реалізовано тему Material 3 (`ui/theme/Theme.kt`) та стилізовані UI-компоненти (`ui/components/TransactionItem.kt`).
- [x] **Розділ 4:** Реалізовано моделі даних для локальної БД Room (`BudgetEntities.kt`), мережеві DTO та мапери (`BudgetDtos.kt`), а також схему PostgreSQL (`database/schema.sql`).
- [ ] **Розділи 5–10:** У розробці.
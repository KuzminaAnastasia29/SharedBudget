# Архітектурні діаграми (SharedBudget)

## 1. Діаграма компонентів

```mermaid
flowchart TB
    subgraph AndroidApp["Мобільний додаток (Android Studio / Kotlin)"]
        UI["UI Layer (Jetpack Compose)"]
        VM["ViewModel Layer (StateFlow)"]
        Repo["Repository Layer"]
        LocalDB[("Local Cache (Room / SQLite)")]
        Retrofit["Network Client (Retrofit)"]
    end

    subgraph Backend["Серверна частина"]
        API["REST API Server"]
        PG[("PostgreSQL Database")]
    end

    subgraph External["Зовнішні сервіси"]
        NBU["API курсів валют (НБУ)"]
    end

    UI <-->|Стан UI / Події користувача| VM
    VM <-->|Виклик методів| Repo
    Repo <-->|Кешування / Офлайн-доступ| LocalDB
    Repo <-->|Асинхронні запити| Retrofit
    Retrofit <-->|JSON / HTTPS| API
    API <-->|SQL-запити| PG
    API <-->|Оновлення курсів валют| NBU
    Retrofit -.->|Резервний запит курсу| NBU
```

---

## 2. Діаграма послідовності (додавання спільної витрати)

```mermaid
sequenceDiagram
    actor User as Користувач
    participant UI as AddExpenseScreen
    participant VM as BudgetViewModel
    participant Repo as BudgetRepository
    participant Server as Backend REST API
    participant PG as PostgreSQL DB
    participant NBU as API НБУ (Курси валют)
    participant Room as Local DB (Room)

    User->>UI: Вводить суму (100 EUR), категорію, опис
    UI->>VM: saveExpense(amount=100, currency="EUR", catId)
    VM->>Repo: createTransaction(requestDto)
    Repo->>Server: POST /api/groups/{id}/transactions

    Server->>PG: SELECT rate FROM currency_rates WHERE code='EUR'
    
    alt Курс застарів або відсутній
        Server->>NBU: GET /NBUStatService/v1/statdirectory/exchange?valcode=EUR&json
        NBU-->>Server: 200 OK (rate = 44.50)
        Server->>PG: UPSERT currency_rates (EUR, 44.50)
    end

    Server->>Server: converted_amount = 100 * 44.50 (4450 UAH)
    Server->>PG: INSERT INTO transactions (...)
    PG-->>Server: Повертає збережений запис
    Server-->>Repo: 201 Created (Transaction JSON)

    Repo->>Room: insertTransaction(transactionEntity)
    Room-->>Repo: Збережено в кеш
    Repo-->>VM: Result.Success(transaction)
    VM-->>UI: Оновлення StateFlow (новий баланс)
    UI-->>User: Відображення витрати (100 EUR / 4450 UAH)
```

---

## 3. Діаграма класів

```mermaid
classDiagram
    class User {
        +Int id
        +String username
        +String email
        +String avatarUrl
        +Date createdAt
        +joinGroup(inviteCode: String) Boolean
    }

    class BudgetGroup {
        +Int id
        +String title
        +String description
        +String baseCurrency
        +Double monthlyLimit
        +String inviteCode
        +calculateBalance() Double
        +isLimitExceeded() Boolean
    }

    class GroupMember {
        +Int groupId
        +Int userId
        +String role
        +Date joinedAt
    }

    class Transaction {
        +Int id
        +Int groupId
        +Int userId
        +Int categoryId
        +String type
        +Double amount
        +String currency
        +Double exchangeRate
        +Double convertedAmount
        +String note
        +Date transactionDate
        +convertToBase(rate: Double) Double
    }

    class Category {
        +Int id
        +Int groupId
        +String name
        +String type
        +String iconName
        +String colorHex
    }

    class SavingsGoal {
        +Int id
        +Int groupId
        +String title
        +Double targetAmount
        +Double currentAmount
        +Date deadline
        +getProgressPercent() Float
    }

    class CurrencyRate {
        +String currencyCode
        +Double rateToUah
        +Date updatedAt
        +isExpired() Boolean
    }

    User "1" -- "0..*" GroupMember : є учасником
    BudgetGroup "1" -- "1..*" GroupMember : включає
    BudgetGroup "1" *-- "0..*" Transaction : містить
    BudgetGroup "1" *-- "0..*" SavingsGoal : має цілі
    BudgetGroup "0..1" o-- "0..*" Category : має кастомні
    User "1" -- "0..*" Transaction : створює
    Category "1" -- "0..*" Transaction : класифікує
    Transaction ..> CurrencyRate : використовує курс
```

---

## 4. Схема навігації та структури меню

```mermaid
flowchart TD
    Start([Запуск додатка]) --> AuthCheck{Користувач авторизований?}
    
    AuthCheck -->|Ні| Login[Екран входу / Реєстрації]
    Login -->|Успіх| MainNav
    AuthCheck -->|Так| MainNav[Головний контейнер з Bottom Navigation Bar]

    subgraph BottomBar["Основне меню (Bottom Navigation)"]
        Tab1["1. Головна (Баланс і стрічка)"]
        Tab2["2. Аналітика (Графіки)"]
        Tab3["3. Цілі (Накопичення)"]
        Tab4["4. Групи та Профіль"]
    end

    MainNav --> Tab1
    MainNav --> Tab2
    MainNav --> Tab3
    MainNav --> Tab4

    Tab1 -.->|FAB '+'| AddTx[Екран додавання транзакції + Конвертер валют]
    Tab2 -.->|FAB '+'| AddTx

    Tab1 --> TxDetail[Деталі / Редагування транзакції]
    Tab1 --> SwitchGroup[Перемикач активної групи у TopBar]

    Tab2 --> CatDetail[Витрати за категорією]

    Tab3 --> CreateGoal[Створення / Поповнення цілі]

    Tab4 --> ManageGroup[Налаштування групи та інвайт-код]
    Tab4 --> ManageCat[Кастомні категорії]
    Tab4 --> Rates[Актуальні курси валют НБУ]
    Tab4 -->|Вихід| Login
```

## 5. ER-діаграма

```mermaid
erDiagram
    USERS ||--o{ GROUP_MEMBERS : "бере участь"
    BUDGET_GROUPS ||--|{ GROUP_MEMBERS : "містить"
    BUDGET_GROUPS ||--o{ TRANSACTIONS : "включає"
    BUDGET_GROUPS ||--o{ SAVINGS_GOALS : "має цілі"
    BUDGET_GROUPS ||--o{ CATEGORIES : "має кастомні"
    USERS ||--o{ TRANSACTIONS : "створює"
    CATEGORIES ||--o{ TRANSACTIONS : "класифікує"

    USERS {
        int id PK
        varchar username
        varchar email UK
        varchar password_hash
        timestamptz created_at
    }

    BUDGET_GROUPS {
        int id PK
        varchar title
        char base_currency
        numeric monthly_limit
        varchar invite_code UK
    }

    GROUP_MEMBERS {
        int group_id PK, FK
        int user_id PK, FK
        varchar role
    }

    CATEGORIES {
        int id PK
        int group_id FK
        varchar name
        varchar type
        char color_hex
    }

    TRANSACTIONS {
        int id PK
        int group_id FK
        int user_id FK
        int category_id FK
        varchar type
        numeric amount
        char currency
        numeric exchange_rate
        numeric converted_amount
        timestamptz transaction_date
    }

    SAVINGS_GOALS {
        int id PK
        int group_id FK
        varchar title
        numeric target_amount
        numeric current_amount
        date deadline
    }

    CURRENCY_RATES {
        char currency_code PK
        numeric rate_to_uah
        timestamptz updated_at
    }
```
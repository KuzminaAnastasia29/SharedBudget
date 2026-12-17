-- 1. Користувачі
CREATE TABLE users (
    id SERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    avatar_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Групи спільного бюджету (наприклад, "Сім'я", "Подорож у Карпати")
CREATE TABLE budget_groups (
    id SERIAL PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    description TEXT,
    base_currency CHAR(3) NOT NULL DEFAULT 'UAH',
    monthly_limit NUMERIC(12, 2) CHECK (monthly_limit >= 0),
    invite_code VARCHAR(16) NOT NULL UNIQUE,
    created_by INTEGER REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Учасники груп (зв'язок багато-до-багатьох + ролі)
CREATE TABLE group_members (
    group_id INTEGER NOT NULL REFERENCES budget_groups(id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL DEFAULT 'member' CHECK (role IN ('owner', 'admin', 'member')),
    joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (group_id, user_id)
);

-- 4. Категорії (якщо group_id IS NULL — це загальна системна категорія для всіх)
CREATE TABLE categories (
    id SERIAL PRIMARY KEY,
    group_id INTEGER REFERENCES budget_groups(id) ON DELETE CASCADE,
    name VARCHAR(50) NOT NULL,
    type VARCHAR(10) NOT NULL CHECK (type IN ('income', 'expense')),
    icon_name VARCHAR(50),
    color_hex CHAR(7) DEFAULT '#4CAF50'
);

-- 5. Транзакції (основна таблиця доходів і витрат)
CREATE TABLE transactions (
    id SERIAL PRIMARY KEY,
    group_id INTEGER NOT NULL REFERENCES budget_groups(id) ON DELETE CASCADE,
    user_id INTEGER REFERENCES users(id) ON DELETE SET NULL,
    category_id INTEGER REFERENCES categories(id) ON DELETE SET NULL,
    type VARCHAR(10) NOT NULL CHECK (type IN ('income', 'expense')),
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    currency CHAR(3) NOT NULL DEFAULT 'UAH',
    exchange_rate NUMERIC(10, 4) NOT NULL DEFAULT 1.0000 CHECK (exchange_rate > 0),
    converted_amount NUMERIC(12, 2) NOT NULL CHECK (converted_amount > 0),
    note TEXT,
    transaction_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. Спільні цілі накопичення (наприклад, "На відпустку")
CREATE TABLE savings_goals (
    id SERIAL PRIMARY KEY,
    group_id INTEGER NOT NULL REFERENCES budget_groups(id) ON DELETE CASCADE,
    title VARCHAR(100) NOT NULL,
    target_amount NUMERIC(12, 2) NOT NULL CHECK (target_amount > 0),
    current_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00 CHECK (current_amount >= 0),
    deadline DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. Кеш курсів валют (оновлюється через стороннє API НБУ)
CREATE TABLE currency_rates (
    currency_code CHAR(3) PRIMARY KEY,
    rate_to_uah NUMERIC(10, 4) NOT NULL CHECK (rate_to_uah > 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Індекси для прискорення вибірок історії та статистики
CREATE INDEX idx_transactions_group_date ON transactions (group_id, transaction_date DESC);
CREATE INDEX idx_transactions_category ON transactions (category_id);
CREATE INDEX idx_transactions_user ON transactions (user_id);
CREATE INDEX idx_group_members_user ON group_members (user_id);

-- Представлення (VIEW) для швидкого підрахунку балансу по кожній групі
CREATE VIEW v_group_balances AS
SELECT
    bg.id AS group_id,
    bg.title,
    bg.base_currency,
    bg.monthly_limit,
    COALESCE(SUM(CASE WHEN t.type = 'income' THEN t.converted_amount ELSE 0 END), 0) AS total_income,
    COALESCE(SUM(CASE WHEN t.type = 'expense' THEN t.converted_amount ELSE 0 END), 0) AS total_expense,
    COALESCE(SUM(CASE WHEN t.type = 'income' THEN t.converted_amount ELSE -t.converted_amount END), 0) AS current_balance
FROM budget_groups bg
LEFT JOIN transactions t ON bg.id = t.group_id
GROUP BY bg.id, bg.title, bg.base_currency, bg.monthly_limit;

-- Базові системні категорії для старту
INSERT INTO categories (group_id, name, type, icon_name, color_hex) VALUES
(NULL, 'Продукти', 'expense', 'ic_groceries', '#FF9800'),
(NULL, 'Комунальні послуги', 'expense', 'ic_utilities', '#2196F3'),
(NULL, 'Транспорт', 'expense', 'ic_transport', '#607D8B'),
(NULL, 'Розваги', 'expense', 'ic_entertainment', '#9C27B0'),
(NULL, 'Здоров''я', 'expense', 'ic_health', '#F44336'),
(NULL, 'Зарплата', 'income', 'ic_salary', '#4CAF50'),
(NULL, 'Інше', 'expense', 'ic_other', '#9E9E9E');

-- Тестовий користувач та базова група (id = 1) для роботи додатку
INSERT INTO users (username, email, password_hash)
VALUES ('Anastasia', 'anastasia@example.com', 'hashed_password_123')
ON CONFLICT (email) DO NOTHING;

INSERT INTO budget_groups (title, description, base_currency, monthly_limit, invite_code, created_by)
VALUES ('Сімейний бюджет', 'Основна група витрат', 'UAH', 25000.00, 'FAMILY01', 1)
ON CONFLICT (invite_code) DO NOTHING;

INSERT INTO group_members (group_id, user_id, role)
VALUES (1, 1, 'owner')
ON CONFLICT (group_id, user_id) DO NOTHING;
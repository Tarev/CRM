-- Для существующей базы ЛР3. Записи пользователей и их связи сохраняются.
ALTER TABLE users ADD COLUMN IF NOT EXISTS password_hash VARCHAR(60);

# Java XML to PostgreSQL Processor

Универсальный инструмент для парсинга XML-каталогов и синхронизации данных с PostgreSQL в Docker.

### Ключевые особенности:
- **Smart Update:** Автоматическое добавление колонок в БД при изменении структуры XML (DDL Evolution).
- **Upsert Logic:** Обработка дубликатов через `ON CONFLICT (id) DO UPDATE`.
- **Docker-ready:** Полная инфраструктура (App + DB) запускается одной командой.

### Как запустить:
1. Клонируйте репозиторий.
2. Положите ваш XML-файл в корень под именем `import.xml`.
3. Выполните:
   ```bash
   docker-compose up --build
   ```
4. Подключитесь к консоли приложения:
    ```bash
   docker attach java_xml_processor
   ```

### 🖥 Консольный интерфейс

После запуска и подключения к контейнеру (`docker attach java_xml_processor`) вам будет доступно интерактивное меню:

```text
--- МЕНЮ УПРАВЛЕНИЯ ---
1. Список таблиц XML | 2. Показать DDL | 3. Обновить всё (Smart)
4. Обновить таблицу  | 5. Список колонок БД | 6. Проверить уникальность
0. Выход
Выберите действие: _
```

### ⚙️ Конфигурация (Environment Variables)

Настройка приложения выполняется через переменные окружения в файле `docker-compose.yml`. Вам не нужно менять исходный код, чтобы изменить параметры подключения.

| Переменная | Описание | Значение по умолчанию |
|------------|----------|-----------------------|
| `DB_URL` | Адрес подключения к PostgreSQL | `jdbc:postgresql://postgres_db:5432/sofmotion_db` |
| `DB_USER` | Имя пользователя базы данных | `user` |
| `DB_PASS` | Пароль пользователя базы данных | `password` |
| `XML_PATH` | Путь к XML-файлу внутри контейнера | `/app/import.xml` |

#### Пример изменения в docker-compose.yml:
```yaml
services:
  java_xml_processor:
    environment:
      - DB_URL=jdbc:postgresql://postgres_db:5432/prod_db
      - XML_URL=/app/data/new_price.xml
    volumes:
      - ./my_data:/app/data  # Проброс папки с вашего ПК в контейнер
```
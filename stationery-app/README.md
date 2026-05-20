# Stationery Store — Многомодульный проект

Maven multi-module проект, объединяющий сервер и JavaFX клиент магазина канцтоваров.

## Структура

```
stationery-app/
├── pom.xml                  ← родительский POM
├── server/                  ← модуль сервера
│   ├── pom.xml
│   ├── server.properties    ← настройки сервера (порт, БД)
│   ├── add_users_table.sql  ← SQL для создания таблицы пользователей
│   └── src/main/java/com/stationery/
│       ├── model/           — сущности (Product, User, Order, …)
│       ├── protocol/        — Request, Response, Command (используются клиентом)
│       ├── dao/             — доступ к БД
│       ├── service/         — бизнес-логика
│       ├── server/          — сетевой сервер (Server, ClientHandler)
│       └── util/            — ServerConfig, ConnectionPool, PasswordUtil
└── client/                  ← модуль клиента
    ├── pom.xml
    └── src/main/
        ├── java/com/stationery/client/
        │   ├── StationeryClientApp.java   — точка входа
        │   ├── network/ServerConnection.java
        │   ├── ui/MainWindow.java
        │   ├── ui/views/                  — LoginView, ProductsView, …
        │   └── util/UIUtils.java
        └── resources/styles.css
```

## Быстрый старт

### 1. Требования
- JDK 17+
- Maven 3.6+
- MySQL 8+

### 2. Настройка БД
```sql
-- Выполнить server/add_users_table.sql
-- Отредактировать server/server.properties
```

### 3. Сборка всего проекта
```bash
mvn clean install
```

### 4. Запуск сервера
```bash
java -jar server/target/stationery-server.jar
```

### 5. Запуск клиента
```bash
# Через Maven (с JavaFX)
cd client && mvn javafx:run

# Или через fat JAR (если JavaFX в PATH)
java -jar client/target/stationery-client.jar
```

## Зависимости между модулями

Клиент зависит от модуля сервера **только** для общих классов:
- `com.stationery.model.*` — модели данных (передаются по сети через сериализацию)
- `com.stationery.protocol.*` — протокол (Request, Response, Command)

Тяжёлые зависимости сервера (mysql-connector) исключены из клиентской сборки.

## Сборка отдельных модулей

```bash
# Только сервер
mvn clean package -pl server

# Только клиент (сервер должен быть установлен в локальный репозиторий)
mvn clean package -pl client
```

# OTP Service

Учебный сервис генерации и валидации одноразовых кодов.

## Базовый стек

- Java 21
- Maven
- PostgreSQL 17
- JDBC
- `com.sun.net.httpserver.HttpServer`
- Jackson
- BCrypt
- JWT
- SLF4J + Logback
- Angus Mail
- jSMPP
- `java.net.http.HttpClient`

## Архитектура

Приложение будет разделено на слои API, сервисов и DAO. Доступ к PostgreSQL
будет реализован напрямую через JDBC без ORM.

### Структура проекта

```text
src/main/java/com/example/otp
├── Main.java
├── api          HTTP handlers
├── config       загрузка настроек
├── dao          JDBC-запросы
├── model        модели и enum
├── scheduler    обработка просроченных OTP
├── security     JWT-аутентификация и проверка ролей
├── service      бизнес-логика и каналы отправки
└── util         JSON, HTTP и properties-утилиты

src/main/resources
├── db/schema.sql
├── database.properties
├── email.properties
├── jwt.properties
├── logback.xml
├── sms.properties
└── telegram.properties
```

### Модули

| Модуль | Назначение |
| --- | --- |
| `api` | HTTP-обработчики регистрации, входа, административных запросов и операций с OTP |
| `config` | загрузка параметров PostgreSQL, JWT, SMTP, SMPP и Telegram |
| `dao` | SQL-запросы к PostgreSQL через JDBC и `PreparedStatement` |
| `model` | пользователи, OTP-коды, конфигурация, роли, статусы и каналы отправки |
| `scheduler` | перевод просроченных OTP-кодов в статус `EXPIRED` раз в минуту |
| `security` | проверка JWT из заголовка `Authorization` и разграничение ролей |
| `service` | бизнес-логика, BCrypt-хеширование, JWT и отправка уведомлений |
| `util` | сериализация JSON, HTTP-ответы и загрузка `.properties` |

## API

| Метод | Путь | Доступ | Назначение |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | публичный | регистрация |
| `POST` | `/api/auth/login` | публичный | получение JWT |
| `PUT` | `/api/admin/otp-config` | `ADMIN` | изменение длины и TTL OTP |
| `GET` | `/api/admin/users` | `ADMIN` | список обычных пользователей |
| `DELETE` | `/api/admin/users/{id}` | `ADMIN` | удаление пользователя |
| `POST` | `/api/user/otp/generate` | `USER` | генерация и отправка OTP |
| `POST` | `/api/user/otp/validate` | `USER` | проверка OTP |

Защищенные запросы должны содержать заголовок:

```text
Authorization: Bearer <JWT>
```

## Конфигурация

Параметры подключения к PostgreSQL находятся в
`src/main/resources/database.properties`. По умолчанию используются база
`otp_service`, пользователь `postgres` и пароль `postgres`.

OTP можно отправлять через каналы `EMAIL`, `SMS`, `TELEGRAM` и `FILE`:

| Канал | Файл настроек | Примечание |
| --- | --- | --- |
| `EMAIL` | `email.properties` | SMTP через Angus Mail |
| `SMS` | `sms.properties` | SMPPsim или другой SMPP-эмулятор |
| `TELEGRAM` | `telegram.properties` | Telegram Bot API |
| `FILE` | не требуется | запись в `otp-codes.txt` в корне проекта |

`telegram.properties` исключен из Git, потому что содержит токен бота.
Для передачи проекта используйте `telegram.properties.example`.

После клонирования репозитория создайте локальный файл настроек Telegram:

```bash
cp src/main/resources/telegram.properties.example \
  src/main/resources/telegram.properties
```

Затем вставьте токен, полученный у `@BotFather`, в локальный
`telegram.properties`. Для отправки сообщения пользователь должен сначала
нажать `Start` в чате с ботом. Его `telegramChatId` можно получить запросом:

```text
https://api.telegram.org/bot<ТОКЕН>/getUpdates
```

Для Email укажите SMTP-параметры отправителя в `email.properties`.
Для SMS запустите SMPPsim или совместимый эмулятор и при необходимости
обновите параметры подключения в `sms.properties`.

Файл `jwt.properties` содержит учебный секрет подписи JWT. Для production
его также следует вынести из репозитория в секрет окружения.

## Локальный запуск

Перед запуском должны быть установлены Java 21, Maven и PostgreSQL 17.
Все Java-библиотеки перечислены в `pom.xml` и устанавливаются Maven
автоматически при первой сборке:

```bash
mvn test
```

Создайте базу данных и примените схему:

```bash
createdb -U postgres otp_service
psql -U postgres -d otp_service -f src/main/resources/db/schema.sql
```

Запустите приложение:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.otp.Main
```

Сервис будет доступен по адресу `http://localhost:8080`.

## Поддерживаемые сценарии

- Регистрация пользователей с ролями `ADMIN` и `USER`.
- Запрет создания второго администратора.
- Вход по логину и паролю с выдачей ограниченного по времени JWT.
- Разграничение административного и пользовательского API.
- Настройка длины и TTL одноразовых кодов.
- Генерация OTP для операции и отправка через `EMAIL`, `SMS`, `TELEGRAM`
  или `FILE`.
- BCrypt-хеширование паролей и OTP-кодов в PostgreSQL.
- Валидация OTP с переводом в статус `USED`.
- Запрет повторного использования и автоматический перевод просроченных
  кодов в статус `EXPIRED`.

## Smoke-тест API

Выполняйте команды из корневого каталога проекта.

### 1. Регистрация администратора

```bash
curl -i -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"login":"admin","password":"admin123","role":"ADMIN"}'
```

Ожидаемый статус: `201 Created`.

### 2. Запрет второго администратора

```bash
curl -i -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"login":"admin2","password":"admin123","role":"ADMIN"}'
```

Ожидаемый статус: `409 Conflict`.

### 3. Регистрация пользователя

```bash
curl -i -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"login":"user1","password":"user123","role":"USER","email":"user@example.com","phone":"79990000000","telegramChatId":"123456789"}'
```

Ожидаемый статус: `201 Created`.

### 4. Логин пользователя

```bash
curl -i -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"login":"user1","password":"user123"}'
```

Скопируйте значение поля `token` из ответа:

```bash
export USER_TOKEN='<JWT пользователя>'
```

### 5. Генерация OTP в файл

```bash
curl -i -X POST http://localhost:8080/api/user/otp/generate \
  -H "Authorization: Bearer $USER_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"operationId":"operation-1","channel":"FILE"}'

tail -n 1 otp-codes.txt
```

Ожидаемый статус: `201 Created`. Возьмите значение `code` из последней строки файла:

```bash
export OTP_CODE='<код из otp-codes.txt>'
```

### 6. Валидация OTP

```bash
curl -i -X POST http://localhost:8080/api/user/otp/validate \
  -H "Authorization: Bearer $USER_TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{\"operationId\":\"operation-1\",\"code\":\"$OTP_CODE\"}"
```

Ожидаемый статус: `200 OK`.

### 7. Запрет повторного использования

Повторите команду из предыдущего шага. Ожидаемый статус: `400 Bad Request`,
поскольку использованный код больше не является активным.

### 8. Проверка истечения срока действия

Получите JWT администратора:

```bash
curl -i -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"login":"admin","password":"admin123"}'

export ADMIN_TOKEN='<JWT администратора>'
```

Временно установите TTL равным 5 секундам:

```bash
curl -i -X PUT http://localhost:8080/api/admin/otp-config \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"codeLength":6,"ttlSeconds":5}'
```

Сгенерируйте новый код:

```bash
curl -i -X POST http://localhost:8080/api/user/otp/generate \
  -H "Authorization: Bearer $USER_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"operationId":"operation-expired","channel":"FILE"}'

tail -n 1 otp-codes.txt
```

Подождите не менее 6 секунд и попробуйте валидировать код из последней строки файла.
API вернет ошибку истечения срока и сразу присвоит записи статус `EXPIRED`.
Фоновый планировщик также обновляет просроченные записи раз в минуту.

Проверить состояние записей напрямую можно запросом:

```bash
psql -U postgres -d otp_service \
  -c "SELECT operation_id, status, expires_at FROM otp_codes ORDER BY id DESC;"
```

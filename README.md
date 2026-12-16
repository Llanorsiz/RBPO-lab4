# Software Products

REST API для учёта программных продуктов: релизы, чек-листы проверок релизов и задачи разработки. Spring Boot 3.5, Spring Data JPA, Spring Security, MySQL, MapStruct, Lombok.

## Предметная область

| Сущность | Таблица | Назначение |
|---|---|---|
| User | `users` | Сотрудник; `username` уникален, пароль (BCrypt), роль (`ADMIN` / `USER`), статус (`ACTIVE` / `BLOCKED`) |
| SoftwareProduct | `software_products` | Продукт: название, ответственный пользователь, текущий релиз |
| Release | `releases` | Релиз продукта: номер, статус (`ACTUAL` / `DEPRECATED`), дата создания; пара (`number`, `product_id`) уникальна |
| ReleaseCheck | `release_checks` | Чек-лист релиза: название, тип (`REQUIRED` / `OPTIONAL`), результат |
| DevelopmentTask | `development_tasks` | Задача: продукт, релиз, исполнитель, прогресс (`BACKLOG`, `TO_DO`, `IN_PROGRESS`, `DONE`) |

Связи (схема в `ERD.jpg`) хранятся в колонках `*_id`, целостность контролируется в сервисах:

- у продукта один ответственный пользователь (`responsible_user_id`) и много релизов (`releases.product_id`); один из них текущий (`current_release_id`);
- у релиза много чек-листов (`release_checks.release_id`) и много задач (`development_tasks.release_id`);
- у задачи один продукт, один релиз и один исполнитель (`product_id`, `release_id`, `assignee_user_id`).

## Бизнес-операции

| Операция | Запрос | Правила |
|---|---|---|
| Назначить исполнителя | `PATCH /api/development-tasks/{taskId}/assign/{userId}` | Пользователь существует; задача не `DONE` |
| Завершить задачу | `PATCH /api/development-tasks/{taskId}/complete` | Только из `IN_PROGRESS` в `DONE` |
| Перенести задачу в релиз | `PATCH /api/development-tasks/{taskId}/move/{releaseId}` | Задача не `DONE`; релиз того же продукта и не `DEPRECATED`; задача ещё не в этом релизе |
| Сменить ответственного | `PATCH /api/software-products/{productId}/responsible/{userId}` | Пользователь существует; у него нет задач `IN_PROGRESS` |
| Добавить чек-лист релизу | `POST /api/release-checks/releases/{releaseId}` | Релиз не `ACTUAL`; у `REQUIRED` чек-листа должен быть результат |
| Выпустить релиз | `PATCH /api/releases/{releaseId}/publish` | Релиз не `DEPRECATED` и ещё не текущий; он становится текущим для продукта, предыдущий текущий релиз переходит в `DEPRECATED` |
| Удалить релиз | `DELETE /api/releases/{releaseId}` | Нет привязанных задач и чек-листов; релиз не текущий для продукта |

Создание задачи проверяет, что существуют исполнитель, продукт и релиз. Удаление пользователя запрещено, пока он ответственный за продукт или исполнитель задачи.

Ошибки возвращаются в формате `ProblemDetail`: `404` объект не найден, `409` нарушено правило операции, `400` неверный запрос.

## Безопасность

- Аутентификация HTTP Basic. Без неё доступны только `/api/auth/**`.
- Для `POST`, `PATCH`, `DELETE` нужен CSRF-токен: получите его через `GET /api/auth/csrf` и передайте в заголовке `X-XSRF-TOKEN`.
- Регистрация: `POST /api/auth/register` (пароль не короче 8 символов), новый пользователь получает роль `USER`.
- Администратор назначается в БД: `UPDATE users SET role = 'ADMIN' WHERE username = '<имя>';`

| Действие | Кто может |
|---|---|
| Просмотр (`GET`) | любой вошедший пользователь |
| Создать или удалить пользователя; удалить продукт | `ADMIN` |
| Создать, изменить, выпустить, удалить релиз | `ADMIN` |
| Создать или удалить задачу; удалить чек-лист | `ADMIN` |
| Изменить, завершить, перенести задачу | `ADMIN` или исполнитель |
| Назначить исполнителя | `ADMIN`; `USER` только на себя |
| Изменить продукт, сменить ответственного | `ADMIN` или ответственный |
| Изменить пользователя | `ADMIN` или сам пользователь |

## CRUD

Для `/api/users`, `/api/software-products`, `/api/releases`, `/api/release-checks`, `/api/development-tasks`: `GET`, `GET /{id}`, `POST`, `PATCH /{id}`, `DELETE /{id}`.

## Запуск

1. Создайте БД: `CREATE DATABASE software_products_db_4;`
2. Создайте пользователей БД скриптом `db/users.sql` (подставьте свои пароли).
3. Задайте переменные окружения (в репозиторий они не коммитятся):

   ```
   DB_URL=jdbc:mysql://localhost:3306/software_products_db_4
   DB_USER=<пользователь БД>
   DB_PASSWORD=<пароль>
   ```
4. Запустите: `./gradlew bootRun`. Таблицы создаются автоматически (`ddl-auto: update`), приложение стартует на `http://localhost:8080`.

## Пользователи БД с разными правами

Скрипт: `db/users.sql`.

| Пользователь | Права на `software_products_db_4` | Назначение |
|---|---|---|
| `sp_app` | `SELECT, INSERT, UPDATE, DELETE` | Рабочий пользователь сервиса |
| `sp_readonly` | `SELECT` | Только чтение |

При первом запуске таблицы создаются под администратором (`root`), потому что у `sp_app` нет прав `CREATE` и `ALTER`. Дальше сервис работает под `sp_app`.

## Коллекция запросов

Коллекция Postman `lab4` (`lab4.yaml`). Сценарий: создать пользователей, продукт, релизы и задачи, добавить чек-листы, затем вызвать бизнес-операции и повторить их на недопустимых данных, чтобы увидеть `409`.

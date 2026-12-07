# PrintFast Entity Relationship Diagram (ERD)

## Entities, Keys, and Cardinality

- **USERS** (`1`, mandatory) **submits** **PRINT_REQUESTS** (`0..*`, zero-or-many)
  - One staff requester can submit many print requests.
  - Each print request belongs to exactly one requester (`requester_id` is `NOT NULL` and references `USERS.user_id`).
  - Referential integrity: `ON DELETE RESTRICT ON UPDATE CASCADE` (hard deletes and cascading deletes are prohibited; cancellations set `PRINT_REQUESTS.deleted_at`).

```mermaid
erDiagram
    USERS ||--o{ PRINT_REQUESTS : submits
    USERS {
        INT user_id PK "AUTO_INCREMENT"
        VARCHAR(100) full_name "NOT NULL"
        VARCHAR(50) username UK "NOT NULL, UNIQUE"
        VARCHAR(255) password_hash "NOT NULL (bcrypt)"
        ENUM role "NOT NULL ('staff_requester', 'print_operator')"
    }
    PRINT_REQUESTS {
        INT request_id PK "AUTO_INCREMENT"
        INT requester_id FK "NOT NULL -> USERS.user_id"
        VARCHAR(255) document_title "NOT NULL"
        INT page_count "NOT NULL"
        INT copies "NOT NULL"
        ENUM print_mode "NOT NULL ('black_and_white', 'colour')"
        VARCHAR(255) file_path "NOT NULL (path to uploaded PDF)"
        ENUM status "NOT NULL DEFAULT 'pending' ('pending', 'in_progress', 'ready')"
        DATETIME created_at "NOT NULL DEFAULT CURRENT_TIMESTAMP"
        DATETIME deleted_at "NULL until cancelled"
    }
```

## Table Summary

| Table | Primary Key | Foreign Keys | Unique Keys | Notes |
|---|---|---|---|---|
| `users` | `user_id` | None | `username` | Stores exactly two preconfigured accounts (`staff_requester` and `print_operator`), plus any staff requesters registered by the operator. |
| `print_requests` | `request_id` | `requester_id` → `users(user_id)` | None | Stores job metadata, `file_path` to uploaded PDF, `status` (`pending` → `in_progress` → `ready`), and `deleted_at` for soft-delete cancellation. |

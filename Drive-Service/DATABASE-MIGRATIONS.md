# Drive-Service database migrations

Drive-Service uses H2 locally by default and TiDB/MySQL in production.

## Local development

Flyway is disabled by default so the local H2 database continues to use the existing Hibernate schema update behavior. No local environment variable is required.

## Existing production TiDB database

Enable Flyway on the Render Drive-Service service:

```text
DB_MIGRATIONS_ENABLED=true
```

Keep the existing `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `DB_DRIVER` values unchanged.

The first Flyway run on an existing database without Flyway history uses baseline version `1`; migration `V2__add_trashed_drive_item_status.sql` then updates `drive_items.status` to include `TRASHED`. The migration preserves existing rows and existing status values.

The production database was already corrected manually during the incident. Running this migration is still useful: it records the schema requirement in version control and keeps future deployments consistent.

After deployment, verify the schema in the `nexdrive_drive` database:

```sql
SHOW COLUMNS FROM drive_items LIKE 'status';
SELECT installed_rank, version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;
```

Expected status type:

```text
enum('DELETING','PENDING','READY','TRASHED')
```

## Important

This migration assumes the production Drive-Service schema has already been initialized and contains `drive_items`. It is not a full empty-database bootstrap migration. Do not enable it against an empty database.

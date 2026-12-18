# NexDrive File Upload, Download and Deletion

## 1. Upload flow

```mermaid
sequenceDiagram
    participant U as Browser
    participant F as React Frontend
    participant D as Drive-Service
    participant DB as Drive database
    participant S as Storage-Service
    participant O as Filesystem / R2

    U->>F: Select file
    F->>F: Check extension and 10 MiB size limit
    F->>D: POST /api/files (Bearer JWT, multipart file)
    D->>D: Authenticate user and validate file
    D->>DB: Create/manage DriveItem metadata
    D->>S: PUT /internal/objects/{itemId} (internal token, multipart)
    S->>S: Validate internal token
    S->>O: Store object
    O-->>S: Storage result
    S-->>D: 204 No Content
    D-->>F: Created DriveItem
    F-->>U: Refresh listing and show success
```

The exact ordering and compensation behavior for failures is implemented in `ItemService`; consult that service before changing upload transactions or cleanup semantics.

## 2. Validation

The frontend mirrors the backend extension allow-list to provide early feedback. Current supported extensions in `driveApi.js` include:

- Images: JPG, JPEG, PNG, GIF, WebP
- Documents: PDF, DOC, DOCX, XLS, XLSX, PPT, PPTX
- Other: TXT, CSV, ZIP

The current frontend maximum is 10 MiB (10 × 1024 × 1024 bytes). Drive-Service and Storage-Service configure multipart limits of 10 MB per file, with request limits above that to allow multipart overhead. Backend validation remains authoritative; client-side checks are not a security boundary.

## 3. Download flow

1. Browser requests `GET /api/files/download/{id}` from Drive-Service with a Bearer token.
2. Drive-Service resolves the item for the authenticated owner and obtains the object from Storage-Service through OpenFeign.
3. Storage-Service validates the internal token and reads the object from the configured provider.
4. Drive-Service streams the response to the browser with an attachment filename and `application/octet-stream`.

## 4. Recycle Bin and permanent deletion

- `DELETE /api/items/{id}` moves an item into the Recycle Bin.
- `GET /api/bin` lists the authenticated user's trashed items.
- `POST /api/bin/{id}/restore` restores an item.
- `DELETE /api/bin/{id}` permanently deletes an item from the bin.
- `DELETE /api/bin` empties the bin.
- `DELETE /api/items/{id}/permanent` permanently deletes an active item.

Drive-Service coordinates metadata state and object cleanup. Do not treat a normal trash operation as equivalent to immediate binary-object deletion.

## 5. Storage providers

Storage-Service selects the provider using `STORAGE_PROVIDER`:

| Value | Behavior |
|---|---|
| `filesystem` | Writes objects beneath `DRIVE_STORAGE_DIR` (default `./data/objects`) |
| `r2` | Uses the configured Cloudflare R2 endpoint, bucket and credentials through an S3-compatible client |

For a deployed filesystem provider, ensure the directory is on persistent storage. An ephemeral container filesystem can lose uploaded files on redeploy/restart.

## 6. Current limits

- Maximum file size: 10 MB (frontend and backend configuration).
- Default per-user quota in Drive-Service: 524,288,000 bytes (500 MiB).
- These are application settings, not Cloudflare R2 maximum object limits.

## 7. Operational considerations

- A successful HTTP response from the browser does not by itself prove long-term durability; verify the configured provider and persistence setup.
- For larger uploads, review every hop: browser, Drive-Service multipart/Tomcat settings, Feign transport, Storage-Service multipart settings, hosting proxy and storage provider.
- Never send the internal storage token to the frontend.

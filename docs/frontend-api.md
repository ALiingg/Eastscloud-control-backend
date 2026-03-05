# EastsCloud Control Backend API (for new frontend)

Base: `/api/eastscloud-control`

## Auth/Core
- `GET /health`
- `GET /version`
- `POST /login` body `{ username, password(base64) }`
- `POST /refresh` header `Authorization: Bearer <token>`
- `GET /me` header `Authorization: Bearer <token>`
- `POST /check` header `Authorization: Bearer <token>`
- `POST /register` body `{ username, password }`
- `POST /changePassword` body `{ username, oldPassword, newPassword }`

## OTP/Control codes
- `POST /import` body raw JSON array
- `GET /allControlCodes`
- `GET /chatgpt`

## Document hub (DingTalk/Synology/Google integration foundation)
Base: `/api/eastscloud-control/docs`

- `POST /bootstrap/synology` (create default Synology connector + sync shares)
- `GET /connectors`
- `POST /connectors` body `{ provider, name, configJson }`
- `POST /connectors/{id}/sync`
- `GET /files?q=keyword`
- `POST /files` body `{ connectorId, provider, title, path, externalUrl, metaJson }`

### Synology connector configJson
```json
{
  "baseUrl": "http://192.168.2.2:5000",
  "username": "ALing",
  "password": "ZLYing529536"
}
```

> Notes
> - Synology share sync is implemented (FileStation list_share).
> - DingTalk / Google live sync adapters are next step.

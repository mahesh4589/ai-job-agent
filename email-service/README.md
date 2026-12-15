# Email Service

The Email Service connects a user's Google account with OAuth 2.0 and reads Gmail messages with the gmail.readonly scope. Refresh and access tokens are encrypted with AES-256-GCM before they are stored in PostgreSQL.

## Local setup

1. Enable Gmail API, add your account as an OAuth test user, and create a Web application OAuth client.
2. Set this exact authorized redirect URI in Google Cloud:
   http://localhost:8090/login/oauth2/code/google
3. Create email_db in the existing local PostgreSQL server.
4. In the IntelliJ Run Configuration for EmailServiceApplication, set:
   - GOOGLE_CLIENT_ID to the OAuth client ID
   - GOOGLE_CLIENT_SECRET to the OAuth client secret
   - GOOGLE_TOKEN_ENCRYPTION_KEY to a fresh Base64-encoded 32-byte random key
   - DB_USERNAME and DB_PASSWORD to the PostgreSQL credentials already used locally
   - optionally CONFIG_SERVER_URL and EMAIL_DB_URL

Do not commit the downloaded OAuth JSON, client secret, refresh tokens, or encryption key. The service reads the OAuth values from environment variables; it does not need the downloaded JSON file.

## Endpoints

- GET http://localhost:8090/api/v1/gmail/connect starts Google OAuth.
- Google returns to GET http://localhost:8090/login/oauth2/code/google.
- GET http://localhost:8090/api/v1/gmail/status reports the connected Gmail address.
- GET http://localhost:8090/api/v1/gmail/messages?query=newer_than:30d&limit=20 reads matching messages.
- POST http://localhost:8090/api/v1/gmail/disconnect removes the saved connection.

This is the Gmail connection and message retrieval foundation. Job-alert classification, deduplication, Job Service ingestion, and Kafka event publication are follow-on work.

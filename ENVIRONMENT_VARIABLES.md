# Backend Environment Variables

This is the single reference for environment variables used by the backend modules. Spring Boot reads these values from the process environment. In IntelliJ, add the variables to each service's Run/Debug Configuration → Environment variables. On Windows, separate entries with semicolons.

Use the same values for services that share a setting, especially JWT_SECRET, KAFKA_BOOTSTRAP_SERVERS, EUREKA_DEFAULT_ZONE, and PostgreSQL credentials. Do not store real passwords, Google OAuth secrets, API keys, or token-encryption keys in this file, YAML committed to Git, or chat.

## Required before starting the microservice flow

| Variable | Used by | Default / guidance |
|---|---|---|
| JWT_SECRET | Auth, Resume, Matching, legacy Agent | Required by the active Auth/Resume/Matching flow. Use the same random value for all three; at least 32 UTF-8 bytes. Generate once and retain it. |
| KAFKA_BOOTSTRAP_SERVERS | Auth, Resume, Job, Matching, Notification | localhost:9092 |
| EUREKA_DEFAULT_ZONE | Auth, Resume, Job, Matching, Notification | http://localhost:8761/eureka/ |
| DB_USERNAME, DB_PASSWORD | Auth and Email | Local default username is postgres; set the actual PostgreSQL password. Email uses the same PostgreSQL instance by default. |
| Service-specific DB credentials | Resume, Job, Matching | Set the username/password that can access each service database. |
| GOOGLE_CLIENT_ID, GOOGLE_CLIENT_SECRET | Email | Values from the Google OAuth Web Client JSON. |
| GOOGLE_TOKEN_ENCRYPTION_KEY | Email | Required Base64 encoding of exactly 32 random bytes. Keep it unchanged after Gmail tokens are saved. |

Generate JWT_SECRET locally in PowerShell (use the same output in each service run configuration):

    $bytes = New-Object byte[] 48
    ([Security.Cryptography.RandomNumberGenerator]::Create()).GetBytes($bytes)
    [Convert]::ToBase64String($bytes)

Generate GOOGLE_TOKEN_ENCRYPTION_KEY separately with 32 random bytes:

    $bytes = New-Object byte[] 32
    ([Security.Cryptography.RandomNumberGenerator]::Create()).GetBytes($bytes)
    [Convert]::ToBase64String($bytes)

## Per-service variables

### Config Server — port 8888

No environment variables are currently required. Its Git repository URI and main label are configured in config-server/src/main/resources/application.yaml.

### Discovery Server — port 8761

No environment variables are currently required.

### API Gateway — port 8085

No environment variables are currently required. It gets the service routes from the Config Server.

### Auth Service — port 8081

Required for local PostgreSQL, JWT, Kafka and Eureka:

- DB_URL — default jdbc:postgresql://localhost:5432/ai_job_agent
- DB_USERNAME — default postgres
- DB_PASSWORD
- JWT_SECRET
- KAFKA_BOOTSTRAP_SERVERS — default localhost:9092
- EUREKA_DEFAULT_ZONE — default http://localhost:8761/eureka/

Optional:

- REDIS_HOST — default localhost
- REDIS_PORT — default 6379
- AUTH_KAFKA_CONSUMER_GROUP — default auth-service-audit
- JWT_ACCESS_TTL_SECONDS — default 900
- JWT_REFRESH_TTL_DAYS — default 30
- OTP_REQUESTED_TOPIC — default otp.requested.v1
- USER_REGISTERED_TOPIC — default user.registered.v1
- MAIL_HOST — default localhost (local SMTP sink)
- MAIL_PORT — default 1025
- MAIL_USERNAME, MAIL_PASSWORD
- MAIL_SMTP_AUTH — default false
- MAIL_SMTP_STARTTLS — default false

### Resume Service — port 8087

- RESUME_DB_URL — default jdbc:postgresql://localhost:5432/resume_db
- RESUME_DB_USERNAME — default postgres
- RESUME_DB_PASSWORD
- JWT_SECRET
- KAFKA_BOOTSTRAP_SERVERS
- EUREKA_DEFAULT_ZONE

Optional:

- RESUME_SERVICE_PORT — default 8087
- RESUME_KAFKA_CONSUMER_GROUP — default resume-service
- RESUME_KAFKA_ENABLED — default true
- RESUME_UPLOADED_TOPIC — default resume.uploaded.v1
- RESUME_PARSED_TOPIC — default resume.parsed.v1
- RESUME_UPLOADED_DLT_TOPIC — default resume.uploaded.v1-dlt
- RESUME_STORAGE_PROVIDER — default local
- RESUME_STORAGE_ROOT — default ./data/resumes
- RESUME_MAX_UPLOAD_BYTES — default 5242880 (5 MiB)
- RESUME_OUTBOX_ENABLED — default true
- RESUME_OUTBOX_POLL_INTERVAL_MS — default 1000
- CONFIG_SERVER_URL — default http://localhost:8888

### Job Service — port 8088

- JOB_DB_URL — default jdbc:postgresql://localhost:5432/job_db
- JOB_DB_USERNAME — default postgres
- JOB_DB_PASSWORD
- KAFKA_BOOTSTRAP_SERVERS
- EUREKA_DEFAULT_ZONE

Optional:

- JOB_SERVICE_PORT — default 8088
- JOB_KAFKA_ENABLED — default true
- JOB_DISCOVERED_TOPIC — default job.discovered.v1
- JOB_OUTBOX_POLL_INTERVAL_MS — default 1000
- CONFIG_SERVER_URL — default http://localhost:8888

### Matching Service — port 8089

- MATCH_DB_URL — default jdbc:postgresql://localhost:5432/matching_db
- MATCH_DB_USERNAME — default postgres
- MATCH_DB_PASSWORD
- JWT_SECRET
- KAFKA_BOOTSTRAP_SERVERS
- EUREKA_DEFAULT_ZONE

Optional:

- MATCHING_SERVICE_PORT — default 8089
- MATCHING_KAFKA_CONSUMER_GROUP — default matching-service
- MATCHING_KAFKA_ENABLED — default true
- RESUME_PARSED_TOPIC — default resume.parsed.v1
- JOB_DISCOVERED_TOPIC — default job.discovered.v1
- JOB_MATCH_COMPLETED_TOPIC — default job.match.completed.v1
- MATCHING_DLT_TOPIC — default matching.events.v1-dlt
- MATCHING_OUTBOX_ENABLED — default true
- MATCHING_OUTBOX_POLL_INTERVAL_MS — default 1000
- MATCHING_MINIMUM_PUBLISHED_SCORE — default 1
- CONFIG_SERVER_URL — default http://localhost:8888

### Email Service — port 8090

Required:

- EMAIL_DB_URL — default jdbc:postgresql://localhost:5432/email_db
- DB_USERNAME, DB_PASSWORD
- GOOGLE_CLIENT_ID, GOOGLE_CLIENT_SECRET
- GOOGLE_TOKEN_ENCRYPTION_KEY
- EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE — default http://localhost:8761/eureka/

Optional:

- GOOGLE_REDIRECT_URI — default http://localhost:8090/login/oauth2/code/google; it must exactly match the Google Cloud OAuth client's authorized redirect URI.
- CONFIG_SERVER_URL — default http://localhost:8888

The downloaded Google JSON is not loaded by the service; copy its client ID and secret into the local run configuration. The Gmail scope is read-only.

### Notification Service — port 8086

- KAFKA_BOOTSTRAP_SERVERS
- EUREKA_DEFAULT_ZONE

Optional:

- SERVER_PORT — local default 8086
- NOTIFICATION_KAFKA_CONSUMER_GROUP — default notification-service
- OTP_REQUESTED_TOPIC — default otp.requested.v1
- USER_REGISTERED_TOPIC — default user.registered.v1
- MAIL_HOST — default localhost (local SMTP sink)
- MAIL_PORT — default 1025
- MAIL_USERNAME, MAIL_PASSWORD
- MAIL_SMTP_AUTH — default false
- MAIL_SMTP_STARTTLS — default false
- MAIL_FROM — default no-reply@aijobagent.local

For Gmail SMTP, use an app password in MAIL_PASSWORD; this is separate from the Gmail OAuth client secret.

### Legacy Agent from the root POM

This older root-POM module is separate from the current microservice flow. The separate agent Git submodule is an older checkout with its own application.yaml; the variables below do not configure that submodule. Do not run that duplicate until its configuration is migrated. Previous inline credentials can remain in Git history, so rotate them if they were real credentials.

If you run the root-POM Agent, configure:

- AGENT_SERVER_PORT — default 8081
- AGENT_DB_URL — default jdbc:postgresql://localhost:5432/ai_job_agent
- AGENT_DB_USERNAME — default postgres
- AGENT_DB_PASSWORD
- OPENAI_API_KEY
- JWT_SECRET
- JWT_EXPIRATION_MS — default 3600000
- JWT_REFRESH_EXPIRATION_MS — default 604800000
- MAIL_HOST, MAIL_PORT, MAIL_USERNAME, MAIL_PASSWORD
- MAIL_SMTP_AUTH — default true
- MAIL_SMTP_STARTTLS — default true

The legacy Agent and Auth Service both default to port 8081, so set AGENT_SERVER_PORT to another free port if you run them together.

## IntelliJ example

Enter only the variables required for that service, separated by semicolons, for example:

    GOOGLE_CLIENT_ID=<client-id>;GOOGLE_CLIENT_SECRET=<client-secret>;GOOGLE_TOKEN_ENCRYPTION_KEY=<base64-32-byte-key>;DB_USERNAME=postgres;DB_PASSWORD=<local-postgres-password>

Do not commit actual values. A checked-in .env file is not automatically loaded by Spring Boot or IntelliJ; use the run configuration or a secrets manager.



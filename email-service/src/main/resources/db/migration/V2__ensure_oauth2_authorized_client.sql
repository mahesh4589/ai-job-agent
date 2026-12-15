CREATE TABLE IF NOT EXISTS oauth2_authorized_client (
    client_registration_id varchar(100) NOT NULL,
    principal_name varchar(200) NOT NULL,
    access_token_type varchar(100) NOT NULL,
    access_token_value text NOT NULL,
    access_token_issued_at timestamp,
    access_token_expires_at timestamp,
    access_token_scopes text,
    refresh_token_value text,
    refresh_token_issued_at timestamp,
    PRIMARY KEY (client_registration_id, principal_name)
);

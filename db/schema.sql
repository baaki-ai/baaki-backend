CREATE TABLE app_user (
  user_id      STRING(36)  NOT NULL,
  firebase_uid STRING(128) NOT NULL,
  email        STRING(320) NOT NULL,
  name         STRING(100),
  sign_off     STRING(100),
  tone         STRING(10),
  created_at   TIMESTAMP   NOT NULL OPTIONS (allow_commit_timestamp = true),
  updated_at   TIMESTAMP   NOT NULL OPTIONS (allow_commit_timestamp = true),
) PRIMARY KEY (user_id);

CREATE UNIQUE INDEX app_user_by_firebase_uid ON app_user (firebase_uid);

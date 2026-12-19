CREATE TABLE app_user (
  user_id      uuid         PRIMARY KEY,
  firebase_uid varchar(128) NOT NULL UNIQUE,
  email        varchar(320) NOT NULL,
  name         varchar(100),
  sign_off     varchar(100),
  tone         varchar(10),
  created_at   timestamptz  NOT NULL DEFAULT now(),
  updated_at   timestamptz  NOT NULL DEFAULT now()
);

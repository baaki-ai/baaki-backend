CREATE TABLE client (
  user_id    uuid         NOT NULL REFERENCES app_user,
  client_id  uuid         NOT NULL,
  name       varchar(100) NOT NULL,
  contact    varchar(320),
  tone       varchar(10),
  created_at timestamptz  NOT NULL DEFAULT now(),
  updated_at timestamptz  NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, client_id)
);

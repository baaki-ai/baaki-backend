-- The exact words the user says they sent. Rows are only ever added.
CREATE TABLE message (
  user_id     uuid          NOT NULL,
  message_id  uuid          NOT NULL,
  invoice_id  uuid          NOT NULL,
  request_key uuid          NOT NULL,
  tone        varchar(10)   NOT NULL,
  body        varchar(2000) NOT NULL,
  sent_at     timestamptz   NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, message_id),
  UNIQUE (user_id, request_key),
  FOREIGN KEY (user_id, invoice_id) REFERENCES invoice (user_id, invoice_id)
);

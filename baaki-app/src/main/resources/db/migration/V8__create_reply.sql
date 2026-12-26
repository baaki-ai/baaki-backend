-- What clients answered, pasted in by the user. Rows are only ever added.
CREATE TABLE reply (
  user_id     uuid          NOT NULL,
  reply_id    uuid          NOT NULL,
  invoice_id  uuid          NOT NULL,
  request_key uuid          NOT NULL,
  type        varchar(20)   NOT NULL,
  body        varchar(2000) NOT NULL,
  promised_on date,
  added_at    timestamptz   NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, reply_id),
  UNIQUE (user_id, request_key),
  FOREIGN KEY (user_id, invoice_id) REFERENCES invoice (user_id, invoice_id),
  -- Only a promise has a date, and it always has one
  CHECK ((type = 'PROMISE') = (promised_on IS NOT NULL))
);

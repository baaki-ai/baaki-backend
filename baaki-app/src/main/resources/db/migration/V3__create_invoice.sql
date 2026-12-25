CREATE TABLE invoice (
  user_id      uuid         NOT NULL,
  invoice_id   uuid         NOT NULL,
  client_id    uuid         NOT NULL,
  request_key  uuid         NOT NULL,
  work         varchar(200) NOT NULL,
  amount_paise bigint       NOT NULL CHECK (amount_paise > 0),
  due_date     date         NOT NULL,
  status       varchar(10)  NOT NULL DEFAULT 'UNPAID',
  version      integer      NOT NULL DEFAULT 1,
  created_at   timestamptz  NOT NULL DEFAULT now(),
  updated_at   timestamptz  NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, invoice_id),
  UNIQUE (user_id, request_key),
  FOREIGN KEY (user_id, client_id) REFERENCES client (user_id, client_id)
);

-- What happened to an invoice, and when. Rows are only ever added.
CREATE TABLE timeline_event (
  user_id    uuid        NOT NULL,
  event_id   uuid        NOT NULL,
  invoice_id uuid        NOT NULL,
  type       varchar(30) NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, event_id),
  FOREIGN KEY (user_id, invoice_id) REFERENCES invoice (user_id, invoice_id)
);

-- Money that arrived for an invoice. A client may pay in parts.
CREATE TABLE payment (
  user_id      uuid        NOT NULL,
  payment_id   uuid        NOT NULL,
  invoice_id   uuid        NOT NULL,
  request_key  uuid        NOT NULL,
  amount_paise bigint      NOT NULL CHECK (amount_paise > 0),
  paid_on      date        NOT NULL,
  created_at   timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, payment_id),
  UNIQUE (user_id, request_key),
  FOREIGN KEY (user_id, invoice_id) REFERENCES invoice (user_id, invoice_id) ON DELETE CASCADE
);

CREATE INDEX payment_invoice ON payment (user_id, invoice_id);

-- Invoices already marked as paid were paid in full
INSERT INTO payment (user_id, payment_id, invoice_id, request_key, amount_paise, paid_on)
SELECT user_id, gen_random_uuid(), invoice_id, gen_random_uuid(), amount_paise, paid_on
FROM invoice
WHERE status = 'PAID';

-- What is still owed is always worked out from the payments, so the two can never disagree
CREATE VIEW invoice_owed AS
SELECT i.user_id, i.invoice_id,
       (i.amount_paise - coalesce((SELECT sum(p.amount_paise)
                                   FROM payment p
                                   WHERE p.user_id = i.user_id AND p.invoice_id = i.invoice_id), 0))::bigint AS owed_paise
FROM invoice i;

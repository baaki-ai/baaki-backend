-- Deleting an account also deletes its clients and invoices, and so everything saved about them
ALTER TABLE client
  DROP CONSTRAINT client_user_id_fkey,
  ADD FOREIGN KEY (user_id) REFERENCES app_user ON DELETE CASCADE;

-- Invoices point to the account too, so a client who still has invoices can't be deleted by mistake
ALTER TABLE invoice
  ADD FOREIGN KEY (user_id) REFERENCES app_user ON DELETE CASCADE;

-- Without these, deleting an account reads a whole table once for every invoice or client in it
CREATE INDEX timeline_event_invoice ON timeline_event (user_id, invoice_id);
CREATE INDEX message_invoice ON message (user_id, invoice_id);
CREATE INDEX reply_invoice ON reply (user_id, invoice_id);
CREATE INDEX invoice_client ON invoice (user_id, client_id);

-- Deleting an invoice also deletes everything saved about it
ALTER TABLE timeline_event
  DROP CONSTRAINT timeline_event_user_id_invoice_id_fkey,
  ADD FOREIGN KEY (user_id, invoice_id) REFERENCES invoice (user_id, invoice_id) ON DELETE CASCADE;

ALTER TABLE message
  DROP CONSTRAINT message_user_id_invoice_id_fkey,
  ADD FOREIGN KEY (user_id, invoice_id) REFERENCES invoice (user_id, invoice_id) ON DELETE CASCADE;

ALTER TABLE reply
  DROP CONSTRAINT reply_user_id_invoice_id_fkey,
  ADD FOREIGN KEY (user_id, invoice_id) REFERENCES invoice (user_id, invoice_id) ON DELETE CASCADE;

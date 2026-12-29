-- A message or a reply now has the same ID as its line in the history, so the history can show its words.
-- Older ones were saved in the same transaction as their line, so both have exactly the same time.
UPDATE message m
SET message_id = e.event_id
FROM timeline_event e
WHERE e.user_id = m.user_id AND e.invoice_id = m.invoice_id
  AND e.created_at = m.sent_at AND e.type = 'REMINDER_SENT';

UPDATE reply r
SET reply_id = e.event_id
FROM timeline_event e
WHERE e.user_id = r.user_id AND e.invoice_id = r.invoice_id
  AND e.created_at = r.added_at AND e.type LIKE 'CLIENT\_%';

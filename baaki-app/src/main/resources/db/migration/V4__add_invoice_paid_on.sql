ALTER TABLE invoice
  ADD COLUMN paid_on date,
  -- A paid invoice always has a date, and an unpaid one never does
  ADD CONSTRAINT invoice_paid_on_matches_status CHECK ((status = 'PAID') = (paid_on IS NOT NULL));

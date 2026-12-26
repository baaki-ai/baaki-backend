-- The day an unpaid invoice next needs the user's attention. A new invoice starts on the day after it is due.
ALTER TABLE invoice ADD COLUMN next_check_on date;

-- Invoices already saved need a date before the column can be required
UPDATE invoice SET next_check_on = due_date + 1;

ALTER TABLE invoice ALTER COLUMN next_check_on SET NOT NULL;

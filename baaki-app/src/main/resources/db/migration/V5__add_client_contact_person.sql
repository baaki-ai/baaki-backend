-- Who a message greets, for example "Hi Rohan". The client's name is often a company.
ALTER TABLE client ADD COLUMN contact_person varchar(100);

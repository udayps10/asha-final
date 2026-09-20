-- Local demo account used by the official portal.
UPDATE users
SET role = 'official', approved = TRUE, enabled = TRUE
WHERE LOWER(email) = 'admin@aasha.gov.in';

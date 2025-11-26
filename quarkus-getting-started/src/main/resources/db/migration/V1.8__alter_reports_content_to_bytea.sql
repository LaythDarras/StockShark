-- Change content column from oid to bytea to avoid LOB stream issues
ALTER TABLE reports
    ALTER COLUMN content DROP DEFAULT,
    ALTER COLUMN content SET DATA TYPE bytea USING lo_get(content);

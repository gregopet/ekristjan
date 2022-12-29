-- forgot to add this column; once we fix data currently in all databases we will make this column non-null
ALTER TABLE activity ADD school_id INTEGER REFERENCES school(school_id);
COMMENT ON COLUMN activity.school_id IS 'The school that offers this activity';
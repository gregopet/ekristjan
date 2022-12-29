CREATE TYPE day_of_week AS ENUM ('monday', 'tuesday', 'wednesday', 'thursday', 'friday', 'saturday', 'sunday');
COMMENT ON TYPE day_of_week IS 'The various days of week';

CREATE TABLE activity_slot(
    activity_slot_id INTEGER PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    activity_id INTEGER NOT NULL REFERENCES activity(activity_id),
    day day_of_week NOT NULL,
    start TIME WITHOUT TIME ZONE NOT NULL
);

COMMENT ON TABLE activity_slot IS 'A time slot at which an activity takes place';
COMMENT ON COLUMN activity_slot.activity_id IS 'The activity whose slot this is';
COMMENT ON COLUMN activity_slot.day IS 'The day on which this slot takes place';
COMMENT ON COLUMN activity_slot.start IS 'The local time at which this activity starts';

CREATE INDEX idx_activity_slot_activity ON activity_slot(activity_id);
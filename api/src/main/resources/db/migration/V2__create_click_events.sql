CREATE TABLE click_events (
    event_id UUID PRIMARY KEY,
    code VARCHAR(7) NOT NULL REFERENCES urls(code),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX click_events_code_occurred_at_idx
    ON click_events (code, occurred_at);

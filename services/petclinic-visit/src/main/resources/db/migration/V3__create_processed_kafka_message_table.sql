CREATE TABLE processed_kafka_message (
    id BIGSERIAL PRIMARY KEY,
    message_id VARCHAR(100) NOT NULL,
    message_type VARCHAR(100) NOT NULL,
    consumer_group VARCHAR(100) NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    UNIQUE (message_id, consumer_group)
);

CREATE INDEX idx_processed_kafka_message_group_type
    ON processed_kafka_message (consumer_group, message_type);


CREATE TABLE ai_daily_usage (
    office_id uuid NOT NULL REFERENCES offices(id),
    usage_day date NOT NULL,
    reserved_tokens bigint NOT NULL CHECK (reserved_tokens >= 0),
    PRIMARY KEY (office_id, usage_day)
);
ALTER TABLE users ADD CONSTRAINT uq_ai_user_office UNIQUE (office_id, id);
CREATE TABLE ai_attempts (
    id uuid PRIMARY KEY,
    office_id uuid NOT NULL REFERENCES offices(id),
    user_id uuid NOT NULL,
    operation_id uuid NOT NULL,
    part integer NOT NULL,
    task varchar(20) NOT NULL,
    provider varchar(40) NOT NULL,
    model text NOT NULL,
    started_at timestamptz NOT NULL DEFAULT now(),
    finished_at timestamptz,
    prompt_version varchar(32) NOT NULL DEFAULT 'fictional-eval-v1',
    reserved_tokens integer NOT NULL,
    input_tokens integer,
    output_tokens integer,
    outcome varchar(32) NOT NULL DEFAULT 'UNKNOWN',
    FOREIGN KEY (office_id, user_id) REFERENCES users(office_id, id)
);
CREATE INDEX ai_attempts_office_operation ON ai_attempts(office_id, operation_id);

# ai-svc DB 스키마

```sql
CREATE SCHEMA IF NOT EXISTS ai_svc;
SET search_path TO ai_svc;

CREATE TABLE prompt_template (
    prompt_id           VARCHAR(40) PRIMARY KEY,
    feature             VARCHAR(40) NOT NULL,
    version             VARCHAR(40) NOT NULL,
    template_text       TEXT NOT NULL,
    model_name          VARCHAR(80) NOT NULL,
    active              BOOLEAN NOT NULL DEFAULT FALSE,
    regression_passed   BOOLEAN NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_prompt_feature_version UNIQUE (feature, version)
);

CREATE TABLE ai_inference_result (
    inference_id      VARCHAR(80) PRIMARY KEY,
    instructor_id     VARCHAR(40) NOT NULL,
    feature           VARCHAR(40) NOT NULL,
    request_hash      VARCHAR(128) NOT NULL,
    request_json      JSONB NOT NULL,
    response_json     JSONB NOT NULL,
    source            VARCHAR(20) NOT NULL CHECK (source IN ('llm', 'cache', 'rule', 'parser')),
    model_used        VARCHAR(80) NOT NULL,
    latency_ms        INTEGER NOT NULL CHECK (latency_ms >= 0),
    input_tokens      INTEGER NOT NULL DEFAULT 0 CHECK (input_tokens >= 0),
    output_tokens     INTEGER NOT NULL DEFAULT 0 CHECK (output_tokens >= 0),
    prompt_version    VARCHAR(40),
    fallback_used     BOOLEAN NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE inference_feedback (
    feedback_id      VARCHAR(40) PRIMARY KEY,
    inference_id     VARCHAR(80) NOT NULL REFERENCES ai_inference_result(inference_id),
    feature          VARCHAR(40) NOT NULL,
    rating           VARCHAR(20) NOT NULL CHECK (rating IN ('HELPFUL', 'NOT_HELPFUL', 'WRONG')),
    corrected_text   TEXT,
    submitted_by     VARCHAR(40) NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE ai_usage_record (
    usage_id             VARCHAR(40) PRIMARY KEY,
    instructor_id         VARCHAR(40) NOT NULL,
    feature               VARCHAR(40) NOT NULL,
    usage_month           VARCHAR(7) NOT NULL,
    request_count         INTEGER NOT NULL DEFAULT 0 CHECK (request_count >= 0),
    input_tokens          INTEGER NOT NULL DEFAULT 0 CHECK (input_tokens >= 0),
    output_tokens         INTEGER NOT NULL DEFAULT 0 CHECK (output_tokens >= 0),
    estimated_cost_krw    INTEGER NOT NULL DEFAULT 0 CHECK (estimated_cost_krw >= 0),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_ai_usage_month UNIQUE (instructor_id, feature, usage_month)
);

CREATE UNIQUE INDEX uq_prompt_active_feature ON prompt_template(feature) WHERE active = TRUE;
CREATE INDEX idx_ai_inference_instructor_feature ON ai_inference_result(instructor_id, feature, created_at);
CREATE INDEX idx_ai_inference_request_hash ON ai_inference_result(feature, request_hash);
CREATE INDEX idx_feedback_inference ON inference_feedback(inference_id);
CREATE INDEX idx_usage_instructor_month ON ai_usage_record(instructor_id, usage_month);
```

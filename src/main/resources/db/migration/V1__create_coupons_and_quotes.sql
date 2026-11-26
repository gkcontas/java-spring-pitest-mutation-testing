CREATE TABLE coupons (
    code             VARCHAR(32)   PRIMARY KEY,
    percent_off      INTEGER       NOT NULL CHECK (percent_off BETWEEN 1 AND 100),
    max_discount     NUMERIC(12,2) NOT NULL CHECK (max_discount > 0),
    min_subtotal     NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (min_subtotal >= 0),
    valid_until      DATE          NOT NULL,
    max_redemptions  INTEGER       NOT NULL CHECK (max_redemptions > 0),
    redemptions      INTEGER       NOT NULL DEFAULT 0 CHECK (redemptions >= 0),
    version          BIGINT        NOT NULL DEFAULT 0
);

CREATE TABLE quotes (
    id               UUID          PRIMARY KEY,
    customer_tier    VARCHAR(16)   NOT NULL,
    coupon_code      VARCHAR(32)   REFERENCES coupons (code),
    subtotal         NUMERIC(12,2) NOT NULL,
    volume_discount  NUMERIC(12,2) NOT NULL,
    tier_discount    NUMERIC(12,2) NOT NULL,
    coupon_discount  NUMERIC(12,2) NOT NULL,
    shipping         NUMERIC(12,2) NOT NULL,
    tax              NUMERIC(12,2) NOT NULL,
    total            NUMERIC(12,2) NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL
);

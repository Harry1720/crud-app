CREATE TABLE IF NOT EXISTS notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    type VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    ref_type VARCHAR(50),
    ref_id VARCHAR(64),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS refund_requests (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL REFERENCES bookings(id),
    requested_by UUID NOT NULL REFERENCES users(id),
    reason VARCHAR(1000) NOT NULL,
    refund_amount BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW',
    reviewed_by UUID REFERENCES users(id),
    reviewed_at TIMESTAMPTZ,
    reviewed_comment VARCHAR(1000),
    accounting_by UUID REFERENCES users(id),
    accounting_at TIMESTAMPTZ,
    accounting_comment VARCHAR(1000),
    rejection_reason VARCHAR(1000),
    process_instance_id VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_events_status_deleted ON events (status, deleted_at);
CREATE INDEX IF NOT EXISTS idx_bookings_user_status ON bookings (user_id, status);
CREATE INDEX IF NOT EXISTS idx_notifications_user_read ON notifications (user_id, is_read, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_refund_requests_status ON refund_requests (status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_refund_requests_booking ON refund_requests (booking_id);

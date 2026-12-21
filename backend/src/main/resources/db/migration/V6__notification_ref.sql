-- Thông báo nhắc hạn gắn với dòng mượn (loan_items.id) để job hằng ngày không gửi trùng trong ngày.
ALTER TABLE notifications ADD COLUMN ref_id BIGINT;

CREATE INDEX idx_notifications_type_ref ON notifications (type, ref_id, created_at);

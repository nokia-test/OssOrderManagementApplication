-- Users table
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'OPERATOR', 'API_USER')),
    active BOOLEAN NOT NULL DEFAULT true,
    created_on TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_on TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Orders table
CREATE TABLE orders (
    id VARCHAR(100) PRIMARY KEY,
    customer_id VARCHAR(50) NOT NULL,
    customer_name VARCHAR(255) NOT NULL,
    service_type VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'FAILED')),
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    created_on TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_on TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    scheduled_date TIMESTAMP,
    description TEXT,
    retry_count INTEGER NOT NULL DEFAULT 0,
    error_message TEXT,
    created_by VARCHAR(50)
);

-- Provisioning Tasks table
CREATE TABLE provisioning_tasks (
    id BIGSERIAL PRIMARY KEY,
    order_id VARCHAR(100) NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    task_id VARCHAR(100) NOT NULL UNIQUE,
    request_payload TEXT NOT NULL,
    response_payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'FAILED')),
    created_on TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_on TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    nsp_request_id VARCHAR(100),
    execution_time BIGINT
);

-- Retry Logs table
CREATE TABLE retry_logs (
    id BIGSERIAL PRIMARY KEY,
    order_id VARCHAR(100) NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    attempt_count INTEGER NOT NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    retry_reason TEXT,
    initiated_by VARCHAR(50),
    retry_result VARCHAR(20) CHECK (retry_result IN ('SUCCESS', 'FAILED', 'IN_PROGRESS'))
);

-- Audit Logs table
CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(50),
    order_id VARCHAR(100),
    action VARCHAR(100) NOT NULL,
    request_data TEXT,
    response_data TEXT,
    ip_address VARCHAR(45),
    user_agent TEXT,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    level VARCHAR(10) NOT NULL DEFAULT 'INFO' CHECK (level IN ('INFO', 'WARN', 'ERROR'))
);

-- Indexes for better performance
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_customer_id ON orders(customer_id);
CREATE INDEX idx_orders_created_on ON orders(created_on);
CREATE INDEX idx_orders_service_type ON orders(service_type);
CREATE INDEX idx_orders_priority ON orders(priority);

CREATE INDEX idx_provisioning_tasks_order_id ON provisioning_tasks(order_id);
CREATE INDEX idx_provisioning_tasks_status ON provisioning_tasks(status);
CREATE INDEX idx_provisioning_tasks_task_id ON provisioning_tasks(task_id);
CREATE INDEX idx_provisioning_tasks_nsp_request_id ON provisioning_tasks(nsp_request_id);

CREATE INDEX idx_retry_logs_order_id ON retry_logs(order_id);
CREATE INDEX idx_retry_logs_timestamp ON retry_logs(timestamp);

CREATE INDEX idx_audit_logs_user_id ON audit_logs(user_id);
CREATE INDEX idx_audit_logs_order_id ON audit_logs(order_id);
CREATE INDEX idx_audit_logs_timestamp ON audit_logs(timestamp);
CREATE INDEX idx_audit_logs_action ON audit_logs(action);

-- Insert sample data
INSERT INTO users (user_id, email, full_name, role) VALUES
    ('admin', 'admin@company.com', 'System Administrator', 'ADMIN'),
    ('operator1', 'operator1@company.com', 'OSS Operator 1', 'OPERATOR'),
    ('apiuser', 'api@company.com', 'API User', 'API_USER');

-- Sample orders for testing
INSERT INTO orders (id, customer_id, customer_name, service_type, status, priority, description, created_by) VALUES
    ('ORD-001', 'CUST001', 'Acme Corporation', 'L2VPN', 'COMPLETED', 'HIGH', 'L2VPN service for branch office', 'operator1'),
    ('ORD-002', 'CUST002', 'TechStart Inc', 'L3VPN', 'FAILED', 'MEDIUM', 'L3VPN connectivity setup', 'operator1'),
    ('ORD-003', 'CUST003', 'Global Enterprise', 'Internet', 'IN_PROGRESS', 'LOW', 'Internet access upgrade', 'operator1'),
    ('ORD-004', 'CUST004', 'Manufacturing Co', 'Ethernet', 'PENDING', 'CRITICAL', 'Dedicated Ethernet connection', 'operator1');

-- Sample provisioning tasks
INSERT INTO provisioning_tasks (order_id, task_id, request_payload, response_payload, status) VALUES
    ('ORD-001', 'TASK-001', '{"service": {"type": "L2VPN", "bandwidth": "100Mbps"}}', '{"status": "success", "requestId": "NSP-123"}', 'COMPLETED'),
    ('ORD-002', 'TASK-002', '{"service": {"type": "L3VPN", "sites": ["Site1", "Site2"]}}', '{"error": "Timeout"}', 'FAILED'),
    ('ORD-003', 'TASK-003', '{"service": {"type": "Internet", "speed": "1Gbps"}}', null, 'IN_PROGRESS'),
    ('ORD-004', 'TAS
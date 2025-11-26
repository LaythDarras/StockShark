CREATE TABLE purchase_request (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT REFERENCES product(id),
    quantity INTEGER NOT NULL,
    urgency VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'Pending Approval',
    request_date DATE NOT NULL DEFAULT CURRENT_DATE,
    justification TEXT,
    document_path VARCHAR(255),
    CONSTRAINT valid_urgency CHECK (urgency IN ('Low', 'Medium', 'High')),
    CONSTRAINT valid_status CHECK (status IN ('Pending Approval', 'Approved', 'Completed', 'Rejected'))
);

CREATE INDEX idx_purchase_request_status ON purchase_request(status);
CREATE INDEX idx_purchase_request_product ON purchase_request(product_id);

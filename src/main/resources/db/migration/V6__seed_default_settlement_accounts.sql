-- Default accounts required by the payment-settlement configuration. Stable IDs
-- make local and operational bootstrap deterministic.
INSERT INTO accounts (id, code, name)
VALUES
    ('8b55c1c6-7527-48b0-b14f-0b3a6a924a01', 'MPESA_CLEARING', 'M-Pesa clearing account'),
    ('ebbd6c42-3100-4be7-afd0-0b3a6a924a02', 'CUSTOMER_RECEIPTS', 'Customer receipts account')
ON CONFLICT (code) DO NOTHING;

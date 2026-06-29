-- Extensions are created by the centralized database bootstrap.

-- ========================
-- USERS
-- ========================
CREATE TABLE users (
                       user_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       phone VARCHAR(15) UNIQUE NOT NULL ,
    email TEXT UNIQUE,
    password_hash TEXT NOT NULL,
    full_name TEXT NOT NULL,
    avatar_url TEXT,
    role VARCHAR(20) NOT NULL CHECK (role IN (
        'PASSENGER', 'ADMIN', 'OPERATOR'
    )) DEFAULT 'PASSENGER',
    user_type VARCHAR(20) NOT NULL CHECK (user_type IN (
        'REGULAR', 'STUDENT', 'SENIOR', 'DISABLED'
    )) DEFAULT 'REGULAR',
    is_active BOOLEAN DEFAULT TRUE,
    phone_verified BOOLEAN NOT NULL DEFAULT FALSE,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    kyc_status VARCHAR(20) NOT NULL DEFAULT 'NOT_SUBMITTED' CHECK (kyc_status IN (
        'NOT_SUBMITTED', 'PENDING', 'APPROVED', 'REJECTED'
    )),
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    failed_verification_attempts INT DEFAULT 0,
    verification_lock_until TIMESTAMPTZ
);

-- Trigger to auto-update 'updated_at' on row updates
CREATE OR REPLACE FUNCTION update_timestamp()
RETURNS TRIGGER AS $$
BEGIN
   NEW.updated_at = CURRENT_TIMESTAMP;
RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION update_timestamp();


-- OPERATORS
CREATE TABLE operators (
                           operator_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                           user_id UUID UNIQUE NOT NULL,
                           employee_id UUID UNIQUE NOT NULL DEFAULT gen_random_uuid(),
                           operator_type VARCHAR(20) NOT NULL CHECK (operator_type IN (
                                                                                       'DRIVER', 'CONDUCTOR', 'SUPERVISOR', 'MECHANIC', 'DISPATCHER'
                               )),
                           employment_status VARCHAR(20) DEFAULT 'ACTIVE' CHECK (employment_status IN (
                                                                                                       'ACTIVE', 'INACTIVE', 'SUSPENDED', 'TERMINATED', 'ON_LEAVE'
                               )),
                           hire_date DATE NOT NULL,
                           termination_date DATE,
                           created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
                           updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
                           FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- OPERATOR DOCUMENTS
CREATE TABLE operator_documents (
                                    document_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                    operator_id UUID NOT NULL,
                                    document_type VARCHAR(50) NOT NULL CHECK (document_type IN (
                                                                                                'DRIVING_LICENSE', 'CERTIFICATION', 'TRAINING_RECORD', 'MEDICAL_CERTIFICATE'
                                        )),
                                    document_number TEXT NOT NULL,
                                    expiry_date DATE,
                                    verification_status VARCHAR(20) DEFAULT 'PENDING' CHECK (verification_status IN (
                                                                                                                     'PENDING', 'VERIFIED', 'EXPIRED', 'REJECTED'
                                        )),
                                    s3_path TEXT NOT NULL,
                                    notes TEXT,
                                    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
                                    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
                                    FOREIGN KEY (operator_id) REFERENCES operators(operator_id) ON DELETE CASCADE
);
CREATE INDEX idx_operators_user_id ON operators(user_id);
CREATE INDEX idx_operators_employee_id ON operators(employee_id);
-- ========================
-- USER DOCUMENTS
-- ========================
CREATE TABLE user_documents (
                                doc_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                user_id UUID NOT NULL,
                                doc_type VARCHAR(20) NOT NULL CHECK (doc_type IN (
                                                                                  'STUDENT_ID', 'PHOTO', 'CITIZENSHIP', 'PASSPORT', 'DISABILITY_CERTIFICATE', 'DRIVING_LICENSE', 'SENIOR_CITIZEN_CARD', 'OTHER'
    )) DEFAULT 'OTHER',
    verification_purpose VARCHAR(30) CHECK (verification_purpose IN (
        'STUDENT_DISCOUNT', 'SENIOR_DISCOUNT', 'IDENTITY_VERIFICATION', 'DISABILITY_DISCOUNT', 'OTHER'
    )) DEFAULT 'IDENTITY_VERIFICATION',
    s3_path TEXT NOT NULL,
    status VARCHAR(20) DEFAULT 'PENDING' CHECK (status IN (
        'PENDING', 'APPROVED', 'REJECTED', 'EXPIRED', 'PENDING_VERIFICATION'
    )),
    rejection_reason TEXT, -- ⬅️ Added for rejection context
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
verified_at TIMESTAMPTZ,
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
verification_request_id UUID,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
FOREIGN KEY(verification_request_id) REFERENCES verification_requests(request_id) ON DELETE SET NULL
);

CREATE TRIGGER trg_user_documents_updated_at
BEFORE UPDATE ON user_documents
FOR EACH ROW
EXECUTE FUNCTION update_timestamp();

-- ========================
-- VERIFICATION REQUESTS
-- ========================
CREATE TABLE verification_requests (
    request_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    request_type VARCHAR(30) NOT NULL CHECK (request_type IN (
        'IDENTITY_VERIFICATION', 'STUDENT_DISCOUNT', 'SENIOR_DISCOUNT', 'DISABILITY_DISCOUNT'
    )),
    status VARCHAR(20) DEFAULT 'PENDING' CHECK (status IN (
        'PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'
    )),
    rejection_reason TEXT,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- Update user_documents to link to verification requests
ALTER TABLE user_documents ADD COLUMN verification_request_id UUID;
ALTER TABLE user_documents ADD CONSTRAINT fk_verification_request
    FOREIGN KEY (verification_request_id) REFERENCES verification_requests(request_id) ON DELETE SET NULL;

-- ========================
-- OTP VERIFICATIONS
-- ========================
CREATE TABLE otp_verifications (
    otp_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    recipient TEXT NOT NULL,
    verification_type VARCHAR(20) NOT NULL CHECK (verification_type IN (
        'PHONE', 'EMAIL', 'PASSWORD_RESET'
    )),
    code VARCHAR(10) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    is_used BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- ========================
-- VERIFICATION ATTEMPTS
-- ========================
CREATE TABLE verification_attempts (
    attempt_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    attempt_type VARCHAR(20) NOT NULL,
    attempt_count INT NOT NULL DEFAULT 1,
    last_attempt TIMESTAMPTZ NOT NULL,
    failed_attempts INT DEFAULT 0, -- ⬅️ Brute force prevention support
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    UNIQUE (user_id, attempt_type) -- ⬅️ Ensures only one row per (user, type)
);

-- ========================
-- INDEXES
-- ========================
CREATE INDEX idx_otp_user_recipient ON otp_verifications(user_id, recipient);
CREATE INDEX idx_otp_expiry ON otp_verifications(expires_at);
CREATE INDEX idx_users_phone ON users(phone);
CREATE INDEX idx_docs_user ON user_documents(user_id);

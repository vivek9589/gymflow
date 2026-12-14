CREATE TABLE registration_requests
(
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    -- Personal Details
    name VARCHAR(150) NOT NULL,

    phone VARCHAR(10) NOT NULL,

    email VARCHAR(150),

    gender VARCHAR(20),

    dob DATE,

    blood_group VARCHAR(10),

    weight DOUBLE,

    height DOUBLE,

    occupation VARCHAR(150),

    father_name VARCHAR(150),

    permanent_address TEXT,

    medical_conditions TEXT,

    remarks TEXT,

    profile_picture_url VARCHAR(500),

    -- Gym & Plan
    gym_id BIGINT NOT NULL,

    plan_id BIGINT NOT NULL,

    -- Payment Snapshot
    payment_mode VARCHAR(30) NOT NULL,

    amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,

    payment_status VARCHAR(30) NOT NULL,

    -- Registration Workflow
    registration_status VARCHAR(30) NOT NULL,

    approved_at TIMESTAMP NULL,

    rejection_reason TEXT,

    deleted BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_registration_gym
        FOREIGN KEY (gym_id)
        REFERENCES gyms(id),

    CONSTRAINT fk_registration_plan
        FOREIGN KEY (plan_id)
        REFERENCES plans(id)
);


CREATE INDEX idx_registration_phone
ON registration_requests(phone);

CREATE INDEX idx_registration_gym
ON registration_requests(gym_id);

CREATE INDEX idx_registration_status
ON registration_requests(registration_status);

CREATE INDEX idx_registration_created_at
ON registration_requests(created_at);

CREATE INDEX idx_registration_gym_status
ON registration_requests(gym_id, registration_status);
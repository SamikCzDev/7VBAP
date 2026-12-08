CREATE TABLE app_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_app_user_email UNIQUE (email)
);

CREATE TABLE sport (
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    name VARCHAR(60) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_sport_name UNIQUE (name)
);

CREATE TABLE equipment (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    name           VARCHAR(80)    NOT NULL,
    rental_price   DECIMAL(10, 2) NOT NULL,
    total_quantity INT            NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_equipment_name UNIQUE (name)
);

CREATE TABLE venue (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    name         VARCHAR(120)   NOT NULL,
    address      VARCHAR(200)   NOT NULL,
    city         VARCHAR(80)    NOT NULL,
    surface      VARCHAR(30)    NOT NULL,
    indoor       BIT(1)         NOT NULL,
    capacity     INT            NOT NULL,
    hourly_price DECIMAL(10, 2) NOT NULL,
    opens_at     TIME           NOT NULL,
    closes_at    TIME           NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_venue_opening_hours CHECK (closes_at > opens_at)
);

CREATE INDEX ix_venue_city ON venue (city);

-- M:N venue <-> sport
CREATE TABLE venue_sport (
    venue_id BIGINT NOT NULL,
    sport_id BIGINT NOT NULL,
    PRIMARY KEY (venue_id, sport_id),
    CONSTRAINT fk_venue_sport_venue FOREIGN KEY (venue_id) REFERENCES venue (id) ON DELETE CASCADE,
    CONSTRAINT fk_venue_sport_sport FOREIGN KEY (sport_id) REFERENCES sport (id)
);

-- M:N venue <-> equipment: which equipment can be rented at which venue
CREATE TABLE venue_equipment (
    venue_id     BIGINT NOT NULL,
    equipment_id BIGINT NOT NULL,
    PRIMARY KEY (venue_id, equipment_id),
    CONSTRAINT fk_venue_equipment_venue FOREIGN KEY (venue_id) REFERENCES venue (id) ON DELETE CASCADE,
    CONSTRAINT fk_venue_equipment_equipment FOREIGN KEY (equipment_id) REFERENCES equipment (id)
);

CREATE TABLE reservation (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    user_id     BIGINT         NOT NULL,
    venue_id    BIGINT         NOT NULL,
    start_time  DATETIME       NOT NULL,
    end_time    DATETIME       NOT NULL,
    status      VARCHAR(20)    NOT NULL,
    total_price DECIMAL(10, 2) NOT NULL,
    note        VARCHAR(500),
    created_at  DATETIME       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_reservation_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT fk_reservation_venue FOREIGN KEY (venue_id) REFERENCES venue (id),
    CONSTRAINT ck_reservation_time CHECK (end_time > start_time)
);

CREATE INDEX ix_reservation_venue_time ON reservation (venue_id, start_time, end_time);

-- M:N reservation <-> equipment with an attribute (rented quantity)
CREATE TABLE reservation_equipment (
    reservation_id BIGINT NOT NULL,
    equipment_id   BIGINT NOT NULL,
    quantity       INT    NOT NULL,
    PRIMARY KEY (reservation_id, equipment_id),
    CONSTRAINT fk_reservation_equipment_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (id) ON DELETE CASCADE,
    CONSTRAINT fk_reservation_equipment_equipment FOREIGN KEY (equipment_id) REFERENCES equipment (id),
    CONSTRAINT ck_reservation_equipment_quantity CHECK (quantity > 0)
);

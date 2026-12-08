CREATE TABLE short_url (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    short_code   VARCHAR(7)    CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    original_url VARCHAR(2048) NOT NULL,
    created_at   TIMESTAMP(6)  NOT NULL,
    CONSTRAINT pk_short_url PRIMARY KEY (id),
    CONSTRAINT uk_short_url_short_code UNIQUE KEY (short_code)
);

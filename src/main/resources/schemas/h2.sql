CREATE TABLE IF NOT EXISTS `hmccmannequins_mannequins`
(
    id        BINARY(16) PRIMARY KEY,
    owner     BINARY(16)  NULL,
    type_id   VARCHAR(64) NOT NULL,
    world     VARCHAR(64) NOT NULL,
    x         DOUBLE      NOT NULL,
    y         DOUBLE      NOT NULL,
    z         DOUBLE      NOT NULL,
    placed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS `hmccmannequins_idx_owner` ON `hmccmannequins_mannequins` (owner);
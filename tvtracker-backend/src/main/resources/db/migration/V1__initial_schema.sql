CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE shows (
    id BIGSERIAL PRIMARY KEY,
    tvdb_id BIGINT UNIQUE,
    name VARCHAR(255) NOT NULL,
    img_link VARCHAR(255),
    score BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE episodes (
    id BIGSERIAL PRIMARY KEY,
    show_id BIGINT NOT NULL,
    season_number INTEGER NOT NULL,
    episode_number INTEGER NOT NULL,
    name VARCHAR(255),
    air_date DATE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    description VARCHAR(255),
    img_link VARCHAR(255),
    CONSTRAINT fk_episodes_show
        FOREIGN KEY (show_id) REFERENCES shows(id) ON DELETE CASCADE,
    CONSTRAINT uq_episode
        UNIQUE (show_id, season_number, episode_number)
);

CREATE INDEX idx_episodes_show_airdate
    ON episodes(show_id, air_date);

CREATE TABLE user_shows (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    show_id BIGINT NOT NULL,
    favorite BOOLEAN NOT NULL DEFAULT FALSE,
    rating INTEGER,
    status VARCHAR(255) NOT NULL,
    CONSTRAINT fk_user_shows_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_shows_show
        FOREIGN KEY (show_id) REFERENCES shows(id) ON DELETE CASCADE,
    CONSTRAINT uk_user_show UNIQUE (user_id, show_id)
);

CREATE TABLE user_episodes (
    id BIGSERIAL PRIMARY KEY,
    user_show_id BIGINT NOT NULL,
    episode_id BIGINT NOT NULL,
    watched_at TIMESTAMP,
    CONSTRAINT fk_user_episodes_user_show
        FOREIGN KEY (user_show_id) REFERENCES user_shows(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_episodes_episode
        FOREIGN KEY (episode_id) REFERENCES episodes(id) ON DELETE CASCADE,
    CONSTRAINT uk_user_episode UNIQUE (user_show_id, episode_id)
);

CREATE TABLE watched_episodes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    episode_id BIGINT NOT NULL,
    watched_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_watched_episodes_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_watched_episodes_episode
        FOREIGN KEY (episode_id) REFERENCES episodes(id) ON DELETE CASCADE
);

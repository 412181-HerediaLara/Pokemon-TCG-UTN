  -- ============================================================
-- SEED DATA — Pokémon TCG Clone (Base Set real cards)
-- ============================================================

-- USUARIOS
INSERT INTO user (user_id, username, password_hash, email, img_url, active, creation_date, role, failed_login_attempts, locked_until, version)
VALUES
('550e8400-e29b-41d4-a716-446655440001', 'ash_ketchum', '$2a$10$WtUGlJtM3nAXLoGvYs69w.34RYtmrjWAVE1i4/IWdkyPKGOeB7u.m', 'ash@pallet.town',       NULL, true, CURRENT_TIMESTAMP, 'PLAYER', 0, NULL, 0),
('550e8400-e29b-41d4-a716-446655440002', 'gary_oak',    '$2a$10$wvL0KQSHg7FS1bR4Lkw.7eUK4YIqPyfpXokXnbogAwA0vDi.7Hnke', 'gary@pallet.town',       NULL, true, CURRENT_TIMESTAMP, 'PLAYER', 0, NULL, 0),
('550e8400-e29b-41d4-a716-446655440003', 'UsuarioTest', '$2b$10$adHaabybyt3aoT1lt3UUcuEK1yNvlyIKi331g.xuadhHiREadUKCG',  'test@usuariotest.com', NULL, true, CURRENT_TIMESTAMP, 'PLAYER', 0, NULL, 0);



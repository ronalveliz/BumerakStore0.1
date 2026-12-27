ALTER TABLE stores
    ADD COLUMN show_bank_to_buyer BIT(1) NOT NULL DEFAULT b'0',
    ADD COLUMN show_yape_to_buyer BIT(1) NOT NULL DEFAULT b'0';

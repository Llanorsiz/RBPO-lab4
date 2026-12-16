CREATE USER 'sp_app'@'localhost' IDENTIFIED BY '<пароль>';
GRANT SELECT, INSERT, UPDATE, DELETE ON software_products_db_4.* TO 'sp_app'@'localhost';

CREATE USER 'sp_readonly'@'localhost' IDENTIFIED BY '<пароль>';
GRANT SELECT ON software_products_db_4.* TO 'sp_readonly'@'localhost';
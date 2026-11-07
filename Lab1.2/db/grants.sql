-- Give the app's MySQL user (created by docker-compose via MYSQL_USER)
-- full access to store_db. Runs after schema.sql.
GRANT ALL PRIVILEGES ON store_db.* TO 'store_user'@'%';
FLUSH PRIVILEGES;

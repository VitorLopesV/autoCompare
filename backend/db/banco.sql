-- Cria o usuário e o banco do AutoCompare no PostgreSQL (porta 5432).
-- Usuário: autocompare | Senha: autocompare | Banco: autocompare
-- As tabelas NÃO são criadas aqui: o back-end cria sozinho (Flyway) quando liga.
-- Pode rodar de novo sem problema.
--
-- Como rodar (pede a senha do administrador "postgres"):
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -h localhost -p 5432 -U postgres -f backend\db\banco.sql

SELECT 'CREATE ROLE autocompare LOGIN PASSWORD ''autocompare'''
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'autocompare')
\gexec

ALTER ROLE autocompare WITH LOGIN PASSWORD 'autocompare';

SELECT 'CREATE DATABASE autocompare OWNER autocompare ENCODING ''UTF8'' TEMPLATE template0'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'autocompare')
\gexec

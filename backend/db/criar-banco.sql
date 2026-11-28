-- Cria o usuário e o banco do AutoCompare no PostgreSQL instalado no computador.
-- Rode pelo criar-banco.ps1 (ele passa a senha em :senha). Pode rodar de novo sem problema:
-- o que já existe é mantido e a senha do usuário é atualizada.

SELECT format('CREATE ROLE autocompare LOGIN PASSWORD %L', :'senha')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'autocompare')
\gexec

SELECT format('ALTER ROLE autocompare WITH LOGIN PASSWORD %L', :'senha')
\gexec

SELECT 'CREATE DATABASE autocompare OWNER autocompare ENCODING ''UTF8'' TEMPLATE template0'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'autocompare')
\gexec

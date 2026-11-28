<#
  Cria o banco "autocompare" no PostgreSQL instalado neste computador.

  - Gera uma senha para o usuário "autocompare" (se ainda não houver) e grava em backend/.env.
  - Usa o psql do PostgreSQL instalado. Ele vai pedir a senha do administrador "postgres":
    é a senha que você escolheu ao instalar o PostgreSQL.

  Uso (na pasta do projeto):
    powershell -ExecutionPolicy Bypass -File backend\db\criar-banco.ps1
#>
$ErrorActionPreference = 'Stop'

$backend = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $backend '.env'
$example = Join-Path $backend '.env.example'

$psql = Get-ChildItem 'C:\Program Files\PostgreSQL\*\bin\psql.exe' -ErrorAction SilentlyContinue |
  Sort-Object FullName -Descending | Select-Object -First 1
if (-not $psql) {
  Write-Error 'Não encontrei o psql em C:\Program Files\PostgreSQL. O PostgreSQL está instalado?'
}

if (-not (Test-Path $envFile)) {
  Copy-Item $example $envFile
  Write-Host 'Criei backend\.env a partir do .env.example.'
}

$lines = Get-Content $envFile
$senhaLinha = $lines | Where-Object { $_ -match '^DB_PASSWORD=' } | Select-Object -First 1
$senha = if ($senhaLinha) { $senhaLinha.Substring('DB_PASSWORD='.Length).Trim() } else { '' }

if (-not $senha) {
  $chars = [char[]]'abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789'
  $bytes = New-Object byte[] 24
  [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
  $senha = -join ($bytes | ForEach-Object { $chars[$_ % $chars.Length] })
  if ($senhaLinha) {
    $lines = $lines | ForEach-Object { if ($_ -match '^DB_PASSWORD=') { "DB_PASSWORD=$senha" } else { $_ } }
  } else {
    $lines += "DB_PASSWORD=$senha"
  }
  $utf8 = New-Object System.Text.UTF8Encoding($false)
  [System.IO.File]::WriteAllLines($envFile, $lines, $utf8)
  Write-Host 'Gerei uma senha para o usuário autocompare e guardei em backend\.env.'
}

Write-Host ''
Write-Host "Usando $($psql.FullName)"
Write-Host 'Digite a senha do administrador "postgres" quando o psql pedir.'
& $psql.FullName -h localhost -U postgres -d postgres -v ON_ERROR_STOP=1 -v "senha=$senha" -f (Join-Path $PSScriptRoot 'criar-banco.sql')
if ($LASTEXITCODE -ne 0) {
  Write-Error 'O psql não conseguiu criar o banco. Confira a senha do administrador e tente de novo.'
}

Write-Host ''
Write-Host 'Pronto: banco "autocompare" criado. Agora rode o back-end: cd backend; .\mvnw spring-boot:run'

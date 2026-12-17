#!/usr/bin/env bash
set -euo pipefail

if [[ "${DATABASE_URL:-}" == mysql://* ]]; then
  eval "$(python3 - <<'PY'
import os
import shlex
from urllib.parse import unquote, urlparse

parsed = urlparse(os.environ['DATABASE_URL'])
host = parsed.hostname or 'localhost'
port = parsed.port or 3306
database = parsed.path.lstrip('/')
jdbc = (
    f'jdbc:mysql://{host}:{port}/{database}'
    '?useSSL=true&sslMode=REQUIRED&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata'
)
print('export DB_URL=' + shlex.quote(jdbc))
if parsed.username:
    print('export DB_USERNAME=' + shlex.quote(unquote(parsed.username)))
if parsed.password:
    print('export DB_PASSWORD=' + shlex.quote(unquote(parsed.password)))
PY
)"
fi

cd "$(dirname "$0")/../backend"
exec mvn -q spring-boot:run

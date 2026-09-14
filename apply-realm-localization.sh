#!/bin/bash

# Reaplica as traduções de Realm Localization versionadas em i18n/realm-localization/
# no Keycloak. É um merge (POST /admin/realms/{realm}/localization/{locale}) — não
# apaga chaves existentes que não estejam nos JSONs.
#
# Uso:
#   ./apply-realm-localization.sh
#
# Por padrão aponta pro Keycloak local do docker-compose (http://localhost:8181,
# admin/admin). Pra rodar contra outro ambiente, sobrescreva as env vars:
#
#   KEYCLOAK_URL=https://auth.bonde.org \
#   KEYCLOAK_ADMIN_USER=admin \
#   KEYCLOAK_ADMIN_PASSWORD='...' \
#   ./apply-realm-localization.sh
#
# Cada arquivo em i18n/realm-localization/ deve se chamar <realm>-<locale>.json
# (ex: bonde-pt-BR.json aplica no realm "bonde", locale "pt-BR").
#
# Pré-requisito (não coberto por este script): os realms precisam estar com
# Internationalization habilitada e supportedLocales/defaultLocale configurados.
# Veja i18n/realm-localization/README.md.

set -euo pipefail

if [ "${1:-}" = "--help" ] || [ "${1:-}" = "-h" ]; then
    sed -n '3,25p' "$0"
    exit 0
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOCALIZATION_DIR="$SCRIPT_DIR/i18n/realm-localization"

KEYCLOAK_URL="${KEYCLOAK_URL:-http://localhost:8181}"
KEYCLOAK_ADMIN_USER="${KEYCLOAK_ADMIN_USER:-admin}"
KEYCLOAK_ADMIN_PASSWORD="${KEYCLOAK_ADMIN_PASSWORD:-admin}"

echo "🔐 Obtendo token de autenticação em $KEYCLOAK_URL..."
TOKEN_RESPONSE_FILE=$(mktemp)
TOKEN_HTTP_CODE=$(curl -sS -o "$TOKEN_RESPONSE_FILE" -w "%{http_code}" -X POST "$KEYCLOAK_URL/realms/master/protocol/openid-connect/token" \
    -d 'client_id=admin-cli' \
    -d "username=$KEYCLOAK_ADMIN_USER" \
    -d "password=$KEYCLOAK_ADMIN_PASSWORD" \
    -d 'grant_type=password')

if [ "$TOKEN_HTTP_CODE" -ne 200 ]; then
    echo "❌ Erro ao obter token (HTTP $TOKEN_HTTP_CODE)"
    cat "$TOKEN_RESPONSE_FILE"
    rm -f "$TOKEN_RESPONSE_FILE"
    exit 1
fi

TOKEN=$(sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p' "$TOKEN_RESPONSE_FILE")
rm -f "$TOKEN_RESPONSE_FILE"

if [ -z "$TOKEN" ]; then
    echo "❌ Erro: não foi possível obter o token"
    exit 1
fi

echo "✅ Token obtido"
echo ""

for file in "$LOCALIZATION_DIR"/*.json; do
    filename=$(basename "$file" .json)
    realm="${filename%%-*}"
    locale="${filename#*-}"

    echo "📤 Aplicando $filename.json → realm '$realm', locale '$locale'..."
    RESPONSE_FILE=$(mktemp)
    HTTP_CODE=$(curl -sS -o "$RESPONSE_FILE" -w "%{http_code}" -X POST \
        -H "Authorization: Bearer $TOKEN" \
        -H "Content-Type: application/json" \
        "$KEYCLOAK_URL/admin/realms/$realm/localization/$locale" \
        --data-binary "@$file")

    if [ "$HTTP_CODE" -eq 200 ] || [ "$HTTP_CODE" -eq 204 ]; then
        echo "✅ OK"
    else
        echo "❌ Falha (HTTP $HTTP_CODE)"
        cat "$RESPONSE_FILE"
        rm -f "$RESPONSE_FILE"
        exit 1
    fi
    rm -f "$RESPONSE_FILE"
    echo ""
done

echo "🎉 Todas as traduções foram aplicadas."

#!/usr/bin/env bash
# Configure Vault's database secrets engine to hand out short-lived Postgres creds.
# Run after `kubectl apply -f vault-dev.yaml`, with a port-forward open:
#   kubectl port-forward svc/vault 8200:8200
set -euo pipefail

export VAULT_ADDR=http://localhost:8200
export VAULT_TOKEN=root

vault secrets enable -path=database database || true

# One connection to the Postgres cluster (uses the admin creds to mint roles).
vault write database/config/finflow \
  plugin_name=postgresql-database-plugin \
  allowed_roles="account-service,transfer-service,ledger-service" \
  connection_url="postgresql://{{username}}:{{password}}@postgres:5432/postgres?sslmode=disable" \
  username="finflow" \
  password="finflow"

# One role per service: each GET generates a fresh user that expires in 1h.
for svc in account-service transfer-service ledger-service; do
  vault write database/roles/$svc \
    db_name=finflow \
    creation_statements="CREATE ROLE \"{{name}}\" WITH LOGIN PASSWORD '{{password}}' VALID UNTIL '{{expiration}}'; GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO \"{{name}}\";" \
    default_ttl="1h" \
    max_ttl="24h"
  echo "configured role: $svc"
done

echo "Done. Test with:  vault read database/creds/account-service"

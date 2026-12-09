#!/usr/bin/env bash
# Deploys Postgres (3 DBs), Kafka and Keycloak into the finflow-dev namespace,
# named so the Helm umbrella's DNS wiring (postgres / kafka / keycloak) resolves.
# Run from the repo root, after your kubeconfig points at the EKS cluster.
set -euo pipefail
NS=finflow-dev
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../.." && pwd)"

kubectl create namespace "$NS" --dry-run=client -o yaml | kubectl apply -f -

# ConfigMaps built from the files already in the repo
kubectl -n "$NS" create configmap postgres-init \
  --from-file=init.sql="$ROOT/infra/postgres/init.sql" \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl -n "$NS" create configmap keycloak-realm \
  --from-file=finflow-realm.json="$ROOT/infra/keycloak/finflow-realm.json" \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl -n "$NS" apply -f "$HERE/postgres.yaml"
kubectl -n "$NS" apply -f "$HERE/kafka.yaml"
kubectl -n "$NS" apply -f "$HERE/keycloak.yaml"

echo "Waiting for data stores to become ready..."
kubectl -n "$NS" rollout status deploy/postgres --timeout=180s
kubectl -n "$NS" rollout status deploy/kafka    --timeout=180s
kubectl -n "$NS" rollout status deploy/keycloak --timeout=300s
echo "Data stores are up in namespace $NS."

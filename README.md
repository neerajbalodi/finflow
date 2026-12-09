# FinFlow

An event-sourced banking & payments platform, built as a teaching project on the
same DevOps platform as `enterprise-shop`. Money moves through a **Saga** with
compensation; balances are **event-sourced**; the ledger is **double-entry**;
identity is **OAuth2**; fraud is caught with **Kafka Streams**; and the whole thing
ships via **GitOps** to **EKS**, fully observable.

## The six phases (all complete)

1. **Walking skeleton** — Maven multi-module, gateway + account-service.
2. **Event sourcing + CQRS + Kafka** — balance is a fold over an event log; a
   Kafka-fed projection serves reads.
3. **Transfer Saga + double-entry ledger** — orchestrated debit → credit → post,
   with compensation; the ledger always nets to zero.
4. **Keycloak + fraud + notification** — JWT at the gateway; a Kafka Streams
   detector flags transfers and the saga claws them back.
5. **Containerize + EKS + Vault** — Dockerfiles, Helm umbrella, Terraform, Jenkins,
   dynamic DB credentials.
6. **GitOps + observability** — ArgoCD, and metrics/logs/traces in Grafana.

## Services

| Service              | Port | Responsibility                                      |
|----------------------|------|-----------------------------------------------------|
| api-gateway          | 8080 | Entry point; validates Keycloak JWT                 |
| account-service      | 8081 | Event-sourced accounts; CQRS read model             |
| transfer-service     | 8086 | Transfer Saga; reverses fraud-flagged transfers     |
| ledger-service       | 8087 | Double-entry postings                               |
| fraud-service        | 8088 | Kafka Streams scorer → `transfer.flagged`           |
| notification-service | 8089 | Logs transfer events + fraud alerts                 |
| Keycloak             | 8180 | Identity provider (realm `finflow`)                 |

## Run locally

```bash
docker compose -f docker-compose.infra.yml down -v
docker compose -f docker-compose.infra.yml up -d     # Postgres (3 DBs), Kafka, Keycloak
mvn clean package
# run each service (IntelliJ or spring-boot:run): account, ledger, transfer, fraud, notification, gateway
```

Get a token, then drive the gateway on :8080 — see the per-phase demos in git history,
or the quick path:

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/finflow/protocol/openid-connect/token \
  -d grant_type=password -d client_id=finflow-app -d username=alice -d password=password \
  | sed 's/.*"access_token":"\([^"]*\)".*/\1/')
```

## What's new in Phase 6

### GitOps (ArgoCD)
`argocd/application.yaml` points ArgoCD at `helm/umbrella` in this repo. Jenkins no
longer deploys — it builds, pushes images, and bumps the tag in Git; ArgoCD syncs the
cluster to match. **Rollback is `git revert`.**

### Observability (metrics, logs, traces)
- **Metrics** — every service exposes `/actuator/prometheus` (Micrometer). Prometheus
  discovers pods by the `prometheus.io/scrape` annotations the Helm chart adds.
- **Logs** — `logback-spring.xml` emits JSON (LogstashEncoder). The OTel agent injects
  `trace_id`/`span_id` into the MDC, so every log line is linked to its trace. Loki
  ships them to Grafana.
- **Traces** — the OpenTelemetry Java agent (baked into each image) auto-instruments
  HTTP, JDBC and Kafka. Traces go to Tempo via OTLP; the Helm umbrella turns this on
  with `global.tracing.enabled`.

Install the stack with `monitoring/README.md`. Grafana comes with Prometheus, Loki and
Tempo wired as datasources (Tempo's query API is on **3200**, not 3100).

### The capstone demo: one transfer, three signals
1. **Metrics** — Prometheus: request rate/errors/latency per `service`.
2. **Logs** — Loki: `{service="transfer-service"}` shows the saga, each line with a `trace_id`.
3. **Traces** — paste that `trace_id` into Tempo: api-gateway → transfer-service →
   account-service → ledger-service in one waterfall. The async Kafka hops (fraud,
   notification) show up as linked traces, not one span tree — the same teaching point
   from enterprise-shop.

## Deploy to EKS (summary)

```bash
cd infra/terraform && terraform init && terraform apply      # VPC + EKS + ECR
aws eks update-kubeconfig --region ap-south-1 --name finflow-eks
# deploy Postgres/Kafka/Keycloak in-cluster, then either:
#   - Jenkins pipeline (ci/Jenkinsfile), or
#   - ArgoCD (argocd/application.yaml)
# then install the observability stack (monitoring/README.md)
```

## Repo layout

```
finflow/
├── api-gateway/ account-service/ transfer-service/
├── ledger-service/ fraud-service/ notification-service/   # 6 Spring Boot services
├── helm/charts/service/      # generic chart
├── helm/umbrella/            # instantiates it 6x
├── infra/terraform/          # VPC + EKS + ECR
├── infra/vault/              # dynamic DB credentials
├── infra/postgres/ infra/keycloak/
├── monitoring/               # Prometheus/Grafana/Loki/Tempo
├── argocd/                   # GitOps Application
├── ci/Jenkinsfile
└── docker-compose.infra.yml
```

# Observability stack

Install into the `monitoring` namespace, in this order:

```bash
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm repo add grafana https://grafana.github.io/helm-charts
helm repo update

# Metrics + Grafana
helm install kube-prometheus-stack prometheus-community/kube-prometheus-stack \
  -n monitoring --create-namespace \
  -f monitoring/kube-prometheus-stack-values.yaml

# Logs (Loki + Promtail ships every pod's stdout)
helm install loki grafana/loki-stack -n monitoring \
  --set promtail.enabled=true --set loki.isDefault=false

# Traces (Tempo receives OTLP on 4317; query API on 3200)
helm install tempo grafana/tempo -n monitoring
```

The services send OTLP traces to `tempo.monitoring.svc.cluster.local:4317`
(set by the Helm umbrella's `global.tracing.endpoint`). Grafana already has
Prometheus, Loki and Tempo wired as datasources.

## The showcase: one transfer, three signals

1. **Metrics** — Grafana → Explore → Prometheus: `http_server_requests_seconds_count`
   by `service`, or the RED view (rate/errors/duration).
2. **Logs** — Grafana → Explore → Loki: `{service="transfer-service"}` and watch the
   saga log a transfer, including `trace_id`.
3. **Traces** — copy a `trace_id` from a log line into Tempo: one transfer fans out
   across api-gateway → transfer-service → account-service → ledger-service. The
   async Kafka hops (fraud, notification) appear as linked traces, not one waterfall.

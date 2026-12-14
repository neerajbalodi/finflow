# FinFlow Console (lightweight UI)

A single static page that drives FinFlow through the gateway: log in, open accounts,
move money, and watch the event log and API activity live. No build step, no framework.

## Run it

Serve the folder (so it has a real origin for CORS) and open it:

```bash
cd frontend
python3 -m http.server 8000
# open http://localhost:8000
```

In the page's top bar, point it at your environment:
- **Gateway URL** - `http://localhost:8080` locally, or the EKS gateway's `http://<elb-host>:8080`.
- **Keycloak URL** - `http://localhost:8180` locally (port-forward Keycloak in the cluster:
  `kubectl -n finflow-dev port-forward svc/keycloak 8180:8080`).
- User / password default to `alice` / `password`.

Click **Log in**, then:
1. **Open account** - create Alice and Bob.
2. **Transfer money** - pick from/to and an amount; the result shows COMPLETED.
3. Send **>= 10,000** to trip the fraud rule and watch the status flip to **REVERSED**.
4. Click an account to see its **event log**; watch the **Activity** panel for every API call.
5. Paste your **Grafana URL** for the full metrics/logs/traces.

## Requirements
- The gateway must allow CORS (configured in `api-gateway` - global CORS + OPTIONS permit).
- Keycloak client `finflow-app` must allow the browser origin (realm sets Web Origins to `*`).
If login fails with a CORS error, add your page's origin to the client's Web Origins in Keycloak.

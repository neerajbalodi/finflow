# FinFlow deploy/ — per-service GitOps

Each microservice is its own **standalone Helm chart** and its own **ArgoCD Application**.
ArgoCD (not Jenkins) owns deploys; Jenkins only builds and pushes images.

```
deploy/
  charts/<service>/        # standalone Helm chart (Deployment + Service)
    Chart.yaml
    values.yaml            # image repo/tag = the GitOps source of truth
    templates/
  argocd/
    root.yaml              # App-of-Apps: watches deploy/argocd/apps/
    apps/<service>.yaml    # one ArgoCD Application per service -> deploy/charts/<service>
```

## How it works
- `root.yaml` is an App-of-Apps. Apply it once (the `finflow-argocd` pipeline does this);
  it creates the seven per-service Applications under the `argocd` namespace.
- Each per-service Application deploys its chart to the `finflow-dev` namespace with
  automated sync + self-heal, so every service has its own Sync status, Health, and rollback.

## Deploying a new image
Bump `image.tag` in that service's `deploy/charts/<service>/values.yaml`, commit, push.
ArgoCD syncs just that service. (Rollback = `git revert`.)

## Data stores
postgres / kafka / keycloak are deployed by the infra pipeline (outside ArgoCD).

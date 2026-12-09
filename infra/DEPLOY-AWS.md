# Deploying FinFlow to AWS (EKS)

End-to-end runbook. **This costs money** (EKS control plane + 3× t3.large + NAT
gateway, roughly a few hundred rupees per hour) — follow the teardown at the end.

## Prerequisites
- AWS credentials configured (`aws configure`), and the tools: `terraform`,
  `kubectl`, `helm`, `docker`, `aws`.
- Project builds: `mvn clean package` from the repo root.

## 1. Terraform remote state (once)
Edit `infra/terraform/backend.tf` and change the bucket name to something globally
unique, then create the bucket + lock table (commands are in that file's header).

## 2. Provision VPC + EKS + ECR
```bash
cd infra/terraform
terraform init
terraform apply                 # ~15-20 min
aws eks update-kubeconfig --region ap-south-1 --name finflow-eks
kubectl get nodes               # nodes should be Ready
terraform output ecr_repository_urls
```

## 3. Build & push images to ECR
```bash
ACCOUNT=$(aws sts get-caller-identity --query Account --output text)
REG=$ACCOUNT.dkr.ecr.ap-south-1.amazonaws.com
aws ecr get-login-password --region ap-south-1 | docker login --username AWS --password-stdin $REG
for s in api-gateway account-service transfer-service ledger-service fraud-service notification-service; do
  docker build -t $REG/finflow/$s:v1 ./$s
  docker push  $REG/finflow/$s:v1
done
```

## 4. Deploy the data stores in-cluster
Postgres (with the 3 databases), Kafka and Keycloak, named so the app's DNS wiring
(`postgres`, `kafka`, `keycloak`) resolves:
```bash
bash infra/k8s/deploy-datastores.sh
```
> Dev-grade: these use ephemeral (emptyDir) storage, so data resets if a pod
> restarts. For durable Postgres, switch its volume to a PersistentVolumeClaim
> (needs the EBS CSI driver add-on on the cluster).

## 5. Deploy the application
```bash
helm dependency update helm/umbrella
helm upgrade --install finflow helm/umbrella \
  -n finflow-dev \
  -f helm/umbrella/values.yaml -f helm/umbrella/values-dev.yaml \
  $(for s in api-gateway account-service transfer-service ledger-service fraud-service notification-service; do \
      echo "--set $s.image.repository=$REG/finflow/$s --set $s.image.tag=v1"; done)
kubectl -n finflow-dev get pods          # all should reach Running
```

## 6. Observability (optional)
Follow `monitoring/README.md` to install kube-prometheus-stack, Loki and Tempo.

## 7. Reach it and test
```bash
kubectl -n finflow-dev get svc api-gateway     # note the LoadBalancer EXTERNAL-IP
GW=http://<EXTERNAL-IP>:8080

# Keycloak is internal; port-forward to get a token
kubectl -n finflow-dev port-forward svc/keycloak 8180:8080 &
TOKEN=$(curl -s -X POST http://localhost:8180/realms/finflow/protocol/openid-connect/token \
  -d grant_type=password -d client_id=finflow-app -d username=alice -d password=password \
  | sed 's/.*"access_token":"\([^"]*\)".*/\1/')

AUTH="-H Authorization:Bearer\ $TOKEN -H Content-Type:application/json"
ALICE=$(curl -s $AUTH -X POST $GW/api/accounts -d '{"ownerName":"Alice","openingBalance":5000}' | sed 's/.*"id":"\([^"]*\)".*/\1/')
BOB=$(curl -s $AUTH -X POST $GW/api/accounts -d '{"ownerName":"Bob","openingBalance":0}' | sed 's/.*"id":"\([^"]*\)".*/\1/')
curl -s $AUTH -X POST $GW/api/transfers -d "{\"fromAccountId\":\"$ALICE\",\"toAccountId\":\"$BOB\",\"amount\":1000}"
curl -s $AUTH $GW/api/accounts/$ALICE
```

## 8. Tear down (stops the billing)
```bash
kubectl -n finflow-dev delete svc --all        # removes LoadBalancers first (ELBs block VPC delete)
helm -n monitoring uninstall kube-prometheus-stack loki tempo 2>/dev/null || true
cd infra/terraform && terraform destroy
```

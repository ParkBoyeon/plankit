#!/usr/bin/env bash
# kind 클러스터 + 로컬 레지스트리 생성 (ADR 0001)
#
#   bash k8s/kind-up.sh        생성 (이미 있으면 그대로 둔다)
#   kind delete cluster --name jira-lite && docker rm -f kind-registry   정리
#
# 클러스터는 자주 재생성한다(Argo CD 의 Drift / Self-Heal / Rollback 을 검증하려면
# 험하게 다뤄야 한다). 손으로 하는 단계가 남아 있으면 재현이 안 되므로 전부 여기 둔다.
set -euo pipefail

CLUSTER=jira-lite
REGISTRY=kind-registry
REGISTRY_PORT=5000

# 1. 로컬 레지스트리. 127.0.0.1 에만 바인딩한다 — 외부에 열 이유가 없다.
if [ "$(docker inspect -f '{{.State.Running}}' "$REGISTRY" 2>/dev/null || true)" != "true" ]; then
  docker run -d --restart=always -p "127.0.0.1:${REGISTRY_PORT}:5000" --name "$REGISTRY" registry:2
fi

# 2. 클러스터
if ! kind get clusters 2>/dev/null | grep -qx "$CLUSTER"; then
  kind create cluster --config "$(dirname "$0")/kind-cluster.yaml"
fi

# 3. 노드의 containerd 가 localhost:5000 을 레지스트리 컨테이너로 보내게 한다.
#    노드 입장에서 localhost 는 자기 자신이므로, 컨테이너 이름으로 다시 적어줘야 한다.
for node in $(kind get nodes --name "$CLUSTER"); do
  docker exec "$node" mkdir -p "/etc/containerd/certs.d/localhost:${REGISTRY_PORT}"
  docker exec -i "$node" cp /dev/stdin "/etc/containerd/certs.d/localhost:${REGISTRY_PORT}/hosts.toml" <<EOF
[host."http://${REGISTRY}:${REGISTRY_PORT}"]
EOF
done

# 4. 레지스트리를 kind 네트워크에 붙인다. 안 붙이면 노드가 위 주소를 찾지 못한다.
if [ "$(docker inspect -f '{{json .NetworkSettings.Networks.kind}}' "$REGISTRY")" = "null" ]; then
  docker network connect kind "$REGISTRY"
fi

# 5. 레지스트리 주소를 클러스터에 알린다 (kind 공식 패턴. 도구들이 이 값을 읽는다)
kubectl apply -f - <<EOF
apiVersion: v1
kind: ConfigMap
metadata:
  name: local-registry-hosting
  namespace: kube-public
data:
  localRegistryHosting.v1: |
    host: "localhost:${REGISTRY_PORT}"
    help: "https://kind.sigs.k8s.io/docs/user/local-registry/"
EOF

kubectl wait --for=condition=Ready node --all --timeout=180s
kubectl get nodes

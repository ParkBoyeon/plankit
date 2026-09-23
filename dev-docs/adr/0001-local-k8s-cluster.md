# ADR 0001 — 로컬 Kubernetes 클러스터로 kind 를, 이미지 레지스트리로 로컬 레지스트리 컨테이너를 쓴다

- 날짜: 2026-09-23
- 상태: 채택
- 관련: `PROJECT_ROADMAP.md` §4-A Phase 5 ("이 단계에서 결정할 것 — 미확정")

## 배경

Phase 5 의 검증 항목은 "Jenkins 가 이미지를 push 하고 manifest 를 commit 하면 Argo CD 가 sync 한다" 이다. 그런데 로컬 Kubernetes 들은 대부분 **레지스트리를 건너뛰고 이미지를 직접 주입하는 편한 길**을 제공한다. 그 길을 쓰면 파이프라인의 한 단계가 통째로 사라진다.

따라서 이 결정의 축은 "무엇이 가장 쉬운가" 가 아니라 **"편한 길의 유혹을 얼마나 차단하는가"** 다.

## 검토한 선택지

```text
                        설치 비용        편한 길                          비고
Docker Desktop 내장   0 (체크박스)    Docker 데몬 공유 — 빌드만 해도 뜸   가장 쉽고 가장 위험
kind                  바이너리 1개    kind load docker-image             노드가 Docker 컨테이너
minikube              설치 프로그램   minikube image load, registry 애드온  애드온 풍부
k3s                   WSL 배포판부터  없음                                실제 서버에 가장 가까움
```

## 결정

**kind + 로컬 레지스트리 컨테이너(`localhost:5000`).**

### kind 를 고른 이유

- **Docker Desktop 내장을 쓰지 않는다.** 클러스터가 로컬 Docker 와 이미지 저장소를 공유해서, 레지스트리 설정이 틀려도 / Jenkins 의 push 가 실패해도 로컬에 이미지가 있으면 Pod 가 뜬다. **조용히 성공한다는 것이 문제다** — "배포가 됐다" 와 "파이프라인이 동작한다" 가 구분되지 않는다
- 노드가 Docker 컨테이너라 **생성 / 삭제가 수십 초**다. Argo CD 의 Drift 감지 / Self-Heal / Rollback 은 클러스터를 험하게 다뤄야 검증되는데, 재생성이 부담스러우면 실험을 덜 하게 된다
- 로컬 레지스트리를 붙이는 공식 패턴이 있어, 비용 0 으로 편한 길을 막을 수 있다
- kubeadm 기반이라 실제 클러스터와 구성이 비슷하다
- k3s 는 이 환경에 WSL 배포판이 `docker-desktop` 하나뿐이라 Ubuntu 설치 / systemd / 네트워킹부터 시작해야 한다. Phase 5 에서 배우려는 것은 Jenkins / Argo CD / GitOps 지 WSL 세팅이 아니다

### 레지스트리를 로컬 컨테이너로 시작하는 이유

```text
레지스트리 없음(kind load)   push 단계 소멸          검증할 것이 사라진다
로컬 레지스트리 컨테이너      push / pull 실제 발생   비용 0, 오프라인
GHCR / Docker Hub           실제와 동일             Credentials / imagePullSecrets 까지 배운다
```

GHCR 가 더 많이 가르치지만(로드맵 Phase 5 의 "Credentials 를 통한 비밀값 관리"), **지금 한 번에 바꾸면 실패했을 때 원인이 클러스터인지 레지스트리 인증인지 Argo CD 설정인지 분리되지 않는다.** 로드맵 §2 의 "앞 단계 검증이 끝나지 않으면 원인 분리가 불가능하다" 와 같은 이유다.

파이프라인이 끝까지 돌고 나면 레지스트리만 GHCR 로 교체한다. 그때는 **주소와 Credentials 만 바꾸는 작은 변경**이 되고, 그 자체가 "GitOps 에서 이미지 출처를 바꾸는 일" 의 연습이 된다.

## 클러스터 구성에서 함께 정한 것

kind 는 **생성 시점에 박히는 설정**이 있어 나중에 바꾸려면 클러스터를 다시 만들어야 한다. 그래서 먼저 정했다.

- **노드 1개(control-plane 단독).** Phase 5 는 단일 서비스 배포다. Rolling Update 도 Pod 강제 종료 복구도 replicas 를 2~3 으로 두면 단일 노드에서 검증된다. 노드를 늘려야 배우는 것(스케줄링 / affinity)은 §3.6 범위다
- **NodePort + `extraPortMappings` (30080 → 호스트 8080).** Ingress 는 Phase 5 범위가 아니다(로드맵 Phase 5 목록은 Pod / Deployment / Service, ConfigMap / Secret, Probe, Rolling Update / Rollback). kind 는 노드가 Docker 컨테이너라 NodePort 를 열어도 호스트에서 보이지 않으므로 생성 시점에 뚫어야 한다
- 호스트 포트 8080 은 Compose 환경(3000 / 8092 / 5434)과 겹치지 않는다 — **로컬 Compose 를 끄지 않고 나란히 띄워 비교할 수 있다**

## 결과로 따라오는 것

```text
Jenkins 실행 위치    클러스터 밖(호스트 Docker)이 자연스럽다
                     → Testcontainers 는 호스트 Docker 를 그대로 쓴다 (Phase 4 와 동일)
                     → 클러스터 안에 넣으면 DinD / 소켓 마운트 문제를 추가로 떠안는다
manifest 위치        클러스터를 자주 재생성하므로 Argo CD 도 자주 다시 붙인다
                     → manifest 가 앱 저장소 안에 있으면 재설치가 단순하다
```

두 항목은 별도 ADR 로 확정한다.

## 검증

클러스터가 뜨는 것보다 **레지스트리를 경유해 이미지가 들어가는가**가 이 결정의 전제다.

```text
kubectl get nodes 로 Ready 확인
localhost:5000 에 이미지 push → 그 이미지로 Pod 기동 → 클러스터가 레지스트리에서 pull 했는지 확인
```

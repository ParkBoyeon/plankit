# ADR 0002 — 매니페스트 관리는 Kustomize 로 한다

- 날짜: 2026-09-23
- 상태: 채택
- 관련: `PROJECT_ROADMAP.md` §4-A Phase 5 ("Helm 과 Kustomize 중 하나를 선택해서 구축한다. 선택하지 않은 쪽은 비교 학습으로만 다루며 선택 이유를 ADR 에 기록한다")

## 배경

Phase 5 에서 매니페스트 도구가 실제로 하는 일은 하나다.

```text
Jenkins   이미지 빌드 → push → manifest 에 새 태그를 써서 commit
Argo CD   그 commit 을 감지 → 렌더링 → 클러스터에 apply
```

즉 **"태그 한 줄을 기계가 안전하게 바꿀 수 있는가"** 와 **"Git 에 적힌 것과 클러스터에 있는 것을 대조할 수 있는가"** 가 판단 축이다.

## 결정

**Kustomize.** Helm 은 비교 학습 대상으로만 남긴다.

### 이유

**1. `git diff` 에 실제로 적용될 YAML 이 보인다**

로드맵이 Phase 5 에서 반복하는 요구가 "배포 상태는 항상 Git 에서 확인할 수 있어야 한다" 이다.

```text
Kustomize   저장소의 내용이 거의 그대로 클러스터에 들어갈 YAML
Helm        Go 템플릿 + values. 실제 결과를 보려면 helm template 을 돌려야 한다
```

Argo CD 의 Drift 감지를 배우는 단계에서는 "Git 에 적힌 것" 과 "클러스터에 있는 것" 을 눈으로 대조하게 된다. 사이에 템플릿 렌더링이 한 겹 끼면 그 대조가 한 단계 멀어진다.

**2. Helm 의 강점 상당 부분을 Argo CD 가 가져간다**

```text
릴리스 관리 / 이력   → Argo CD 가 한다
helm rollback        → Git revert 로 한다 (로드맵 검증 항목에 명시)
helm install/upgrade → Argo CD 가 렌더링해서 apply 한다
```

Argo CD 와 Helm 을 함께 쓰면 Argo 가 렌더링만 하고 적용은 자기가 하므로 **Helm 릴리스 상태(`helm list`)가 생기지 않는다.** Helm 을 써도 절반은 쓰지 않고, 남는 것은 템플릿 엔진이다.

**3. Jenkins 의 태그 갱신에 전용 명령이 있다**

`kustomize edit set image` 로 끝난다. Helm 은 `values.yaml` 을 `yq` / `sed` 로 편집해야 하는데, 문자열 치환은 들여쓰기가 비슷한 다른 줄을 건드려도 조용히 통과한다.

**4. 설치와 학습 비용**

`kubectl apply -k` 로 내장돼 있어 추가 설치가 없다. 지금은 Kubernetes 자체가 처음인 단계다 — Deployment / Service / Probe / ConfigMap 을 배우는 중에 템플릿 언어를 같이 배우면, 문제가 생겼을 때 **K8s 가 이상한 건지 템플릿이 이상한 건지 구분되지 않는다.** 로드맵 §2 가 말하는 원인 분리 문제다.

## Helm 이 나은 경우 (지금은 해당하지 않는다)

```text
환경이 여러 개이고 차이가 클 때        지금은 로컬 kind 하나뿐
남이 설치할 패키지를 만들 때            해당 없음
서드파티 컴포넌트를 가져다 쓸 때        Argo CD 설치에는 쓸 수 있지만,
                                      "내 앱을 무엇으로 패키징하느냐" 와는 별개 문제다
```

Argo CD 자체는 공식 매니페스트로 설치한다.

## 결과로 따라오는 것

- PostgreSQL 을 차트로 가져다 쓰지 않고 매니페스트를 직접 쓴다 → PVC 를 직접 다루게 되므로 학습 관점에서는 이득이다
- §3.6 다중 서비스 확장에서는 overlay 로 서비스별 / 환경별 분기를 만든다

## 검증

```text
kubectl kustomize k8s/... 의 출력이 의도한 YAML 인지
kustomize edit set image 로 태그만 바뀌고 다른 줄은 그대로인지 (git diff 로 확인)
```

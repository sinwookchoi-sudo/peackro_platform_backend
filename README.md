# peackro_platform_backend

[peackro_platform_frontend](https://github.com/sinwookchoi-sudo/peackro_platform_frontend)(딜.인사이트 CRM)용 REST API 서버입니다.
프론트엔드가 `localStorage`에 저장하던 딜 목록, 단계 이동, 메모, 삭제, 되돌리기를 서버로 옮겼습니다.

- Java 21, Spring Boot 3.5, Spring Data JPA, Bean Validation
- DB: 기본 H2 인메모리 (시작 시 샘플 딜 18건 자동 등록), `postgres` 프로필로 PostgreSQL
- API 문서: Swagger UI `http://localhost:8080/swagger-ui.html`

## 실행

```bash
./gradlew bootRun
```

```bash
./gradlew test
```

PostgreSQL 사용 시:

```bash
SPRING_PROFILES_ACTIVE=postgres DB_URL=jdbc:postgresql://localhost:5432/peackro DB_USERNAME=peackro DB_PASSWORD=secret ./gradlew bootRun
```

## 외부 Tomcat 배포 (WAR)

Spring Boot 3.5는 Jakarta EE 10 기반이라 **Tomcat 10.1 이상**이 필요합니다 (Tomcat 9 이하는 동작하지 않음). Tomcat을 실행하는 JDK는 21 이상이어야 합니다.

```bash
./gradlew bootWar
```

1. `build/libs/peackro-platform-backend.war`를 Tomcat의 `webapps/`에 복사합니다.
2. Tomcat을 시작하면 `http://localhost:8080/peackro-platform-backend/api/...`로 접근할 수 있습니다.
   루트(`/api/...`)로 서비스하려면 파일 이름을 `ROOT.war`로 바꿔 복사합니다.
3. PostgreSQL 등 설정은 Tomcat의 `bin/setenv.sh`(Windows는 `setenv.bat`)에 환경변수로 넣습니다.

```bash
export SPRING_PROFILES_ACTIVE=postgres
export DB_URL=jdbc:postgresql://localhost:5432/peackro
export DB_USERNAME=peackro
export DB_PASSWORD=secret
```

같은 WAR 파일은 `java -jar build/libs/peackro-platform-backend.war`로 내장 Tomcat에서도 실행됩니다.

## 설정 (`application.yml`)

| 키 | 기본값 | 설명 |
|---|---|---|
| `app.cors-origins` | `http://localhost:5173` | 허용할 프론트엔드 Origin (Vite 기본 포트) |
| `app.seed-on-startup` | `true` | DB가 비어 있으면 샘플 딜 등록 |
| `app.history-limit` | `30` | 되돌리기 기록 최대 개수 |
| `app.timezone` | `Asia/Seoul` | "N일 전 연락" 계산 기준 시간대 |

## API

응답 JSON 필드는 프론트엔드 `src/lib/deals.ts`의 `Deal` 타입과 같습니다
(`id, co, ct, ti, ind, v, st, ow, last, hp, memo, log[{d, t}]`). 추가로 `lastContactDate`, `log[].date`(ISO 날짜)를 내려줍니다.
`last`(마지막 연락 후 일수)는 서버가 저장된 마지막 연락일로부터 매번 계산합니다.

| Method | Path | 설명 | 프론트엔드 대응 |
|---|---|---|---|
| GET | `/api/deals?q=&st=&ow=&sort=&dir=` | 딜 목록 (검색·단계·담당 필터, 정렬 `co,ct,st,v,hp,last,ow`) | `useDeals` 초기 로드, `CustomerTable` |
| GET | `/api/deals/{id}` | 딜 상세 | `DealPanel` |
| GET | `/api/deals/{id}/insights` | 인사이트 신호 + 추천 다음 행동 | `signals()`, `nextAction()` |
| POST | `/api/deals` | 리드 추가 `{co, ct, ti, ind, v, st, ow}` → 201 | `add()` / `AddLeadModal` |
| PATCH | `/api/deals/{id}/stage` | 단계 이동 `{st}` | `move()` / 드래그 앤 드롭 |
| POST | `/api/deals/{id}/notes` | 메모 기록 `{t}` | `addNote()` |
| DELETE | `/api/deals/{id}` | 딜 삭제 → 204 | `remove()` |
| POST | `/api/deals/reset` | 샘플 데이터로 초기화 (기록도 비움) | - |
| GET | `/api/kpis` | 파이프라인·가중 매출·계약·주의 딜 KPI | `Kpis` |
| GET | `/api/meta` | 단계(이름·확률), 영업 담당, 업종 목록 | `STAGES`, `OWNERS`, `INDUSTRIES` |
| GET | `/api/history` | 되돌리기 기록 `{canUndo, entries}` | `canUndo` |
| POST | `/api/history/undo` | 마지막 변경 되돌리기 → `{label, canUndo, deals}`, 기록 없으면 409 | `undo()` |

비즈니스 규칙은 프론트엔드와 같습니다.

- 단계 이동·메모 시 마지막 연락일을 오늘로 갱신, 단계 변경은 활동 기록에 `단계 변경: {단계}`로 남김
- 계약 단계로 이동하면 건강도를 최소 90으로 올림
- 신규 리드: 건강도 60, 업종이 비면 `기타`, 활동 기록 `리드 등록`
- 주의 필요 딜: 진행 중이면서 14일 이상 무연락 또는 건강도 45 미만
- 되돌리기: 변경 직전 전체 딜 목록을 스냅샷으로 저장 (최대 30개), 복원 시 ID 유지

오류 응답 형식:

```json
{ "status": 400, "error": "Bad Request", "message": "입력값을 확인해 주세요.", "fieldErrors": [{ "field": "co", "message": "공백일 수 없습니다" }] }
```

## 프론트엔드 연동 예시

`vite.config.ts`에 프록시를 두면 CORS 설정 없이도 호출할 수 있습니다.

```ts
export default defineConfig({
  plugins: [react()],
  server: { proxy: { '/api': 'http://localhost:8080' } },
});
```

`useDeals`의 각 동작을 API 호출로 바꾸면 됩니다.

```ts
const json = (r: Response) => (r.ok ? r.json() : Promise.reject(r));
const send = (method: string, url: string, body?: unknown) =>
  fetch(url, { method, headers: { 'Content-Type': 'application/json' }, body: body && JSON.stringify(body) });

export const api = {
  list: (): Promise<Deal[]> => fetch('/api/deals').then(json),
  add: (d: NewDeal): Promise<Deal> => send('POST', '/api/deals', d).then(json),
  move: (id: string, st: number): Promise<Deal> => send('PATCH', `/api/deals/${id}/stage`, { st }).then(json),
  addNote: (id: string, t: string): Promise<Deal> => send('POST', `/api/deals/${id}/notes`, { t }).then(json),
  remove: (id: string) => send('DELETE', `/api/deals/${id}`),
  undo: (): Promise<{ label: string; canUndo: boolean; deals: Deal[] }> => send('POST', '/api/history/undo').then(json),
  history: (): Promise<{ canUndo: boolean }> => fetch('/api/history').then(json),
};
```

## 구조

```
src/main/java/com/peackro/platform
├── PlatformApplication.java
├── common/   예외, 오류 응답, 전역 예외 처리
├── config/   AppProperties, CORS, Clock
└── deal/
    ├── domain/      Deal, ActivityLog, HistoryEntry, Stages
    ├── dto/         요청·응답 레코드
    ├── repository/  Spring Data JPA
    ├── service/     DealService, HistoryService(되돌리기), InsightService, 샘플 데이터
    └── web/         DealController, DashboardController
```

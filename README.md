# peackro_platform_backend

[peackro_platform_frontend](https://github.com/sinwookchoi-sudo/peackro_platform_frontend)(딜.인사이트 CRM)용 REST API 서버입니다.
프론트엔드가 `localStorage`에 저장하던 딜 목록, 단계 이동, 메모, 삭제, 되돌리기를 서버로 옮겼습니다.

- Java 21, Spring Boot 3.5, Spring Data JPA, Bean Validation
- DB: 기본 H2 파일 DB `./data/peackro.mv.db` (서버를 꺼도 유지, DB가 비어 있을 때만 샘플 딜 18건 등록), `postgres` 프로필로 PostgreSQL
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

H2 콘솔: `http://localhost:8080/h2-console`, JDBC URL `jdbc:h2:file:./data/peackro`, 사용자 `sa`, 비밀번호 없음.
DB 위치를 바꾸려면 환경변수 `H2_DB_PATH`를 지정합니다. 처음 상태로 되돌리려면 서버를 끄고 `data` 폴더를 지우면 됩니다.
테스트(`./gradlew test`)는 파일 DB를 건드리지 않고 매번 메모리 DB를 씁니다.

## 설정 (`application.yml`)

| 키 | 기본값 | 설명 |
|---|---|---|
| `app.cors-origins` | `http://localhost:5173` | 허용할 프론트엔드 Origin (Vite 기본 포트) |
| `app.seed-on-startup` | `true` | DB가 비어 있으면 샘플 딜 등록 |
| `app.history-limit` | `30` | 되돌리기 기록 최대 개수 |
| `app.timezone` | `Asia/Seoul` | "N일 전 연락" 계산 기준 시간대 |
| `app.dart.api-key` | 환경변수 `DART_API_KEY` | OpenDART 인증키 (새 리드 추천용) |
| `app.dart.daily-count` | `5` | 하루 추천 리드 수 |
| `app.dart.lookback-days` | `7` | 추천 후보로 볼 최근 공시 기간 |
| `app.dart.prefetch-cron` | `0 40 7 * * MON-FRI` | 오늘의 추천을 미리 만들어 둘 시각 |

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
| GET | `/api/deals/follow-ups` | 재연락 필요 딜 `{thresholdDays, count, deals}` (진행 중 + 15일 이상 무연락, 오래된 순) | `FollowUpView`, 헤더 배지 |
| POST | `/api/deals/{id}/contacted` | 재연락 완료 기록 (연락일 갱신, 활동 기록 `재연락 완료`) | `markContacted()` |
| DELETE | `/api/deals/{id}` | 딜 삭제 → 204 | `remove()` |
| POST | `/api/deals/reset` | 샘플 데이터로 초기화 (기록도 비움) | - |
| GET | `/api/kpis` | 파이프라인·가중 매출·계약·주의 딜 KPI, 재연락 필요 건수(`followUpCount`) | `Kpis`, 헤더 배지 |
| GET | `/api/meta` | 단계(이름·확률), 재연락 기준 일수, 영업 담당, 업종 목록 | `STAGES`, `FOLLOW_UP_DAYS`, `OWNERS`, `INDUSTRIES` |
| GET | `/api/history` | 되돌리기 기록 `{canUndo, entries}` | `canUndo` |
| POST | `/api/history/undo` | 마지막 변경 되돌리기 → `{label, canUndo, deals}`, 기록 없으면 409 | `undo()` |

| GET | `/api/lead-recommendations/today` | 오늘의 추천 리드 5개 `{date, configured, message, items}` | 새 리드 추천받기 |
| POST | `/api/lead-recommendations/{id}/accept` | 추천을 리드로 추가 `{ow, v?, st?}` → 201 + 딜 | 리드로 추가 |
| POST | `/api/lead-recommendations/{id}/dismiss` | 추천 제외 | 제외 |

비즈니스 규칙은 프론트엔드와 같습니다.

- 단계 이동·메모 시 마지막 연락일을 오늘로 갱신, 단계 변경은 활동 기록에 `단계 변경: {단계}`로 남김
- 계약 단계로 이동하면 건강도를 최소 90으로 올림
- 신규 리드: 건강도 60, 업종이 비면 `기타`, 활동 기록 `리드 등록`
- 주의 필요 딜: 진행 중이면서 14일 이상 무연락 또는 건강도 45 미만
- 재연락 필요 딜: 진행 중이면서 15일 이상 무연락. 재연락 완료 시 최근 메모는 유지
- 되돌리기: 변경 직전 전체 딜 목록을 스냅샷으로 저장 (최대 30개), 복원 시 ID 유지

## 거래가 활발한 기업 (MyBatis + SQLite)

| Method | Path | 설명 |
|---|---|---|
| GET | `/api/trading/active-companies?minCount=2&from=&to=&limit=100` | `trading_volume_up`에 `minCount`번(기본 2번) 이상 등장한 회사, 많이 등장한 순 → 최근 등장 순 |
| GET | `/api/trading/columns` | `trading_volume_up`의 실제 컬럼 목록 (매퍼를 맞출 때 확인용) |

응답: `[{stockCode, corpName, appearCount, firstDate, lastDate}]`. 회사는 종목코드로 묶고, 회사명은 가장 최근 기록의 이름입니다.

**DB가 두 개입니다.**
- 기본 H2 (`data/peackro.mv.db`): 딜, 로그인, 추천 등 이 앱의 데이터 (JPA)
- 거래 DB, SQLite **읽기 전용**: `trading_volume_up` 조회 (MyBatis). 기본값은 DBeaver 샘플 DB
  `{사용자 폴더}/AppData/Roaming/DBeaverData/workspace6/.metadata/sample-database-sqlite-1/Chinook.db`.
  다른 파일을 쓰려면 환경변수 `TRADING_DB_URL=jdbc:sqlite:C:/경로/파일.db`.

SQL은 `src/main/resources/mapper/trading/TradingVolumeMapper.xml` 에 있고 다음 컬럼을 가정합니다.
실제 컬럼이 다르면(`/api/trading/columns`로 확인) 이 파일만 고치면 됩니다.

| 컬럼 | 뜻 |
|---|---|
| `stock_code` | 종목코드 |
| `corp_name` | 회사명 |
| `trade_date` | 거래량 급증 기준일 (TEXT `yyyy-MM-dd`) |

거래 DB 파일을 못 열거나 테이블·컬럼이 없으면 503과 함께 경로와 원인을 알려줍니다.
이때 `/actuator/health`도 `DOWN`이 됩니다 (두 DB를 모두 검사하기 때문).

## 메타마스크 지갑 로그인

비밀번호 대신 메타마스크 지갑 서명(Sign-In with Ethereum, EIP-4361)으로 로그인합니다. 네트워크는 **Sepolia 테스트넷**입니다.

1. `POST /api/auth/challenge` `{address, origin}` → 서버가 nonce 를 넣은 로그인 메시지를 만든다 (10분, 한 번만 사용)
2. 프론트엔드가 메타마스크 `personal_sign` 으로 메시지에 서명
3. `POST /api/auth/verify` `{message, signature}` → 서명에서 복원한 주소가 맞으면 세션 토큰 발급 (7일)
4. 이후 API 호출에 `Authorization: Bearer {token}`. `app.wallet.auth-required=true`(기본)이면 토큰 없이 `/api/**` 호출 시 401

| Method | Path | 설명 |
|---|---|---|
| GET | `/api/auth/config` | 로그인 필요 여부, 체인(Sepolia, 11155111), 토큰 이름(SALT)·주소 |
| POST | `/api/auth/challenge` | 로그인 메시지 요청 |
| POST | `/api/auth/verify` | 서명 확인 후 세션 토큰 발급 |
| GET | `/api/auth/me` | 로그인한 지갑 주소 |
| POST | `/api/auth/logout` | 로그아웃 (토큰 폐기) |

| 설정 | 기본값 | 설명 |
|---|---|---|
| `app.wallet.auth-required` | `true` | `/api/**` 로그인 필요 여부 |
| `app.wallet.chain-id` | `11155111` | Sepolia 테스트넷 |
| `app.wallet.token-symbol` | `SALT` | 헤더에 잔액을 보여줄 토큰 이름 |
| `app.wallet.token-address` | 환경변수 `SALT_TOKEN_ADDRESS` | SALT(ERC-20) 컨트랙트 주소. 비우면 잔액 미표시 |

로그인 화면의 origin 은 `app.cors-origins` 에 있어야 합니다 (기본 `http://localhost:5173`).
세션 토큰은 DB에 SHA-256 해시로만 저장합니다.

## 새 리드 추천 (DART)

[OpenDART](https://opendart.fss.or.kr) 공시로 매일 5개 기업을 새 리드로 추천합니다.

1. 최근 7일 동안의 주요사항보고(B)와 거래소공시(I)를 가져옵니다.
2. 유가증권·코스닥 상장사만 남기고, 아래 회사는 뺍니다.
   - 소송·회생·감자·거래정지 같은 부정적인 공시를 낸 회사
   - 이미 파이프라인에 있는 회사 (`(주)`, `주식회사`, 띄어쓰기 무시)
   - 예전에 추천했던 회사 (매일 새로운 회사가 나오도록)
3. 사업 확장 신호가 강한 공시부터 고릅니다: 공급계약 > 시설투자 > 유형자산 취득 > 타법인 지분 취득 > 영업양수 > 합병·분할 > 유상증자 > 사채 발행. 같은 신호면 최신 공시 순입니다.
4. 기업개황(대표자, 업종, 주소, 홈페이지, 전화)을 붙여 저장합니다. 같은 날에는 저장된 5개를 그대로 보여줍니다.
5. "리드로 추가"하면 회사명·대표자(직책 대표이사)·업종이 채워진 딜이 만들어지고, 최근 메모에 추천 이유, 활동 기록에 근거 공시가 남습니다. 되돌리기도 됩니다.

인증키는 OpenDART에서 회원가입 후 "인증키 신청"으로 무료 발급받습니다 (하루 20,000건까지).

```bash
set DART_API_KEY=발급받은키
gradlew.bat bootRun --args="--server.port=8081"
```

인증키가 없으면 `configured: false`와 안내 메시지를 돌려주고, DART 호출이 실패하면 502를 돌려줍니다.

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
  followUps: (): Promise<{ thresholdDays: number; count: number; deals: Deal[] }> => fetch('/api/deals/follow-ups').then(json),
  markContacted: (id: string): Promise<Deal> => send('POST', `/api/deals/${id}/contacted`).then(json),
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
└── lead/
    ├── dart/        OpenDART 클라이언트 (공시검색, 기업개황)
    ├── domain/      LeadRecommendation
    ├── service/     추천 선정 규칙, 업종 매핑, 아침 미리 만들기 스케줄
    └── web/         LeadRecommendationController
```

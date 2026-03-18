# 프로젝트 개요

Re:Flow 블록체인 기부 플랫폼 프론트엔드.
기부자(Donor) / 수혜자(Beneficiary) / 소상공인(Merchant) 3개 역할로 구성된 모바일 웹 앱이다.

---

# 기술 스택

| 기술 | 버전 | 용도 |
|---|---|---|
| React | 19 | UI |
| TypeScript | 5.9 | 타입 안정성 |
| Vite | 8 | 빌드/개발 서버 |
| TailwindCSS | 4 | 스타일링 |
| React Router | 7 | 라우팅 |
| Zustand | 5 | 전역 상태 관리 |
| Axios | - | API 통신 |
| lucide-react | - | 아이콘 |

---

# 경로 Alias

`@/` → `src/` 로 매핑되어 있다. 모든 import는 상대경로 대신 `@/` 를 사용한다.

```ts
// 올바른 예
import Button from '@/components/button/button';
import { MOCK_DONATIONS } from '@/constants/mockData';

// 잘못된 예
import Button from '../../components/button/button';
```

---

# 폴더 구조

```
src/
├── api/           # 서버 API 요청 함수
├── assets/        # 이미지, 아이콘 등 정적 파일
├── components/    # 전역 공통 컴포넌트
│   ├── bottom-nav/
│   ├── button/
│   ├── card/
│   ├── chip/
│   ├── header/
│   ├── input/
│   ├── modal/
│   ├── page-shell/
│   ├── section/
│   └── stat-card/
├── constants/     # 전역 상수 (Mock 데이터 포함)
├── hooks/         # 공통 커스텀 훅
├── layouts/       # 레이아웃 컴포넌트
├── lib/           # 라이브러리 설정
├── pages/         # 페이지 단위 컴포넌트
│   ├── admin/
│   ├── beneficiary/
│   ├── donor/
│   │   ├── donation/
│   │   ├── donation-detail/
│   │   ├── donation-history/
│   │   └── home/
│   ├── home/
│   ├── landing/
│   ├── login/
│   ├── payment/
│   ├── signup/
│   ├── store/
│   └── store-history/
├── routes/        # 라우터 설정
├── stores/        # Zustand 전역 상태
├── styles/
│   └── globals.css
├── types/         # TypeScript 타입 정의
├── utils/         # 순수 유틸 함수
├── App.tsx
└── main.tsx
```

특정 페이지에서만 사용하는 하위 컴포넌트는 해당 페이지 폴더 안 `components/` 에 둔다.

```
pages/donor/donation/components/donation-form.tsx
```

---

# 네이밍 컨벤션

## 파일/디렉토리

| 대상 | 규칙 | 예시 |
|---|---|---|
| 디렉토리 | 케밥 케이스 | `donation-detail/` |
| 페이지/컴포넌트 루트 파일 | `index.tsx` 고정 | `index.tsx` |
| CSS 파일 | `index.style.tsx` | `index.style.tsx` |
| 타입 정의 파일 | 카멜 케이스 `.d.ts` | `donor.d.ts` |

## 코드

| 대상 | 규칙 | 예시 |
|---|---|---|
| 컴포넌트 함수명 | PascalCase | `DonorHomePage` |
| 변수/상태 변수 | camelCase | `isLoading`, `donationList` |
| 상수 | SCREAMING_SNAKE_CASE | `MOCK_DONATIONS`, `API_BASE_URL` |

---

# 공통 컴포넌트 사용법

공통 컴포넌트를 최우선으로 사용한다. 인라인 스타일 직접 구현은 공통 컴포넌트로 해결이 안 될 때만 허용한다.

## PageShell

```tsx
import PageShell from '@/components/page-shell';
<PageShell className="...">...</PageShell>
```

## Header

```tsx
import Header from '@/components/header';
<Header
  title="홈"
  onBack={() => navigate(-1)}  // 생략 시 뒤로가기 버튼 없음
  rightSlot={<button>...</button>}
/>
```

## Button

```tsx
import Button from '@/components/button/button';
// variant: 'primary' | 'secondary' | 'ghost' | 'danger'
// size: 'sm' | 'md' | 'lg'
<Button variant="primary" size="md" fullWidth onClick={...}>
  텍스트
</Button>
```

## Card

```tsx
import Card from '@/components/card';
<Card interactive className="...">...</Card>
```

Card 컴포넌트는 onClick prop을 지원하지 않는다.
카드 전체 클릭이 필요한 경우 아래 패턴을 사용한다.

```tsx
<button type="button" onClick={...} className="w-full text-left">
  <Card interactive>...</Card>
</button>
```

## StatCard

```tsx
import StatCard from '@/components/stat-card';
<StatCard
  label="누적 기부"
  value="320 RFL"
  changeText="+12%"  // 선택
  icon={<Icon />}    // 선택
/>
```

## Section

```tsx
import Section from '@/components/section';
<Section
  title="최근 기부 내역"
  description="설명 텍스트"  // 선택
  rightSlot={<button>전체보기</button>}
/>
```

## Chip

```tsx
import Chip from '@/components/chip';
<Chip label="기부 완료" active={true} onClick={...} />
```

---

# 디자인 시스템

## CSS 변수 (globals.css 기준)

### 컬러

```css
/* 배경 */
--background: #0a0d18
--screen-background: #0D1117
--card: #141927
--muted: #141a2b
--input: #13192b

/* 텍스트 */
--foreground: #ffffff
--muted-foreground: #8e95b2

/* 브랜드 */
--primary: #2563EB
--primary-strong: #3B82F6

/* 상태 */
--success: #22C55E
--warning: #F97316
--danger: #EF4444
--info: #3B82F6

/* 테두리 */
--border: #2D3748
--card-border: #2D3748
--input-border: #2a3147
--input-placeholder: #626b88

/* 배경 투명도 */
--success-bg: rgba(34, 197, 94, 0.12)
--warning-bg: rgba(249, 115, 22, 0.12)
--danger-bg: rgba(239, 68, 68, 0.12)
--primary-bg: rgba(37, 99, 235, 0.12)
```

### 타이포그래피

타이포그래피는 반드시 아래 CSS 변수를 사용한다.
**Tailwind 폰트 클래스 사용 금지** (`text-2xl`, `font-bold`, `leading-none` 등)

```css
--font-h1: 20px
--font-h2: 18px
--font-h3: 16px
--font-body: 14px
--font-caption: 12px
--font-micro: 11px
--font-button: 15px
--font-amount-large: 32px

--weight-normal: 400
--weight-medium: 500
--weight-semibold: 600
--weight-bold: 700
```

사용 예시:

```tsx
// 올바른 예
<p style={{ fontSize: 'var(--font-body)', fontWeight: 'var(--weight-semibold)' }}>텍스트</p>

// 잘못된 예
<p className="text-sm font-semibold">텍스트</p>
```

### Border Radius

```css
--radius-sm: 6px
--radius-md: 10px
--radius-lg: 14px
--radius-xl: 20px       /* 카드 고정 */
--radius-button: 12px   /* 버튼 고정 */
--radius-full: 9999px   /* 칩/뱃지 */
```

### Shadow

```css
--shadow-card: 0 2px 8px rgba(0, 0, 0, 0.4)
--shadow-card-elevated: 0 4px 16px rgba(0, 0, 0, 0.5)
--shadow-primary: 0 4px 12px rgba(37, 99, 235, 0.35)
```

## 유틸 클래스 (globals.css)

```
.app-screen          최대 너비 430px, 중앙 정렬
.page                min-height: 100vh
.page-content        padding: 16px 16px 96px
.section-title       18px / 600
.section-description 14px / muted-foreground
.card-base           카드 기본 스타일
.card-interactive    hover/active 트랜지션
.input-base          입력 필드 기본 스타일
.chip-base           칩 기본 스타일
.tab-base            탭 기본 스타일
.tab-active          활성 탭
.tab-inactive        비활성 탭
.scrollbar-hide      스크롤바 숨김
.text-gradient       그라디언트 텍스트
.bg-card-gradient    카드 그라디언트 배경
.bg-primary-gradient primary 그라디언트 배경
.shadow-primary      primary 색상 그림자
```

## 태그/뱃지 클래스

상태 표시는 아래 클래스를 사용한다. 별도 인라인 스타일로 만들지 않는다.
globals.css에 아래 클래스를 추가해야 한다.

```css
.tag {
  padding: 3px 8px;
  border-radius: var(--radius-sm);
  font-size: var(--font-micro);
  font-weight: var(--weight-semibold);
}
.tag-done    { background: rgba(34, 197, 94, 0.15);  color: #22C55E; }
.tag-ongoing { background: rgba(37, 99, 235, 0.20);  color: #60A5FA; }
.tag-cancel  { background: rgba(239, 68, 68, 0.15);  color: #EF4444; }
```

사용 예시:

```tsx
<span className={`tag ${
  status === '기부 완료' ? 'tag-done'    :
  status === '분배 완료' ? 'tag-done'    :
  status === '기부 취소' ? 'tag-cancel'  : 'tag-ongoing'
}`}>
  {status}
</span>
```

---

# 라우팅 구조

## 라우트 상수 (`src/constants/routes.ts`)

```ts
LANDING:                  '/'
LOGIN:                    '/login'
SIGNUP_ROLE:              '/signup'
SIGNUP_DONOR:             '/signup/donor'
SIGNUP_BENEFICIARY:       '/signup/beneficiary'
SIGNUP_STORE:             '/signup/store'

DONOR_HOME:               '/donor'
DONOR_DONATION:           '/donor/donation'
DONOR_DONATION_HISTORY:   '/donor/history'
DONOR_DONATION_DETAIL:    '/donor/history/:donationId'

BENEFICIARY_HOME:         '/beneficiary'
BENEFICIARY_PAYMENT:      '/beneficiary/payment'
BENEFICIARY_PIN:          '/beneficiary/pin'
BENEFICIARY_PAYMENT_COMPLETE: '/beneficiary/payment/complete'
BENEFICIARY_HISTORY:      '/beneficiary/history'

STORE_HOME:               '/store'
STORE_PAYMENT_HISTORY:    '/store/payment-history'
STORE_EXCHANGE_HISTORY:   '/store/exchange-history'

ADMIN_SETTLEMENTS:        '/admin/settlements'
ADMIN_DISTRIBUTION:       '/admin/distribution'
```

## 라우터 구조 (`src/routes/index.tsx`)

- `PrivateRoutes`: `isLogin` 이 false 이면 `/login` 으로 리다이렉트
- `RoleRoutes`: `role` 이 `allowedRoles` 에 없으면 `/login` 으로 리다이렉트
- 현재 테스트 환경: `auth-store.ts` 에서 `isLogin: true` 고정, `role-routes.tsx` 역할 체크 우회 중

## 역할별 페이지 경로

### Donor

| 경로 | 화면 | 파일 위치 |
|---|---|---|
| `/donor` | D-01 기부자 홈 | `src/pages/donor/home/index.tsx` |
| `/donor/donation` | D-00 기부하기 | `src/pages/donor/donation/index.tsx` |
| `/donor/history` | D-04/D-05 내역/통계 | `src/pages/donor/donation-history/index.tsx` |

기부자 홈 내부 서브 화면은 `view` 쿼리 파라미터로 분기한다.

| view 값 | 화면 | 컴포넌트 위치 |
|---|---|---|
| (없음) | 홈 기본 화면 | `src/pages/donor/home/index.tsx` |
| `donate` | 기부하기 모달 | `src/pages/donor/home/components/donate-modal.tsx` |
| `balance` | 잔액 환불&충전 모달 | `src/pages/donor/home/components/balance-modal.tsx` |
| `detail` | 기부 상세 | `src/pages/donor/donation-detail/index.tsx` |
| `region` | 지역 지갑 내역 | `src/pages/donor/donation-history/index.tsx` |
| `stats` | 기부 통계 | `src/pages/donor/home/components/donor-stats.tsx` |

### Beneficiary

| 경로 | 화면 | 파일 위치 |
|---|---|---|
| `/beneficiary` | B-01 수혜자 홈 | `src/pages/beneficiary/home/index.tsx` |
| `/beneficiary/payment` | 결제 | `src/pages/beneficiary/payment/index.tsx` |
| `/beneficiary/history` | 결제 내역 | `src/pages/beneficiary/history/index.tsx` |

수혜자 홈 내부 서브 화면:

| view 값 | 화면 | 컴포넌트 위치 |
|---|---|---|
| (없음) | 홈 기본 화면 | `src/pages/beneficiary/home/index.tsx` |
| `history` | 결제 내역 조회 | `src/pages/beneficiary/home/components/payment-history.tsx` |

### Merchant (Store)

| 경로 | 화면 | 파일 위치 |
|---|---|---|
| `/store` | M-01 소상공인 홈 | `src/pages/store/home/index.tsx` |
| `/store/payment-history` | 결제 내역 | `src/pages/store/payment-history/index.tsx` |
| `/store/exchange-history` | 정산 내역 | `src/pages/store/exchange-history/index.tsx` |

소상공인 홈 내부 서브 화면:

| view 값 | 화면 | 컴포넌트 위치 |
|---|---|---|
| (없음) | 홈 기본 화면 | `src/pages/store/home/index.tsx` |
| `payments` | 결제 내역 | `src/pages/store/payment-history/index.tsx` |
| `settlement` | 정산 내역 | `src/pages/store/exchange-history/index.tsx` |

## navigate 사용 예시

```tsx
// 기부자 홈
navigate('/donor')

// 기부 상세
navigate(`/donor?view=detail&id=${donation.id}`)

// 수혜자 홈
navigate('/beneficiary')

// 수혜자 결제 내역
navigate('/beneficiary?view=history')

// 소상공인 홈
navigate('/store')

// 소상공인 정산 내역
navigate('/store?view=settlement')
```

---

# 모달 패턴

## 바텀시트 모달

D-00 기부하기, D-00-B 잔액 환불&충전에서 사용.

```tsx
<div
  className="fixed inset-0 bg-black/50 z-50 flex items-end"
  onClick={onClose}
>
  <div
    className="w-full max-h-[90vh] overflow-y-auto"
    style={{ background: 'var(--card)', borderRadius: 'var(--radius-xl) var(--radius-xl) 0 0' }}
    onClick={(e) => e.stopPropagation()}
  >
    {/* 핸들 */}
    <div className="flex justify-center pt-3 pb-2">
      <div style={{ width: 36, height: 4, borderRadius: 2, background: 'var(--border)' }} />
    </div>
    {/* 헤더 */}
    <div
      className="sticky top-0 flex items-center justify-between px-4 py-4"
      style={{ background: 'var(--card)', borderBottom: '1px solid var(--border)' }}
    >
      <span style={{ fontSize: 'var(--font-h3)', fontWeight: 'var(--weight-semibold)' }}>제목</span>
      <button onClick={onClose}><X size={20} /></button>
    </div>
    {/* 콘텐츠 */}
    <div className="p-4">...</div>
  </div>
</div>
```

## 중앙 모달

결제 확인, 핀 번호 입력에서 사용.

```tsx
<div
  className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center px-4"
  onClick={onClose}
>
  <div
    className="w-full max-w-sm p-6"
    style={{ background: 'var(--card)', borderRadius: 'var(--radius-xl)' }}
    onClick={(e) => e.stopPropagation()}
  >
    ...
  </div>
</div>
```

---

# 토큰/금액 표기 규칙

- 기본 단위: **RFL** (소수점 3자리, 예: `105.500 RFL`)
- 원화(KRW)는 환전·정산 화면에서만 메인 표기, 그 외에는 보조 표기
- 원화 보조 표기: `≈ 105,500원`
- 환율: 1 RFL = 1,000원

---

# Mock 데이터

Mock 데이터는 `src/constants/mockData.ts` 에 작성한다.
타입 정의는 `src/types/` 에 작성한다.
페이지 파일 안에 데이터를 직접 선언하지 않는다.
추후 API 연동 시 import 경로만 교체한다.

## Donor

```
MOCK_DONOR_STATS
  balanceRFL: 105.5
  totalRFL:   320.0
  issuedRFL:  320.0
  burnedRFL:  214.5

MOCK_DONATIONS (3건)
  DON-240312-00821 / 2026-03-12 14:20 / 서울특별시 강남구    / 50.0 RFL / 기부 완료 / 0x71c9...a4f2
  DON-240228-00411 / 2026-02-28 09:15 / 경기도 성남시 분당구 / 30.0 RFL / 분배 완료 / 0x82d1...b3e5
  DON-240215-00107 / 2026-02-15 21:03 / 부산광역시 해운대구  / 10.0 RFL / 기부 취소 / 0x93f2...c4d6
```

## Beneficiary

```
MOCK_BENEFICIARY_STATS
  balanceRFL: 84.5

MOCK_PAYMENTS (5건)
  PAY-001 / 강남분식      / 12.0 RFL / 2026-03-12 12:30
  PAY-002 / 청년카페 오늘 /  9.5 RFL / 2026-03-11 15:20
  PAY-003 / 동네서점 파랑 /  2.0 RFL / 2026-03-10 11:05
  PAY-004 / 강남분식      /  8.0 RFL / 2026-03-09 18:45
  PAY-005 / 청년카페 오늘 /  5.5 RFL / 2026-03-08 14:20
```

## Merchant

```
MOCK_MERCHANT_STATS
  balanceRFL:   342.7
  todayRFL:      35.5
  monthRFL:     342.7
  merchantId:   MRC-10023
  businessName: 청년카페 오늘
  address:      서울 강남구 테헤란로 123

MOCK_RECENT_PAYMENTS (3건)
  PAY-001 / 2026-03-12 18:05 /  9.5 RFL
  PAY-002 / 2026-03-12 15:30 / 12.0 RFL
  PAY-003 / 2026-03-12 12:45 /  5.5 RFL

MOCK_SETTLEMENTS (3건)
  2026-03 / 1,240,000원 / 1240.0 RFL / 완료
  2026-02 /   980,000원 /  980.0 RFL / 이의 신청
  2026-01 /   450,500원 /  450.5 RFL / 완료
```

## OnboardingContent KPI

```
MOCK_KPI
  totalDonation:  2,384,000,000원 / +12%
  totalCount:     128,430회       / +8%
  totalMerchants: 3,217곳         / +15%

MOCK_MONTHLY_STATS (3건)
  2026-03 / 4,821건 / 48,210,000원 / 발행 48210.0 / 사용 21400.0 / 정산 0.0
  2026-02 / 3,640건 / 36,400,000원 / 발행 36400.0 / 사용 30100.0 / 정산 29800.0
  2026-01 / 2,910건 / 29,100,000원 / 발행 29100.0 / 사용 27900.0 / 정산 27500.0

MOCK_REGION_STATS (4건)
  2026-03 / 서울특별시 강남구    / 1,842건 / 18,420,000원 / 312곳
  2026-03 / 경기도 성남시 분당구 / 1,203건 / 12,030,000원 / 198곳
  2026-02 / 서울특별시 강남구    / 1,540건 / 15,400,000원 / 298곳
  2026-02 / 부산광역시 해운대구  /   984건 /  9,840,000원 / 143곳
```

---

# Prettier 설정

```json
{
  "printWidth": 100,
  "tabWidth": 2,
  "useTabs": false,
  "semi": true,
  "singleQuote": true,
  "trailingComma": "es5",
  "bracketSpacing": true,
  "arrowParens": "always",
  "endOfLine": "lf"
}
```

---

# 금지 사항

- Tailwind 폰트 클래스 사용 (`text-2xl`, `font-bold`, `leading-none` 등)
- 역할 전환 탭/스위처
- QR 스캔 버튼 (수혜자 화면)
- 환급 신청 / 정산 신청 CTA
- 홈 버튼 앱 UI 노출
- 화면 하단 고정 CTA 버튼 (온보딩 제외)
- 페이지 파일 안에 Mock 데이터 직접 선언
- 공통 컴포넌트로 해결 가능한 UI를 인라인 스타일로 직접 구현
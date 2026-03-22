# Frontend Development Guide

## 1. 프로젝트 개요

본 프로젝트는 **React + TypeScript + Vite + TailwindCSS** 기반의 프론트엔드 애플리케이션입니다.

기부 토큰 시스템의 UI와 사용자 인터랙션을 담당하며 다음 기능들을 포함합니다.

- 기부 통계 대시보드
- 기부 기능
- 결제 기능
- 거래 내역 조회
- 사용자 인증

---

# 2. 기술 스택

| 기술 | 설명 |
|---|---|
| React | UI 개발 |
| TypeScript | 타입 안정성 |
| Vite | 개발 서버 및 빌드 |
| TailwindCSS | 스타일링 |
| React Router | 페이지 라우팅 |
| Axios | API 통신 |
| Zustand | 상태 관리 |

---

# 3. 프로젝트 실행 방법

## 패키지 설치

```bash
npm install
```

## 개발 서버 실행

```bash
npm run dev
```

개발 서버 실행 후 아래 주소에서 확인할 수 있습니다.

```
http://localhost:5173
```

---

# 4. 프로젝트 폴더 구조

```
src
 ├ api                # 서버 API 요청
 ├ assets             # 이미지, 아이콘 등 정적 파일
 │
 ├ components         # 전역 공통 컴포넌트
 │   ├ button
 │   ├ card
 │   ├ header
 │   ├ input
 │   ├ modal
 │   ├ section
 │   ├ stat-card
 │   └ page-shell
 │
 ├ constants          # 전역 상수
 │
 ├ hooks              # 커스텀 훅
 │
 ├ layouts            # 레이아웃 컴포넌트
 │
 ├ pages              # 페이지 컴포넌트
 │   ├ home
 │   ├ login
 │   ├ donation
 │   ├ payment
 │   └ transaction-history
 │
 ├ routes             # 라우터 설정
 │
 ├ stores             # 상태관리 (zustand)
 │
 ├ styles             # 글로벌 스타일
 │   └ globals.css
 │
 ├ types              # TypeScript 타입 정의
 │
 ├ utils              # 유틸 함수
 │
 ├ App.tsx            # 앱 라우팅
 └ main.tsx           # React 시작 파일
```

---

# 5. 개발 규칙

## 공통 컴포넌트 개발

공통 UI 컴포넌트는 다음 폴더에서 작성합니다.

```
src/components
```

예

```
Button
Card
Input
Modal
Header
StatCard
```

공통 컴포넌트는 **여러 페이지에서 재사용 가능하도록 작성합니다.**

---

## 페이지 컴포넌트 개발

페이지는 다음 폴더에서 개발합니다.

```
src/pages
```

예

```
home
login
donation
payment
transaction-history
```

각 페이지는 **폴더 단위로 관리합니다.**

예

```
src/pages/home/index.tsx
```

---

# 6. 스타일 작성 방식

스타일은 **TailwindCSS** 기반으로 작성합니다.

예

```tsx
<div className="flex items-center justify-between p-4 bg-[#121729] rounded-xl">
```

공통 스타일은 다음 파일에 정의되어 있습니다.

```
src/styles/globals.css
```

---

# 7. 공통 컴포넌트 사용 예시

### Button

```tsx
<Button size="lg" fullWidth>
  기부하기
</Button>
```

### Card

```tsx
<Card>
  <p>내용</p>
</Card>
```

### StatCard

```tsx
<StatCard
  label="누적 기부금"
  value="320,000원"
  changeText="+12%"
/>
```

---

# 8. API 작성 규칙

API 요청은 다음 폴더에서 관리합니다.

```
src/api
```

예

```
auth.ts
donation.ts
payment.ts
transaction.ts
```

예시

```ts
import api from './axios'

export const getDonations = () => {
  return api.get('/donations')
}
```

---

# 9. 상태 관리

전역 상태는 **Zustand**를 사용합니다.

위치

```
src/stores
```

예

```
auth-store.ts
user-store.ts
transaction-store.ts
```

---

# 10. 라우팅 구조

라우팅은 React Router를 사용합니다.

예

```tsx
<Route path="/" element={<HomePage />} />
<Route path="/login" element={<LoginPage />} />
<Route path="/donation" element={<DonationPage />} />
```

---

# 11. Import 규칙

상대 경로 대신 **alias(@)** 를 사용합니다.

예

```tsx
import Button from '@/components/button'
import HomePage from '@/pages/home'
import api from '@/api/axios'
```

---

# 12. 코드 네이밍 규칙

## 컴포넌트

PascalCase 사용

```
HomePage
DonationPage
StatCard
```

---

## 변수

camelCase 사용

```
donationAmount
userInfo
isLogin
```

---

# 13. 참고 사항

- 공통 UI는 반드시 `components`에서 재사용합니다.
- 페이지 로직은 `pages`에서 작성합니다.
- API 요청은 `api`에서 관리합니다.
- 상태 관리는 `stores`에서 관리합니다.
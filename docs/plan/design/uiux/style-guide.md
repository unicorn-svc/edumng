# 스타일 가이드 — edumng

> **출처**: Step 15 UI/UX 설계  
> **참고 디자인**: 오늘의집(ohouse) 톤 — `docs/plan/design/uiux/references/레퍼런스분석.md`  
> **사용처**: Step 16 프로토타입 `common.css`에 CSS 변수 그대로 복사 가능

---

## 1. 컬러 팔레트

### 1.1 브랜드 컬러

| 역할 | 토큰 | HEX | 설명 |
|------|------|-----|------|
| Primary (CTA·시그니처) | `--color-primary` | `#0E9F8E` | 강사 신뢰감을 주는 Teal Blue, 모든 핵심 액션 버튼·활성 탭·포커스 보더에 사용 |
| Primary Hover | `--color-primary-hover` | `#0B7E72` | 버튼·링크 마우스오버 시 어두워짐 |
| Primary Soft | `--color-primary-soft` | `#E6F5F3` | 활성 탭 배경, 선택된 칩, 정보 카드 배경 |
| Secondary (보조) | `--color-secondary` | `#3B82F6` | 보조 액션(필터 적용·외부 연결 표시) |
| Accent (강조) | `--color-accent` | `#F59E0B` | 신규/이벤트 라벨, Early Bird 강조 |

### 1.2 상태 컬러 (4종 필수)

| 상태 | 토큰 | HEX | 사용처 |
|------|------|-----|--------|
| Success (입금 확인·수료) | `--color-success` | `#16A34A` | 입금 매칭 성공, 수료 발급 완료, 출석 인정 |
| Warning (대기·주의) | `--color-warning` | `#F59E0B` | 미입금·동명이인 충돌, 대기열, 보류 상태 |
| Error (취소·실패) | `--color-error` | `#DC2626` | 환불 진행, 폐강, 발송 실패, 검증 오류 |
| Info (안내·중립) | `--color-info` | `#0EA5E9` | 안내 메시지, 진행 중, D-1 리마인더 예약 |

### 1.3 상태 Soft (배경)

| 토큰 | HEX | 사용처 |
|------|-----|--------|
| `--color-success-soft` | `#DCFCE7` | Success Badge 배경 |
| `--color-warning-soft` | `#FEF3C7` | Warning Badge 배경 |
| `--color-error-soft` | `#FEE2E2` | Error Badge 배경 |
| `--color-info-soft` | `#E0F2FE` | Info Badge·Toast 배경 |

### 1.4 텍스트 컬러

| 역할 | 토큰 | HEX | 대비비 (vs White) |
|------|------|-----|:------------------:|
| Primary Text | `--color-text-primary` | `#1A1A1A` | 16.94:1 (AAA) |
| Secondary Text | `--color-text-secondary` | `#6B6B6B` | 5.74:1 (AA) |
| Tertiary Text (Caption) | `--color-text-tertiary` | `#A0A0A0` | 2.95:1 (UI 컴포넌트 한정) |
| Disabled Text | `--color-text-disabled` | `#C0C0C0` | 비활성 라벨 |
| Inverse Text | `--color-text-inverse` | `#FFFFFF` | 어두운 배경 위 텍스트 |

### 1.5 배경·표면

| 역할 | 토큰 | HEX |
|------|------|-----|
| Background (Base) | `--color-bg` | `#FFFFFF` |
| Surface (Card) | `--color-surface` | `#FAFAFA` |
| Surface Alt (Warm) | `--color-surface-alt` | `#F5F1EB` |
| Surface Inverse (Modal Overlay) | `--color-overlay` | `rgba(0,0,0,0.6)` |
| Divider | `--color-divider` | `#EAEAEA` |
| Border Default | `--color-border` | `#EAEAEA` |
| Border Strong | `--color-border-strong` | `#D4D4D4` |

---

## 2. 타이포그래피

### 2.1 폰트

```css
--font-family-base: 'Pretendard', -apple-system, BlinkMacSystemFont,
  'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif;
--font-family-mono: 'JetBrains Mono', 'D2Coding', monospace;
```

> Pretendard는 무료 웹폰트로 SUIT·Apple SD Gothic Neo와 유사한 한글 가독성을 제공.

### 2.2 텍스트 스케일

| 역할 | 토큰 | 크기 | 굵기 | 행간 | 사용처 |
|------|------|:----:|:----:|:----:|--------|
| Display | `--text-display` | 28px | 700 | 1.30 | 온보딩 환영·결과 페이지 큰 헤드 |
| H1 | `--text-h1` | 22px | 700 | 1.35 | 페이지 타이틀 |
| H2 | `--text-h2` | 18px | 600 | 1.40 | 섹션 헤더 |
| H3 | `--text-h3` | 16px | 600 | 1.40 | 카드 타이틀, 폼 그룹 |
| Body | `--text-body` | 14px | 400 | 1.55 | 본문 기본 |
| Body Strong | `--text-body-strong` | 14px | 600 | 1.55 | 본문 강조(이름·금액) |
| Caption | `--text-caption` | 12px | 400 | 1.50 | 보조 정보·메타 |
| Button | `--text-button` | 14px | 600 | 1.20 | 모든 버튼 텍스트 |
| Tab/Nav | `--text-nav` | 13px | 500 | 1.30 | 하단 탭·상단 탭 |

---

## 3. 간격 시스템 (8px 그리드)

| 토큰 | 값 | 사용 예시 |
|------|:--:|----------|
| `--space-xs` | 4px | 아이콘과 라벨 사이, 칩 안쪽 |
| `--space-sm` | 8px | 폼 라벨과 입력 사이, 작은 카드 안쪽 |
| `--space-md` | 16px | 카드 padding, 페이지 좌우 여백(모바일) |
| `--space-lg` | 24px | 섹션 간 간격, 페이지 좌우 여백(태블릿) |
| `--space-xl` | 32px | 큰 섹션 구분, 페이지 좌우 여백(데스크톱) |
| `--space-2xl` | 48px | 페이지 상단·하단 큰 여백 |

페이지 좌우 패딩: 모바일 16px / 태블릿 24px / 데스크톱 32px.

---

## 4. 둥근 모서리·그림자

```css
--radius-sm: 4px;   /* 칩, 작은 라벨 */
--radius-md: 8px;   /* 버튼, 인풋, 작은 카드 */
--radius-lg: 12px;  /* 카드, 모달 */
--radius-xl: 16px;  /* 큰 모달, 바텀시트 */
--radius-pill: 999px; /* 필 모양 칩, Floating Action Button */

--shadow-sm: 0 1px 2px rgba(0,0,0,0.04);                   /* 인풋 hover */
--shadow-md: 0 2px 8px rgba(0,0,0,0.04);                   /* 카드 기본 */
--shadow-lg: 0 8px 24px rgba(0,0,0,0.08);                  /* 모달, 드롭다운 */
--shadow-focus: 0 0 0 3px rgba(14,159,142,0.25);           /* 포커스 링 */
```

---

## 5. 아이콘

- **라이브러리**: [Lucide Icons](https://lucide.dev) (Outlined, 무료, MIT)
- **크기 토큰**: `--icon-sm: 16px`, `--icon-md: 20px`, `--icon-lg: 24px`
- **스타일**: 1.5px stroke, outlined 통일
- **단독 아이콘 사용 금지** — 항상 텍스트 라벨 병기 또는 `aria-label` 필수

---

## 6. 반응형 브레이크포인트

```css
/* Mobile First — 기본은 모바일, min-width로 확장 */
--bp-sm: 768px;   /* 태블릿 시작 */
--bp-md: 1024px;  /* 데스크톱 시작 */
--bp-lg: 1280px;  /* 와이드 데스크톱 */
```

| 브레이크포인트 | 폭 | 레이아웃 전략 |
|---------------|-----|---------------|
| 모바일 | < 768px | 단일 컬럼, 하단 탭 네비, 햄버거 보조, 터치 타깃 최소 44×44px, 풀-블리드 카드 |
| 태블릿 | 768~1023px | 2단 그리드, 상단 탭 또는 좌측 사이드바, 24px 좌우 여백 |
| 데스크톱 | ≥ 1024px | 다단 그리드(콕핏 3분할), 좌측 영구 사이드바, 32px 좌우 여백, 마우스 hover 인터랙션 활성 |

---

## 7. 인터랙션 디자인

### 7.1 애니메이션 원칙

| 토큰 | 값 | 사용처 |
|------|----|--------|
| `--duration-fast` | 150ms | 색 변경, hover |
| `--duration-base` | 300ms | 페이지 전환, 모달 열림 |
| `--duration-slow` | 500ms | 큰 시각 변환, 차트 등장 |
| `--easing-default` | ease-in-out | 모든 기본 전환 |
| `--easing-emphasis` | cubic-bezier(0.2, 0.8, 0.2, 1) | 액센트 전환(바텀시트) |

### 7.2 마이크로 인터랙션 (도메인 특화)

| 인터랙션 | 트리거 | 동작 | UFR 매핑 |
|---------|--------|------|----------|
| **Swipe-to-Confirm (입금 확정)** | 수강생 카드 좌→우 스와이프 | 입금 확정 액션 즉시 실행, 햅틱 진동, 카드 색상 Success로 변환(300ms) | UFR-ENR-040 |
| **Skeleton Loading** | 강의·수강생 목록 API 호출 중 | 카드 골격 회색 펄스(1초 주기) | UFR-COC-010 |
| **Pull-to-Refresh** | 수강생 목록 상단 당김 | 스피너 + 거래내역 재동기화 | UFR-ENR-030a |
| **Confetti on 수료** | 수료증 PDF 일괄 발급 성공 | 화면 상단 색종이 1.5초, 격려 문구 | UFR-LIV-060 |
| **Animated Number Counter** | 통계 카드 진입 | 0 → 실제 값 1초 카운트업 | UFR-COC-010 |
| **Sticky Header Compact** | 강의 상세 스크롤 시 | 헤더 높이 80→56px, 강좌명 1줄로 압축 | UFR-CRS-010 |
| **Tab Slide** | 탭 전환 | 컨텐츠 좌우 슬라이드 200ms | UFR-COC-010 |
| **Toast Auto-dismiss** | 발송 완료 등 | 하단에서 등장 → 3초 후 페이드 아웃 | UFR-NTF-010 |
| **Confirmation Modal** | 환불·강의 삭제 등 비가역 액션 | 가운데 정렬 모달, "되돌릴 수 없음" 명시 | UFR-ENR-070 |

### 7.3 상태 전환 (입금 확정 예시)

```
[미입금 카드 (Warning)] 
    ↓ 스와이프 시작 (50ms hint)
[스와이프 중 (Background: success-soft)]
    ↓ 임계 도달 (햅틱 진동)
[확정 액션 실행 (Loading 200ms)]
    ↓ 성공
[Success 카드 + Toast "입금 확정·자동 안내 발송"]
```

---

## 8. CSS 변수 통합 (common.css에 그대로 사용)

```css
:root {
  /* ── Colors ── */
  --color-primary: #0E9F8E;
  --color-primary-hover: #0B7E72;
  --color-primary-soft: #E6F5F3;
  --color-secondary: #3B82F6;
  --color-accent: #F59E0B;

  --color-success: #16A34A;
  --color-warning: #F59E0B;
  --color-error: #DC2626;
  --color-info: #0EA5E9;

  --color-success-soft: #DCFCE7;
  --color-warning-soft: #FEF3C7;
  --color-error-soft: #FEE2E2;
  --color-info-soft: #E0F2FE;

  --color-text-primary: #1A1A1A;
  --color-text-secondary: #6B6B6B;
  --color-text-tertiary: #A0A0A0;
  --color-text-disabled: #C0C0C0;
  --color-text-inverse: #FFFFFF;

  --color-bg: #FFFFFF;
  --color-surface: #FAFAFA;
  --color-surface-alt: #F5F1EB;
  --color-overlay: rgba(0,0,0,0.6);
  --color-divider: #EAEAEA;
  --color-border: #EAEAEA;
  --color-border-strong: #D4D4D4;

  /* ── Typography ── */
  --font-family-base: 'Pretendard', -apple-system, BlinkMacSystemFont,
    'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif;
  --font-family-mono: 'JetBrains Mono', 'D2Coding', monospace;

  --text-display: 28px;
  --text-h1: 22px;
  --text-h2: 18px;
  --text-h3: 16px;
  --text-body: 14px;
  --text-body-strong: 14px;
  --text-caption: 12px;
  --text-button: 14px;
  --text-nav: 13px;

  /* ── Spacing ── */
  --space-xs: 4px;
  --space-sm: 8px;
  --space-md: 16px;
  --space-lg: 24px;
  --space-xl: 32px;
  --space-2xl: 48px;

  /* ── Radius ── */
  --radius-sm: 4px;
  --radius-md: 8px;
  --radius-lg: 12px;
  --radius-xl: 16px;
  --radius-pill: 999px;

  /* ── Shadow ── */
  --shadow-sm: 0 1px 2px rgba(0,0,0,0.04);
  --shadow-md: 0 2px 8px rgba(0,0,0,0.04);
  --shadow-lg: 0 8px 24px rgba(0,0,0,0.08);
  --shadow-focus: 0 0 0 3px rgba(14,159,142,0.25);

  /* ── Icon ── */
  --icon-sm: 16px;
  --icon-md: 20px;
  --icon-lg: 24px;

  /* ── Motion ── */
  --duration-fast: 150ms;
  --duration-base: 300ms;
  --duration-slow: 500ms;
  --easing-default: ease-in-out;
  --easing-emphasis: cubic-bezier(0.2, 0.8, 0.2, 1);

  /* ── Breakpoints (참고용, JS에서 사용) ── */
  --bp-sm: 768px;
  --bp-md: 1024px;
  --bp-lg: 1280px;
}

/* ── 다크모드 (Phase 2 보존) ── */
@media (prefers-color-scheme: dark) {
  /* Phase 2 — MVP 범위 외 */
}
```

---

## 9. 접근성 (WCAG 2.1 AA)

| 기준 | 적용 |
|------|------|
| 텍스트 대비비 | 본문 4.5:1 이상(Primary Text on White 16.94:1 ✅) |
| UI 컴포넌트 대비비 | 3:1 이상(Primary Teal on White 3.41:1 ✅ — CTA·아이콘 한정 사용) |
| 터치 타깃 | 최소 44×44px (모바일 모든 버튼·탭) |
| 키보드 포커스 | `outline: none` 금지, `--shadow-focus` 보더 의무 |
| 아이콘 | `aria-label` 또는 텍스트 라벨 병기 |
| 폼 라벨 | 모든 input에 `<label>` 명시, placeholder 단독 라벨 금지 |
| 오류 메시지 | 시각(빨강 + 아이콘) + 스크린리더(`aria-live="polite"`) |
| 동영상·녹화본 | 자동 자막(STT) + 화자 분리 (UFR-AI-020) |

---

## 10. 도메인 특화 컴포넌트 토큰

### 10.1 StatusBadge (입금/출결/수료 4종)

| 상태 | 색 (foreground) | 배경 (soft) | 라벨 (예) |
|------|----------------|------------|-----------|
| 정상/완료 | `--color-success` | `--color-success-soft` | "입금 확인", "출석", "수료" |
| 대기/주의 | `--color-warning` | `--color-warning-soft` | "입금 대기", "결석", "보류" |
| 실패/취소 | `--color-error` | `--color-error-soft` | "환불 진행", "지각", "폐강" |
| 정보/예약 | `--color-info` | `--color-info-soft` | "리마인더 예약", "안내 발송" |

### 10.2 AttendanceCell (회차별 출결 셀)

- 크기: 32×32px (모바일) / 40×40px (데스크톱)
- 색상: 출석=Success Soft, 결석=Error Soft, 지각=Warning Soft, 미진행=Border 회색
- 호버 시 회차 일자·시간·발언 비율 툴팁

### 10.3 RefundPolicyCard (환불 규정 카드)

- 배경: `--color-surface-alt` (웜 베이지)
- 좌측 아이콘: 정보(`info` lucide) Info 색
- 본문: 청약철회 7일 + 강사 정의 환불 규정 함께 명시

### 10.4 ZoomLinkBlock (Zoom 입장 링크 블록)

- 배경: `--color-primary-soft`
- 좌측 라벨: "라이브 입장 링크" + 회차 일자
- 우측: 복사 버튼 + 새 탭 열기 버튼
- 만료 1시간 전 색상이 Warning으로 변환

---

## 11. 산출물 보관

- 본 파일: `docs/plan/design/uiux/style-guide.md`
- 연관 산출물: `docs/plan/design/uiux/uiux.md`
- 레퍼런스: `docs/plan/design/uiux/references/레퍼런스분석.md`
- 다음 단계 활용: Step 16 프로토타입의 `common.css`로 `:root` 블록 그대로 사용

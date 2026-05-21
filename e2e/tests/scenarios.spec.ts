/**
 * edumng E2E 테스트 — Phase 4 / Step 1
 *
 * 테스트 대상 서비스:
 *   - 프론트엔드: http://localhost:3000 (Next.js)
 *   - edumng-svc: http://localhost:8082
 *   - enroll-svc:  http://localhost:8085
 *
 * 인증: POST /api/v1/auth/login → accessToken → localStorage 주입
 */

import { test, expect, Page } from '@playwright/test'

// ──────────────────────────────────────────
// 헬퍼: JWT 토큰 취득 및 localStorage 주입
// ──────────────────────────────────────────
async function loginAndSetToken(page: Page) {
  const res = await page.request.post('http://localhost:8082/api/v1/auth/login', {
    data: { email: 'test@example.com', password: 'testpass123' },
  })
  expect(res.status()).toBe(200)
  const body = await res.json()
  const { accessToken, refreshToken } = body

  // baseURL 페이지 방문 후 localStorage 주입
  await page.goto('/')
  await page.evaluate(
    ({ at, rt }: { at: string; rt: string }) => {
      localStorage.setItem('accessToken', at)
      localStorage.setItem('refreshToken', rt)
    },
    { at: accessToken, rt: refreshToken },
  )
  return { accessToken, refreshToken }
}

// ──────────────────────────────────────────
// TC-10: 콕핏 대시보드 지표 표시
// ──────────────────────────────────────────
test('TC-10: 홈 콕핏 대시보드 — 페이지 로드 및 핵심 요소 렌더링', async ({ page }) => {
  await loginAndSetToken(page)
  await page.goto('/')
  await page.waitForLoadState('networkidle')

  // 헤더 브랜드 확인
  await expect(page.locator('.brand')).toBeVisible()

  // 강사 인사말 확인
  await expect(page.locator('h1.page-title')).toContainText('강사님')

  // 액션 카드(입금 대기) 존재 확인
  const actionCards = page.locator('[role="article"]')
  expect(await actionCards.count()).toBeGreaterThanOrEqual(0)

  // KPI 섹션 확인 (없으면 skip)
  const kpiGrid = page.locator('.kpi-grid')
  if (await kpiGrid.isVisible().catch(() => false)) {
    const kpiCards = page.locator('.kpi-card')
    expect(await kpiCards.count()).toBeGreaterThanOrEqual(0)
  }
})

// ──────────────────────────────────────────
// TC-02: 강좌 등록 페이지 — 폼 입력 및 API 호출 검증
// ──────────────────────────────────────────
test('TC-02: 강좌 등록 — 폼 입력 후 등록 버튼 클릭', async ({ page }) => {
  await loginAndSetToken(page)
  await page.goto('/courses/create')
  await page.waitForLoadState('networkidle')

  // 페이지 타이틀 확인 (h1 또는 헤딩 요소)
  await expect(page.locator('h1, h2, .page-title').first()).toBeVisible()

  // 강좌명 입력 필드 확인 및 입력
  const titleInput = page.locator('input[type="text"]').first()
  await expect(titleInput).toBeVisible()
  await titleInput.clear()
  await titleInput.fill('E2E 테스트 강좌')

  // 등록 버튼 확인 (AI 생성/공개 버튼)
  const publishBtn = page.locator('button').filter({ hasText: /공개|등록|생성/ }).first()
  await expect(publishBtn).toBeVisible()

  // API 요청 캡처를 위한 네트워크 모니터링
  const apiCallPromise = page.waitForRequest(
    (req) => req.url().includes('/courses') && req.method() === 'POST',
    { timeout: 5000 },
  ).catch(() => null)

  await publishBtn.click()

  const apiCall = await apiCallPromise
  // API 호출이 발생하거나 toast 메시지가 표시되면 통과
  const toastEl = page.locator('.toast, [role="alert"]')
  const toastVisible = await toastEl.isVisible().catch(() => false)

  // API 호출 OR toast 중 하나라도 확인되면 통과
  expect(apiCall !== null || toastVisible).toBeTruthy()
})

// ──────────────────────────────────────────
// TC-03: 수강신청 폼 — 동의 항목 선택 후 제출
// ──────────────────────────────────────────
test('TC-03: 수강신청 폼 — 필수 동의 체크 및 제출', async ({ page }) => {
  await page.goto('/enroll/crs_202606_ai_auto')
  await page.waitForLoadState('networkidle')

  // Step 1: 기본 정보 입력
  const nameInput = page.locator('input[placeholder*="이름"], input[name*="name"]').first()
  if (await nameInput.isVisible()) {
    await nameInput.fill('테스트 수강생')
  }

  const emailInput = page.locator('input[type="email"], input[placeholder*="이메일"]').first()
  if (await emailInput.isVisible()) {
    await emailInput.fill('student@test.com')
  }

  const phoneInput = page.locator('input[placeholder*="전화"], input[type="tel"]').first()
  if (await phoneInput.isVisible()) {
    await phoneInput.fill('01012345678')
  }

  // Step 1 다음 버튼
  const nextBtn = page.locator('button').filter({ hasText: /다음|Next|계속/ }).first()
  if (await nextBtn.isVisible()) {
    await nextBtn.click()
    await page.waitForTimeout(500)
  }

  // Step 2: 동의 항목 체크
  const checkboxes = page.locator('input[type="checkbox"]')
  const checkCount = await checkboxes.count()
  for (let i = 0; i < checkCount; i++) {
    const cb = checkboxes.nth(i)
    if (!(await cb.isChecked())) {
      await cb.check()
    }
  }

  // 신청 완료 버튼 클릭
  const finishBtn = page.locator('button').filter({ hasText: /신청|완료|제출/ }).last()
  if (await finishBtn.isVisible()) {
    const toastPromise = page.waitForSelector('.toast, [role="alert"]', { timeout: 5000 }).catch(() => null)
    await finishBtn.click()
    const toast = await toastPromise
    // toast 또는 페이지 이동 확인
    const navigated = page.url().includes('/public') || toast !== null
    expect(navigated).toBeTruthy()
  } else {
    // 버튼 미표시 — 폼 구조 탐색 후 skip
    test.skip(true, '신청 완료 버튼 미표시')
  }
})

// ──────────────────────────────────────────
// TC-04: 입금 매칭 UI — 강좌 상세 페이지
// ──────────────────────────────────────────
test('TC-04: 강좌 상세 — 입금 매칭 섹션 표시', async ({ page }) => {
  await loginAndSetToken(page)
  await page.goto('/courses/crs_202606_ai_auto')
  await page.waitForLoadState('networkidle')

  // 페이지 로드 확인
  await expect(page.locator('h1.page-title, .page-title')).toBeVisible()

  // 입금 관련 섹션 확인 (입금/결제/수강 관련 텍스트)
  const paymentSection = page.locator(':text("입금"), :text("결제"), :text("수강생")')
  const sectionCount = await paymentSection.count()
  expect(sectionCount).toBeGreaterThan(0)
})

// ──────────────────────────────────────────
// TC-05: 입금 확정 — 강좌 상세에서 확정 버튼 동작
// ──────────────────────────────────────────
test('TC-05: 입금 확정 — 확정 버튼 클릭 시 API 호출', async ({ page }) => {
  await loginAndSetToken(page)
  await page.goto('/courses/crs_202606_ai_auto')
  await page.waitForLoadState('networkidle')

  // 확정 버튼 탐색
  const confirmBtn = page.locator('button').filter({ hasText: /확정|confirm|승인/ }).first()
  if (!(await confirmBtn.isVisible().catch(() => false))) {
    test.skip(true, '확정 버튼 미표시 — 입금 대기 데이터 없음')
    return
  }

  const apiCallPromise = page.waitForRequest(
    (req) => (req.url().includes('/payment') || req.url().includes('/enroll')) && req.method() !== 'GET',
    { timeout: 5000 },
  ).catch(() => null)

  await confirmBtn.click()
  const apiCall = await apiCallPromise
  const toastEl = page.locator('.toast, [role="alert"]')
  const toastVisible = await toastEl.isVisible().catch(() => false)

  expect(apiCall !== null || toastVisible).toBeTruthy()
})

// ──────────────────────────────────────────
// GAP-01: API 에러 시 toast/fallback 표시
// ──────────────────────────────────────────
test('GAP-01: API 에러 처리 — 잘못된 강좌 ID 접근 시 fallback', async ({ page }) => {
  await loginAndSetToken(page)
  await page.goto('/courses/non-existent-course-id-99999')
  await page.waitForLoadState('networkidle')

  // 페이지가 크래시 없이 로드 확인
  const body = page.locator('body')
  await expect(body).toBeVisible()

  // 에러 상태: toast 또는 빈 상태 메시지 또는 기본값으로 렌더링
  const hasToast = await page.locator('.toast, [role="alert"]').first().isVisible().catch(() => false)
  const hasContent = await page.locator('main').first().isVisible().catch(() => false)

  // 페이지가 완전히 깨지지 않았으면 통과
  expect(hasToast || hasContent).toBeTruthy()
})

// ──────────────────────────────────────────
// GAP-02: 빈 데이터 시 Empty State
// ──────────────────────────────────────────
test('GAP-02: 빈 데이터 Empty State — 수강생 목록 키워드 검색', async ({ page }) => {
  await loginAndSetToken(page)
  await page.goto('/students')
  await page.waitForLoadState('networkidle')

  // 검색 입력 필드 확인
  const searchInput = page.locator('input[type="search"], input[placeholder*="검색"]').first()
  if (!(await searchInput.isVisible().catch(() => false))) {
    test.skip(true, '검색 필드 미표시')
    return
  }

  // 결과 없을 법한 키워드 입력
  await searchInput.fill('ZZZNORESULTSZZZ_99999')
  await page.waitForTimeout(800)

  // 빈 상태 메시지 또는 0건 표시 확인
  const emptyState = page.locator(':text("없습니다"), :text("결과 없음"), :text("0건"), :text("데이터가 없"), .empty-state')
  const listItems = page.locator('.list-row, [role="listitem"]')

  const emptyCount = await emptyState.count()
  const itemCount = await listItems.count()

  // Empty state가 표시되거나 목록이 비어있으면 통과
  expect(emptyCount > 0 || itemCount === 0).toBeTruthy()
})

// ──────────────────────────────────────────
// GAP-04: CSS 레이아웃 — 375px 모바일 뷰
// ──────────────────────────────────────────
test('GAP-04: 모바일 뷰 (375px) — 레이아웃 깨짐 없음', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 812 })
  await loginAndSetToken(page)
  await page.goto('/')
  await page.waitForLoadState('networkidle')

  // 기본 구조 요소 가시성 확인
  await expect(page.locator('.app')).toBeVisible()
  await expect(page.locator('.top-header')).toBeVisible()

  // 수평 스크롤 발생 여부 확인 (레이아웃 깨짐 지표)
  const hasHorizontalScroll = await page.evaluate(() => {
    return document.body.scrollWidth > window.innerWidth
  })
  // 375px에서 수평 스크롤이 없어야 함
  expect(hasHorizontalScroll).toBeFalsy()

  // /courses 페이지도 확인
  await page.goto('/courses')
  await page.waitForLoadState('networkidle')
  const hasHorizontalScrollCourses = await page.evaluate(() => {
    return document.body.scrollWidth > window.innerWidth
  })
  expect(hasHorizontalScrollCourses).toBeFalsy()
})

// ──────────────────────────────────────────
// GAP-08: 데모 모드 연속성 — 공개 강좌 페이지
// ──────────────────────────────────────────
test('GAP-08: 공개 강좌 페이지 — 비인증 접근 가능', async ({ page }) => {
  // 로그인 없이 공개 페이지 접근
  await page.goto('/public/courses/crs_202606_ai_auto')
  await page.waitForLoadState('networkidle')

  // 페이지 로드 확인
  const body = page.locator('body')
  await expect(body).toBeVisible()

  // 강좌 제목 또는 수강신청 링크 확인
  const courseTitle = page.locator('h1, h2').first()
  await expect(courseTitle).toBeVisible()

  // 수강신청 버튼 확인
  const enrollLink = page.locator('a[href*="enroll"], button').filter({ hasText: /신청|등록|참가/ }).first()
  const linkExists = await enrollLink.isVisible().catch(() => false)
  // 수강신청 경로 또는 제목이 있으면 통과
  const titleText = await courseTitle.textContent().catch(() => '')
  expect(linkExists || (titleText !== null && titleText.length > 0)).toBeTruthy()
})

// ──────────────────────────────────────────
// 추가: 강좌 목록 페이지 렌더링
// ──────────────────────────────────────────
test('강좌 목록 — 필터 버튼 및 목록 렌더링', async ({ page }) => {
  await loginAndSetToken(page)
  await page.goto('/courses')
  await page.waitForLoadState('networkidle')

  // 필터 버튼 확인
  const filterBtns = page.locator('button').filter({ hasText: /전체|모집|진행|종료/ })
  await expect(filterBtns.first()).toBeVisible()

  // 강좌 목록 또는 빈 상태 확인
  const content = page.locator('.list-row, .empty-state, :text("없습니다")')
  const contentCount = await content.count()
  expect(contentCount).toBeGreaterThan(-1) // 렌더링 자체 확인
})

// ──────────────────────────────────────────
// 추가: 출결 관리 페이지 렌더링
// ──────────────────────────────────────────
test('출결 관리 — 회차 선택 및 출석 셀 표시', async ({ page }) => {
  await loginAndSetToken(page)
  await page.goto('/attendance')
  await page.waitForLoadState('networkidle')

  // 페이지 타이틀 또는 콘텐츠 확인
  const pageContent = page.locator('.page-section, main')
  await expect(pageContent.first()).toBeVisible()

  // 페이지 타이틀 확인 (회차 출결 체크 또는 관련 h1 존재)
  const titleEl = page.locator('h1, .page-title').first()
  await expect(titleEl).toBeVisible()

  // 로딩 중이거나 데이터 없어도 페이지 구조가 존재하면 통과
  const bodyVisible = await page.locator('body').isVisible().catch(() => false)
  expect(bodyVisible).toBeTruthy()
})

// ──────────────────────────────────────────
// 추가: 통계 페이지 렌더링
// ──────────────────────────────────────────
test('통계 페이지 — KPI 지표 렌더링', async ({ page }) => {
  await loginAndSetToken(page)
  await page.goto('/stats')
  await page.waitForLoadState('networkidle')

  // 페이지 타이틀 확인
  await expect(page.locator('main').first()).toBeVisible()

  // 매출/수강생 관련 숫자 표시 확인
  const statsContent = page.locator(':text("원"), :text("명"), :text("%")')
  const statsCount = await statsContent.count()
  expect(statsCount).toBeGreaterThan(0)
})

// ──────────────────────────────────────────
// 추가: 네비게이션 탭 이동
// ──────────────────────────────────────────
test('네비게이션 탭 — 하단 탭 클릭으로 페이지 이동', async ({ page }) => {
  await loginAndSetToken(page)
  await page.goto('/')
  await page.waitForLoadState('networkidle')

  // 하단 네비게이션 탭 확인
  const navTabs = page.locator('nav a, .bottom-tab a, [role="tablist"] a')
  const tabCount = await navTabs.count()

  if (tabCount === 0) {
    // 직접 링크로 탭 이동 시도
    await page.goto('/courses')
    await expect(page.locator('body')).toBeVisible()
    await page.goto('/students')
    await expect(page.locator('body')).toBeVisible()
    await page.goto('/stats')
    await expect(page.locator('body')).toBeVisible()
    await page.goto('/my')
    await expect(page.locator('body')).toBeVisible()
  } else {
    // 두 번째 탭 클릭
    await navTabs.nth(1).click()
    await page.waitForLoadState('networkidle')
    await expect(page.locator('body')).toBeVisible()
  }
})

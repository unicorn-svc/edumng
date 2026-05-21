/**
 * 전체 페이지 스크린샷 수집 스크립트
 * PO/SP 제품 검증용 — .temp/iter-1/ 에 저장
 */
import { test } from '@playwright/test'
import path from 'path'
import fs from 'fs'

const ITER_DIR = path.resolve(__dirname, '../../.temp/iter-1')

async function loginAndSetToken(page: any) {
  const res = await page.request.post('http://localhost:8082/api/v1/auth/login', {
    data: { email: 'test@example.com', password: 'testpass123' },
  })
  const body = await res.json()
  const { accessToken = '', refreshToken = '' } = body
  await page.goto('/')
  await page.evaluate(
    ({ at, rt }: { at: string; rt: string }) => {
      localStorage.setItem('accessToken', at)
      localStorage.setItem('refreshToken', rt)
    },
    { at: accessToken, rt: refreshToken },
  )
}

const pages = [
  { name: 'tc-home', url: '/' },
  { name: 'tc-courses-list', url: '/courses' },
  { name: 'tc-courses-create', url: '/courses/create' },
  { name: 'tc-enroll', url: '/enroll/test-course-01' },
  { name: 'tc-students', url: '/students' },
  { name: 'tc-attendance', url: '/attendance' },
  { name: 'tc-stats', url: '/stats' },
  { name: 'tc-my', url: '/my' },
  { name: 'tc-public-course', url: '/public/courses/test-course-01' },
]

test.beforeAll(() => {
  fs.mkdirSync(ITER_DIR, { recursive: true })
})

for (const { name, url } of pages) {
  test(`screenshot-${name}`, async ({ page }) => {
    try {
      await loginAndSetToken(page)
    } catch {}
    await page.goto(url)
    await page.waitForLoadState('networkidle').catch(() => page.waitForTimeout(2000))
    await page.screenshot({
      path: path.join(ITER_DIR, `${name}.png`),
      fullPage: true,
    })
  })
}

/**
 * Phase 4 / Docker Step 5 — 실제 브라우저 검증
 *
 * 대상은 docker compose 로 띄운 http://localhost:3000 (nginx) 하나뿐이다.
 * 백엔드(:8092)로 직접 가지 않는다 — 그러면 "같은 Origin 구조가 동작한다" 는 것을 검증할 수 없다.
 *
 * curl 로는 증명되지 않는 것만 여기서 본다:
 *   HttpOnly 쿠키의 저장 / 전송, 새로고침 후 세션 복구(메모리 토큰이 사라진 뒤),
 *   라우터 가드, 화면에서의 실제 동작, 브라우저 JS 예외 / CORS 오류 0건.
 *
 * 실행: node step5-check.mjs
 */
import { chromium } from '@playwright/test'

const BASE = 'http://localhost:3000'
const HEADLESS = process.env.HEADED !== '1'

const results = []
let browser

function check(name, ok, detail = '') {
  results.push({ name, ok, detail })
  console.log(`  ${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? ` — ${detail}` : ''}`)
}

const stamp = Date.now().toString().slice(-8)
const USER = { loginId: `s5u${stamp}`, password: 'Password123!', name: `Step5 ${stamp}` }
const PROJECT = `Step5 Project ${stamp}`

// 화면의 선택자 (Login.vue / Projects.vue / Sidebar.vue 기준)
const ID_INPUT = 'input[placeholder^="아이디"]'
const PW_INPUT = 'input[placeholder^="비밀번호"]'
const NAME_INPUT = 'input[placeholder="이름"]'

async function main() {
  browser = await chromium.launch({ channel: 'chrome', headless: HEADLESS })
  const context = await browser.newContext()
  const page = await context.newPage()

  // 브라우저에서 실제로 난 오류를 모은다. 이 스크립트의 마지막 판정 기준이다.
  const jsErrors = []
  const consoleErrors = []
  const httpErrors = []
  page.on('pageerror', (e) => jsErrors.push(String(e)))
  page.on('console', (m) => {
    if (m.type() === 'error') consoleErrors.push(m.text())
  })
  // 브라우저는 실패한 요청을 console.error 로도 남기므로, 어느 요청이었는지 따로 기록한다.
  page.on('response', (r) => {
    if (r.status() >= 400) httpErrors.push(`${r.status()} ${r.request().method()} ${new URL(r.url()).pathname}`)
  })

  console.log('\n[1] 비로그인 접근 / 라우터 가드')
  await page.goto(`${BASE}/projects`, { waitUntil: 'networkidle' })
  check(
    '보호 경로 직접 진입 → /login 으로, redirect 보존',
    page.url().includes('/login') && page.url().includes('redirect=/projects'),
    page.url().replace(BASE, ''),
  )
  // nginx try_files 가 없으면 여기서 404 였다. 화면이 그려졌다는 것이 그 증거다.
  check('로그인 화면이 실제로 렌더됨', await page.locator(ID_INPUT).isVisible())

  console.log('\n[2] 회원가입 → 로그인')
  await page.getByRole('button', { name: /회원가입/ }).click()
  await page.locator(ID_INPUT).fill(USER.loginId)
  await page.locator(PW_INPUT).fill(USER.password)
  await page.locator(NAME_INPUT).fill(USER.name)
  await page.getByRole('button', { name: '가입하기' }).click()
  await page.waitForTimeout(800)
  check('회원가입 성공 안내', await page.getByText('가입되었습니다').isVisible())

  await page.locator(ID_INPUT).fill(USER.loginId)
  await page.locator(PW_INPUT).fill(USER.password)
  await page.getByRole('button', { name: '로그인' }).click()
  await page.waitForURL(`${BASE}/projects`, { timeout: 10000 })
  check('로그인 후 redirect 경로(/projects)로 이동', page.url() === `${BASE}/projects`)
  check('사이드바에 로그인 사용자 표시', await page.getByText(USER.loginId).first().isVisible())

  console.log('\n[3] refresh 쿠키 (HttpOnly)')
  const cookies = await context.cookies()
  const rt = cookies.find((c) => c.name === 'refreshToken')
  check('refreshToken 쿠키 저장됨', !!rt)
  check('HttpOnly = true', !!rt?.httpOnly)
  check('Path = /api/auth', rt?.path === '/api/auth', rt?.path)
  check('SameSite = Lax', rt?.sameSite === 'Lax', String(rt?.sameSite))
  // HttpOnly 면 JS 가 읽을 수 없어야 한다 (XSS 로 탈취되지 않는다는 것의 실제 확인)
  const visibleToJs = await page.evaluate(() => document.cookie)
  check('JS 에서 읽히지 않음 (document.cookie)', !visibleToJs.includes('refreshToken'), visibleToJs || '(빈 문자열)')

  console.log('\n[4] 화면에서 Project 생성')
  await page.getByRole('button', { name: '+ 새 프로젝트' }).click()
  await page.locator('input[placeholder="프로젝트명"]').fill(PROJECT)
  await page.locator('input[placeholder="설명"]').fill('Step 5 브라우저 검증')
  await page.getByRole('button', { name: '저장' }).click()
  await page.waitForTimeout(1200)
  check('목록에 새 Project 표시', await page.getByText(PROJECT).first().isVisible())
  check('소유 배지 표시', await page.getByText('소유').first().isVisible())

  console.log('\n[5] 새로고침 → 세션 복구')
  // Access Token 은 메모리에만 있다. 새로고침으로 사라진 뒤 refresh 쿠키로 되살아나야 한다.
  await page.reload({ waitUntil: 'networkidle' })
  check('새로고침 후에도 /projects 유지 (로그인으로 안 튕김)', page.url() === `${BASE}/projects`)
  check('새로고침 후 데이터 표시', await page.getByText(PROJECT).first().isVisible())

  console.log('\n[6] SPA 딥링크 (nginx try_files)')
  await page.goto(`${BASE}/tasks/search`, { waitUntil: 'networkidle' })
  check('주소 직접 입력으로 진입 (404 아님)', page.url().includes('/tasks/search'))
  check('검색 화면 렌더', (await page.locator('body').innerText()).length > 50)

  console.log('\n[7] 브라우저 오류 집계')
  check('JS 예외 0건', jsErrors.length === 0, jsErrors.join(' | '))
  const cors = consoleErrors.filter((t) => /CORS|Access-Control/i.test(t))
  check('CORS 오류 0건', cors.length === 0, cors.join(' | '))

  // 설계상 나오는 401 은 오류가 아니다 — 앱 시작 / 새로고침 때 토큰이 메모리에 없어
  // /me 나 /refresh 가 먼저 401 을 받고, 그 다음 refresh → 재시도로 복구된다(lib/api.ts).
  // 브라우저는 이 실패 응답도 console.error 로 남기므로 그것만으로 판정하면 안 된다.
  const expected401 = /^401 (GET \/api\/users\/me|POST \/api\/auth\/refresh)$/
  const unexpected = httpErrors.filter((e) => !expected401.test(e))
  console.log(`      (관측된 4xx/5xx: ${httpErrors.join(', ') || '없음'})`)
  check('예상 밖 HTTP 오류 0건', unexpected.length === 0, unexpected.join(' | '))

  const otherConsole = consoleErrors.filter((t) => !/Failed to load resource/i.test(t))
  check('네트워크 외 console.error 0건', otherConsole.length === 0, otherConsole.slice(0, 3).join(' | '))

  await context.close()
  return { USER, PROJECT }
}

try {
  await main()
} catch (e) {
  check('스크립트 실행 중 예외', false, String(e).split('\n')[0])
} finally {
  await browser?.close()
}

const failed = results.filter((r) => !r.ok)
console.log(`\n${results.length - failed.length} / ${results.length} 통과`)
if (failed.length) {
  console.log('실패:')
  failed.forEach((f) => console.log(`  - ${f.name}${f.detail ? ` — ${f.detail}` : ''}`))
}
// 재기동 후 데이터 유지 확인(2단계 실행)에서 쓰도록 계정 / 프로젝트 이름을 남긴다
console.log(`\n계정: ${USER.loginId} / ${USER.password}`)
console.log(`프로젝트: ${PROJECT}`)
process.exit(failed.length ? 1 : 0)

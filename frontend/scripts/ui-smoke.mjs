import { chromium } from 'playwright-core'
import fs from 'node:fs'
import path from 'node:path'

const BASE = 'http://127.0.0.1:5173'
const EDGE = process.env.EDGE_PATH || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
const OUT = path.resolve(process.cwd(), '..', 'docs', 'screenshots')
fs.mkdirSync(OUT, { recursive: true })

const browser = await chromium.launch({ executablePath: EDGE, headless: true })
const consoleErrors = []

async function login(page, username) {
  await page.goto(`${BASE}/#/login`)
  await page.getByPlaceholder('Enter your username').fill(username)
  await page.getByPlaceholder('Enter your password').fill('Password@123')
  await page.getByRole('button', { name: /Sign in/ }).click()
  await page.getByRole('heading', { name: 'Dashboard' }).waitFor({ timeout: 15000 })
  await page.waitForTimeout(1600)
}

async function shot(page, name) {
  await page.screenshot({ path: path.join(OUT, `${name}.png`), fullPage: false })
  console.log(`saved ${name}.png`)
}

async function openAs(username) {
  const context = await browser.newContext({ viewport: { width: 1440, height: 1000 }, deviceScaleFactor: 1 })
  const page = await context.newPage()
  page.on('pageerror', (error) => consoleErrors.push(`${username}: ${error.message}`))
  page.on('console', (msg) => {
    if (msg.type() === 'error') consoleErrors.push(`${username}: ${msg.text()}`)
  })
  await login(page, username)
  return { context, page }
}

// Administrator
{
  const { context, page } = await openAs('admin')
  await shot(page, 'admin-dashboard')
  await page.goto(`${BASE}/#/admin/users`)
  await page.waitForTimeout(1600)
  await shot(page, 'admin-users')
  await page.goto(`${BASE}/#/admin/categories`)
  await page.waitForTimeout(1000)
  await shot(page, 'admin-categories')
  await page.goto(`${BASE}/#/scores`)
  await page.waitForTimeout(1600)
  await shot(page, 'admin-scores')
  await page.getByRole('button', { name: 'Manage' }).first().click()
  await page.waitForTimeout(1400)
  await shot(page, 'admin-student-score-dialog')
  await page.keyboard.press('Escape')
  await page.goto(`${BASE}/#/rankings`)
  await page.waitForTimeout(1600)
  await shot(page, 'admin-rankings')
  await context.close()
}

// Advisor
{
  const { context, page } = await openAs('advisor1')
  await shot(page, 'advisor-dashboard')
  await page.goto(`${BASE}/#/reviews/second`)
  await page.waitForTimeout(1600)
  await shot(page, 'advisor-second-review')
  await context.close()
}

// Class representative
{
  const { context, page } = await openAs('rep1')
  await shot(page, 'rep-dashboard')
  await page.goto(`${BASE}/#/reviews/first`)
  await page.waitForTimeout(1600)
  await shot(page, 'rep-first-review')
  await page.getByRole('button', { name: 'Review' }).first().click()
  await page.waitForTimeout(1300)
  await shot(page, 'rep-review-dialog')
  await context.close()
}

// Student
{
  const { context, page } = await openAs('student1')
  await shot(page, 'student-dashboard')
  await page.goto(`${BASE}/#/student/applications`)
  await page.waitForTimeout(1600)
  await shot(page, 'student-applications')
  await page.getByRole('button', { name: /New application/ }).click()
  await page.waitForTimeout(700)
  await shot(page, 'student-new-application-dialog')
  await page.keyboard.press('Escape')
  await page.goto(`${BASE}/#/student/evaluation`)
  await page.waitForTimeout(1600)
  await shot(page, 'student-evaluation')
  await context.close()
}

await browser.close()

if (consoleErrors.length) {
  console.error('Console errors:')
  consoleErrors.forEach((message) => console.error(`- ${message}`))
  process.exitCode = 1
} else {
  console.log('No browser console errors captured.')
}

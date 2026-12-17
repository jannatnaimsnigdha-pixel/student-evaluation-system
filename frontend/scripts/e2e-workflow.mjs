import { chromium } from 'playwright-core'
import path from 'node:path'

const BASE = 'http://127.0.0.1:5173'
const EDGE = process.env.EDGE_PATH || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
const TEST_TITLE = `E2E Service Award ${Date.now()}`
const FILE = path.resolve(process.cwd(), '..', 'sample-data', 'supporting-document.png')

const browser = await chromium.launch({ executablePath: EDGE, headless: true })
const errors = []

async function openAs(username) {
  const context = await browser.newContext({ viewport: { width: 1440, height: 1000 } })
  const page = await context.newPage()
  page.on('pageerror', (error) => errors.push(`${username}: ${error.message}`))
  page.on('console', (message) => {
    if (message.type() === 'error') errors.push(`${username}: ${message.text()}`)
  })
  await page.goto(`${BASE}/#/login`)
  await page.getByPlaceholder('Enter your username').fill(username)
  await page.getByPlaceholder('Enter your password').fill('Password@123')
  await page.getByRole('button', { name: /Sign in/ }).click()
  await page.getByRole('heading', { name: 'Dashboard' }).waitFor({ timeout: 15000 })
  await page.waitForTimeout(1200)
  return { context, page }
}

async function waitForSuccess(page) {
  await page.locator('.el-message--success').first().waitFor({ timeout: 8000 })
  await page.waitForTimeout(900)
}

// 1. Student creates a new application with a real file upload.
{
  const { context, page } = await openAs('student1')
  await page.goto(`${BASE}/#/student/applications`)
  await page.waitForTimeout(1200)
  await page.getByRole('button', { name: /New application/ }).click()
  await page.getByPlaceholder('Short summary, e.g. Regional Programming Contest').fill(TEST_TITLE)
  await page.getByPlaceholder('Describe the activity and your contribution').fill(
    'End-to-end verification of the application form, attachment upload and review workflow.'
  )
  await page.locator('input[type="file"]').setInputFiles(FILE)
  await page.waitForTimeout(500)
  await page.getByRole('button', { name: 'Submit application' }).click()
  await waitForSuccess(page)
  await page.getByRole('button', { name: /New application/ }).waitFor({ timeout: 5000 })
  console.log('Student created application:', TEST_TITLE)
  await context.close()
}

// 2. Class representative performs the first-tier approval.
{
  const { context, page } = await openAs('rep1')
  await page.goto(`${BASE}/#/reviews/first`)
  await page.waitForTimeout(1500)
  const row = page.locator('.el-table__row', { hasText: TEST_TITLE }).first()
  await row.waitFor({ timeout: 8000 })
  await row.getByRole('button', { name: 'Review' }).click()
  await page.getByRole('button', { name: 'Submit first-tier decision' }).waitFor({ timeout: 8000 })
  await page.getByRole('button', { name: 'Submit first-tier decision' }).click()
  await waitForSuccess(page)
  console.log('Class representative approved the application.')
  await context.close()
}

// 3. Advisor performs the second-tier approval.
{
  const { context, page } = await openAs('advisor1')
  await page.goto(`${BASE}/#/reviews/second`)
  await page.waitForTimeout(1500)
  const row = page.locator('.el-table__row', { hasText: TEST_TITLE }).first()
  await row.waitFor({ timeout: 8000 })
  await row.getByRole('button', { name: 'Review' }).click()
  await page.getByRole('button', { name: 'Submit second-tier decision' }).waitFor({ timeout: 8000 })
  await page.getByRole('button', { name: 'Submit second-tier decision' }).click()
  await waitForSuccess(page)
  console.log('Advisor approved the application.')
  await context.close()
}

// 4. Student checks the resulting status.
{
  const { context, page } = await openAs('student1')
  await page.goto(`${BASE}/#/student/applications`)
  await page.waitForTimeout(1500)
  const rows = page.locator('.el-table__row', { hasText: TEST_TITLE })
  const count = await rows.count()
  if (!count) throw new Error('Created application is missing from the student list')
  const rowText = await rows.first().innerText()
  if (!rowText.includes('Approved')) throw new Error(`Application was not approved: ${rowText}`)
  console.log('Student sees the application as approved.')
  await context.close()
}

await browser.close()

if (errors.length) {
  console.error('Browser errors:')
  errors.forEach((error) => console.error(`- ${error}`))
  process.exitCode = 1
} else {
  console.log('E2E workflow completed without browser errors.')
}

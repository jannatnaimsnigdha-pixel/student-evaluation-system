import { chromium } from 'playwright-core'
import path from 'node:path'

const BASE = 'http://127.0.0.1:5173'
const EDGE = process.env.EDGE_PATH || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
const FILE = path.resolve(process.cwd(), '..', 'sample-data', 'supporting-document.png')

const browser = await chromium.launch({ executablePath: EDGE, headless: true })
const context = await browser.newContext({ viewport: { width: 1440, height: 1000 } })
const page = await context.newPage()
const errors = []
page.on('pageerror', (error) => errors.push(error.message))
page.on('console', (message) => {
  if (message.type() === 'error') errors.push(message.text())
})

await page.goto(`${BASE}/#/login`)
await page.getByPlaceholder('Enter your username').fill('student3')
await page.getByPlaceholder('Enter your password').fill('Password@123')
await page.getByRole('button', { name: /Sign in/ }).click()
await page.getByRole('heading', { name: 'Dashboard' }).waitFor({ timeout: 15000 })
await page.goto(`${BASE}/#/student/applications`)
await page.waitForTimeout(1300)

const row = page.locator('.el-table__row', { hasText: 'Community Clean-up' }).first()
await row.waitFor({ timeout: 8000 })
await row.getByRole('button', { name: /Edit & resubmit/ }).click()
await page.getByRole('heading', { name: 'Edit and resubmit application' }).waitFor({ timeout: 8000 })
await page.getByPlaceholder('Describe the activity and your contribution').fill(
  'Participated in the community park clean-up and attached the updated service-hours certificate.'
)
await page.locator('input[type="file"]').setInputFiles(FILE)
await page.waitForTimeout(500)
await page.getByRole('button', { name: 'Resubmit application' }).click()
await page.locator('.el-message--success').first().waitFor({ timeout: 8000 })
await page.waitForTimeout(1200)

const updatedText = await page.locator('.el-table__row', { hasText: 'Community Clean-up' }).first().innerText()
if (!updatedText.includes('Pending first-tier review')) {
  throw new Error(`Unexpected status after resubmission: ${updatedText}`)
}
console.log('Returned application was edited with an additional attachment and resubmitted to first-tier review.')
await page.screenshot({ path: path.resolve(process.cwd(), '..', 'docs', 'screenshots', 'student-returned-resubmitted.png') })
await context.close()
await browser.close()

if (errors.length) {
  console.error('Browser errors:')
  errors.forEach((error) => console.error(`- ${error}`))
  process.exitCode = 1
} else {
  console.log('Returned-application browser flow completed without errors.')
}

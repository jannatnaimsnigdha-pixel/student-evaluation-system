import { chromium } from 'playwright-core'
import fs from 'node:fs'
import path from 'node:path'

const EDGE = process.env.EDGE_PATH || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
const DIAGRAMS = path.resolve(process.cwd(), '..', 'docs', 'diagrams')
const LOCAL_MERMAID = path.resolve(process.cwd(), '..', '..', '.tools', 'mermaid.min.js')
const MERMAID_JS = process.env.MERMAID_JS_PATH || LOCAL_MERMAID
const MERMAID_CDN = 'https://cdn.jsdelivr.net/npm/mermaid@11/dist/mermaid.min.js'

const sources = [
  { input: 'er-diagram.mmd', output: 'er-diagram.png', width: 1700, height: 1400 },
  { input: 'er-diagram-core.mmd', output: 'er-diagram-core.png', width: 1300, height: 1100 },
  { input: 'er-diagram-report.mmd', output: 'er-diagram-report.png', width: 1300, height: 1100 },
  { input: 'application-state.mmd', output: 'application-state.png', width: 1300, height: 900 },
  { input: 'architecture.mmd', output: 'architecture.png', width: 1500, height: 900 },
  { input: 'architecture-report.mmd', output: 'architecture-report.png', width: 1600, height: 800 }
]

const browser = await chromium.launch({ executablePath: EDGE, headless: true })
for (const source of sources) {
  const code = fs.readFileSync(path.join(DIAGRAMS, source.input), 'utf8')
  const page = await browser.newPage({ viewport: { width: source.width, height: source.height }, deviceScaleFactor: 2 })
  await page.setContent(`<!doctype html>
    <html>
      <head>
        <meta charset="utf-8" />
        <style>
          body { margin: 0; padding: 26px; background: #ffffff; font-family: Arial, sans-serif; }
          #container { display: inline-block; width: max-content; background: #ffffff; }
          #container svg { max-width: none !important; width: auto !important; height: auto !important; }
        </style>
      </head>
      <body><div id="container"></div></body>
    </html>`)
  if (fs.existsSync(MERMAID_JS)) {
    await page.addScriptTag({ path: MERMAID_JS })
  } else {
    await page.addScriptTag({ url: MERMAID_CDN })
  }
  await page.waitForFunction(() => Boolean(window.mermaid), null, { timeout: 30000 })
  await page.evaluate(async (diagramCode) => {
    window.mermaid.initialize({
      startOnLoad: false,
      securityLevel: 'loose',
      theme: 'base',
      fontFamily: 'Arial',
      er: { useMaxWidth: false, diagramPadding: 24 },
      state: { useMaxWidth: false, nodeSpacing: 36, rankSpacing: 52 },
      flowchart: { useMaxWidth: false, htmlLabels: true, curve: 'basis' },
      themeVariables: {
        primaryColor: '#f7fafd',
        primaryBorderColor: '#3c5c7a',
        primaryTextColor: '#18324a',
        lineColor: '#6e869d',
        textColor: '#18324a',
        fontSize: '14px'
      }
    })
    const result = await window.mermaid.render('rendered-diagram', diagramCode)
    document.getElementById('container').innerHTML = result.svg
  }, code)
  await page.locator('#container svg').waitFor({ timeout: 30000 })
  await page.waitForTimeout(500)
  await page.locator('#container').screenshot({ path: path.join(DIAGRAMS, source.output) })
  console.log(`Rendered ${source.output}`)
  await page.close()
}
await browser.close()

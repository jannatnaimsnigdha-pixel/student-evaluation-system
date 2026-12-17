"""Build the CampusEval DOCX project report with python-docx."""
import sys
from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_ALIGN_VERTICAL, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_TAB_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

sys.stdout.reconfigure(encoding="utf-8")

ROOT = Path(__file__).resolve().parents[1]
DOCS = ROOT / "docs"
DIAGRAMS = DOCS / "diagrams"
SHOTS = DOCS / "screenshots"
OUT = DOCS / "report" / "CampusEval_Project_Report.docx"

NAVY = RGBColor(0x17, 0x32, 0x4D)
BLUE = RGBColor(0x2E, 0x5F, 0x8A)
GOLD = RGBColor(0xB0, 0x8D, 0x57)
GRAY = RGBColor(0x6D, 0x7C, 0x8C)
TEXT = RGBColor(0x26, 0x37, 0x47)
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
FONT = "Calibri"
WORKING_DRAFT = True
STUDENT = "Jannatnaim Snigdha"
GITHUB = "jannatnaimsnigdha-pixel"
REPO = "student-evaluation-system"

doc = Document()

# ---------------------------------------------------------------------------
# Base styles, page setup and cover
# ---------------------------------------------------------------------------
cover = doc.sections[0]
cover.page_width = Cm(21)
cover.page_height = Cm(29.7)
cover.top_margin = Cm(1.4)
cover.bottom_margin = Cm(1.5)
cover.left_margin = Cm(1.4)
cover.right_margin = Cm(1.4)

styles = doc.styles
normal = styles["Normal"]
normal.font.name = FONT
normal.font.size = Pt(10.5)
normal.font.color.rgb = TEXT
normal.paragraph_format.space_after = Pt(4)
normal.paragraph_format.line_spacing = 1.12

for style_name, size, color, before, after in [
    ("Heading 1", 18, NAVY, 6, 10),
    ("Heading 2", 13, BLUE, 11, 5),
    ("Heading 3", 11, NAVY, 8, 3),
]:
    style = styles[style_name]
    style.font.name = FONT
    style.font.size = Pt(size)
    style.font.bold = True
    style.font.color.rgb = color
    style.paragraph_format.space_before = Pt(before)
    style.paragraph_format.space_after = Pt(after)
    style.paragraph_format.keep_with_next = True

caption_style = styles["Caption"]
caption_style.font.name = FONT
caption_style.font.size = Pt(8.5)
caption_style.font.italic = True
caption_style.font.color.rgb = GRAY
caption_style.paragraph_format.space_before = Pt(3)
caption_style.paragraph_format.space_after = Pt(8)
caption_style.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER

for list_name in ["List Bullet", "List Number"]:
    s = styles[list_name]
    s.font.name = FONT
    s.font.size = Pt(10.5)
    s.font.color.rgb = TEXT
    s.paragraph_format.space_after = Pt(2)


def shade(cell, color):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), color)
    shd.set(qn("w:val"), "clear")


def set_table_borders(table, color="D9E2EC", size="4", none=False):
    tbl_pr = table._tbl.tblPr
    old = tbl_pr.find(qn("w:tblBorders"))
    if old is not None:
        tbl_pr.remove(old)
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement(f"w:{edge}")
        if none:
            el.set(qn("w:val"), "nil")
        else:
            el.set(qn("w:val"), "single")
            el.set(qn("w:sz"), size)
            el.set(qn("w:space"), "0")
            el.set(qn("w:color"), color)
        borders.append(el)
    tbl_pr.append(borders)


def set_cell_margins(table, top=70, start=90, bottom=70, end=90):
    tbl_pr = table._tbl.tblPr
    old = tbl_pr.find(qn("w:tblCellMar"))
    if old is not None:
        tbl_pr.remove(old)
    margins = OxmlElement("w:tblCellMar")
    for key, value in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        el = OxmlElement(f"w:{key}")
        el.set(qn("w:w"), str(value))
        el.set(qn("w:type"), "dxa")
        margins.append(el)
    tbl_pr.append(margins)


def set_repeat_header(row):
    tr_pr = row._tr.get_or_add_trPr()
    header = OxmlElement("w:tblHeader")
    header.set(qn("w:val"), "true")
    tr_pr.append(header)


def set_row_cant_split(row):
    tr_pr = row._tr.get_or_add_trPr()
    el = OxmlElement("w:cantSplit")
    el.set(qn("w:val"), "true")
    tr_pr.append(el)


def fmt_cell(cell, text, bold=False, color=TEXT, size=8.5, align=WD_ALIGN_PARAGRAPH.LEFT):
    cell.text = ""
    p = cell.paragraphs[0]
    p.alignment = align
    p.paragraph_format.space_after = Pt(1)
    p.paragraph_format.space_before = Pt(1)
    p.paragraph_format.line_spacing = 1.02
    run = p.add_run(str(text))
    run.font.name = FONT
    run.font.size = Pt(size)
    run.font.color.rgb = color
    run.font.bold = bold
    cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER


def add_table(headers, rows, widths=None, header_fill="17324D", alt_fill="F7FAFD", font_size=8.5,
              first_col_bold=False):
    table = doc.add_table(rows=1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    set_table_borders(table)
    set_cell_margins(table)
    for i, header in enumerate(headers):
        cell = table.rows[0].cells[i]
        shade(cell, header_fill)
        fmt_cell(cell, header, bold=True, color=WHITE, size=font_size)
        if widths:
            cell.width = Cm(widths[i])
    set_repeat_header(table.rows[0])
    set_row_cant_split(table.rows[0])
    for row_index, row_data in enumerate(rows, start=1):
        row = table.add_row()
        set_row_cant_split(row)
        for i, value in enumerate(row_data):
            cell = row.cells[i]
            if row_index % 2 == 0:
                shade(cell, alt_fill)
            fmt_cell(cell, value, size=font_size, bold=(first_col_bold and i == 0))
            if widths:
                cell.width = Cm(widths[i])
    spacer = doc.add_paragraph()
    spacer.paragraph_format.space_after = Pt(4)
    spacer.paragraph_format.line_spacing = 0.5
    return table


def add_caption(text):
    doc.add_paragraph(text, style="Caption")


def add_picture(path, width_cm, caption):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.keep_with_next = True
    p.add_run().add_picture(str(path), width=Cm(width_cm))
    add_caption(caption)


def add_closing_picture_group(items, width_cm=8.0):
    table = doc.add_table(rows=1, cols=len(items))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    set_table_borders(table, none=True)
    for i, (path, caption) in enumerate(items):
        cell = table.rows[0].cells[i]
        cell.width = Cm(width_cm)
        cell.text = ""
        p = cell.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.add_run().add_picture(str(path), width=Cm(width_cm - 0.35))
        cp = cell.add_paragraph(caption, style="Caption")
        cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
        cp.paragraph_format.space_before = Pt(2)
        cp.paragraph_format.space_after = Pt(4)
        cp.paragraph_format.line_spacing = 0.9
    doc.add_paragraph().paragraph_format.space_after = Pt(4)


def add_callout(title, text, fill="EEF4FA", border="2E5F8A"):
    table = doc.add_table(rows=1, cols=1)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    set_cell_margins(table, top=110, start=150, bottom=110, end=150)
    cell = table.rows[0].cells[0]
    cell.width = Cm(17.0)
    shade(cell, fill)
    tc_pr = cell._tc.get_or_add_tcPr()
    borders = OxmlElement("w:tcBorders")
    for edge in ("top", "left", "bottom", "right"):
        el = OxmlElement(f"w:{edge}")
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), "16" if edge == "left" else "4")
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), border if edge == "left" else "D9E2EC")
        borders.append(el)
    tc_pr.append(borders)
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(2)
    run = p.add_run(title)
    run.bold = True
    run.font.name = FONT
    run.font.size = Pt(10)
    run.font.color.rgb = NAVY
    p2 = cell.add_paragraph()
    p2.paragraph_format.space_after = Pt(0)
    r2 = p2.add_run(text)
    r2.font.name = FONT
    r2.font.size = Pt(9.5)
    r2.font.color.rgb = TEXT
    doc.add_paragraph().paragraph_format.space_after = Pt(4)


def body(text, lead=None, italic=False, size=None, space_after=4):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(space_after)
    if lead:
        r = p.add_run(lead)
        r.bold = True
        r.font.name = FONT
    r = p.add_run(text)
    r.italic = italic
    r.font.name = FONT
    if size:
        r.font.size = Pt(size)
    return p


def bullet(text, level=0):
    p = doc.add_paragraph(style="List Bullet")
    if level:
        p.paragraph_format.left_indent = Cm(0.63 + 0.62 * level)
    p.add_run(text)
    return p


def numbered(text):
    p = doc.add_paragraph(style="List Number")
    p.add_run(text)
    return p


def h1(text, page_break=False):
    p = doc.add_paragraph(text, style="Heading 1")
    p.paragraph_format.page_break_before = page_break
    p_pr = p._p.get_or_add_pPr()
    borders = OxmlElement("w:pBdr")
    bottom = OxmlElement("w:bottom")
    bottom.set(qn("w:val"), "single")
    bottom.set(qn("w:sz"), "8")
    bottom.set(qn("w:space"), "4")
    bottom.set(qn("w:color"), "D7AA52")
    borders.append(bottom)
    p_pr.append(borders)
    return p


def h2(text):
    return doc.add_paragraph(text, style="Heading 2")


def h3(text):
    return doc.add_paragraph(text, style="Heading 3")


def add_field(paragraph, instruction):
    run = paragraph.add_run()
    fld_begin = OxmlElement("w:fldChar")
    fld_begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = f" {instruction} "
    fld_sep = OxmlElement("w:fldChar")
    fld_sep.set(qn("w:fldCharType"), "separate")
    fld_text = OxmlElement("w:t")
    fld_text.text = "1"
    fld_end = OxmlElement("w:fldChar")
    fld_end.set(qn("w:fldCharType"), "end")
    run._r.append(fld_begin)
    run._r.append(instr)
    run._r.append(fld_sep)
    run._r.append(fld_text)
    run._r.append(fld_end)


def set_paragraph_bottom_border(paragraph, color="D9E2EC", size="6"):
    p_pr = paragraph._p.get_or_add_pPr()
    p_bdr = p_pr.find(qn("w:pBdr"))
    if p_bdr is None:
        p_bdr = OxmlElement("w:pBdr")
        p_pr.append(p_bdr)
    bottom = OxmlElement("w:bottom")
    bottom.set(qn("w:val"), "single")
    bottom.set(qn("w:sz"), size)
    bottom.set(qn("w:space"), "2")
    bottom.set(qn("w:color"), color)
    p_bdr.append(bottom)


# Cover page
p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.add_run().add_picture(str(OUT.parent / "assets" / "cover-banner.png"), width=Cm(17.8))

p = doc.add_paragraph()
p.paragraph_format.space_before = Pt(28)
p.paragraph_format.space_after = Pt(8)
r = p.add_run("INDIVIDUAL 10-DAY PROJECT  ·  TOPIC 6")
r.font.name = FONT
r.font.size = Pt(9)
r.font.bold = True
r.font.color.rgb = GOLD

p = doc.add_paragraph()
p.paragraph_format.space_after = Pt(4)
r = p.add_run("Project Documentation")
r.font.name = FONT
r.font.size = Pt(28)
r.font.bold = True
r.font.color.rgb = NAVY

p = doc.add_paragraph()
p.paragraph_format.space_after = Pt(12)
r = p.add_run("& Final Report")
r.font.name = FONT
r.font.size = Pt(28)
r.font.bold = True
r.font.color.rgb = NAVY

p = doc.add_paragraph()
p.paragraph_format.space_after = Pt(2)
r = p.add_run("Student Comprehensive Evaluation")
r.font.name = FONT
r.font.size = Pt(14)
r.font.color.rgb = BLUE
p = doc.add_paragraph()
p.paragraph_format.space_after = Pt(18)
r = p.add_run("& Conduct Credit Management System")
r.font.name = FONT
r.font.size = Pt(14)
r.font.color.rgb = BLUE

p = doc.add_paragraph()
set_paragraph_bottom_border(p, "D7AA52", "12")
p.paragraph_format.space_after = Pt(18)

meta = doc.add_table(rows=0, cols=2)
meta.alignment = WD_TABLE_ALIGNMENT.LEFT
meta.autofit = False
set_table_borders(meta, none=True)
metadata = [
    ("Student", STUDENT),
    ("GitHub", f"github.com/{GITHUB}"),
    ("Course", "Software Project Training"),
    ("Topic", "Topic 6 — Student Comprehensive Evaluation & Conduct Credit Management System"),
    ("Technology", "Spring Boot 4 · Vue 3 · Element Plus · MySQL 8"),
    ("Status", "Working Draft — Day 5 baseline" if WORKING_DRAFT else "Final Submission"),
    ("Date", "December 2026"),
]
for label, value in metadata:
    row = meta.add_row()
    row.cells[0].width = Cm(3.0)
    row.cells[1].width = Cm(12.0)
    fmt_cell(row.cells[0], label.upper(), bold=True, color=GRAY, size=8)
    fmt_cell(row.cells[1], value, color=TEXT, size=9.5)

if WORKING_DRAFT:
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(45)
    r = p.add_run("This is the Day 5 working draft. Sections 9 and 10 are reserved for the "
                  "instructor's Day 6 change request and the Day 8 peer-testing outcomes; "
                  "they will be completed before final submission.")
    r.italic = True
    r.font.name = FONT
    r.font.size = Pt(8.5)
    r.font.color.rgb = GRAY

# Body section
body_section = doc.add_section(WD_SECTION.NEW_PAGE)
body_section.page_width = Cm(21)
body_section.page_height = Cm(29.7)
body_section.top_margin = Cm(2.2)
body_section.bottom_margin = Cm(1.9)
body_section.left_margin = Cm(1.9)
body_section.right_margin = Cm(1.9)
body_section.header_distance = Cm(1.0)
body_section.footer_distance = Cm(1.0)

header = body_section.header
header.is_linked_to_previous = False
hp = header.paragraphs[0]
hp.paragraph_format.tab_stops.add_tab_stop(Cm(17.0), WD_TAB_ALIGNMENT.RIGHT)
hr = hp.add_run("CampusEval  ·  Individual Project Report")
hr.font.name = FONT
hr.font.size = Pt(8)
hr.font.color.rgb = GRAY
hr = hp.add_run("\tSoftware Project Training  ·  December 2026")
hr.font.name = FONT
hr.font.size = Pt(8)
hr.font.color.rgb = GRAY
set_paragraph_bottom_border(hp, "D9E2EC", "4")

footer = body_section.footer
footer.is_linked_to_previous = False
fp = footer.paragraphs[0]
fp.paragraph_format.tab_stops.add_tab_stop(Cm(17.0), WD_TAB_ALIGNMENT.RIGHT)
fr = fp.add_run("Topic 6  ·  Student Comprehensive Evaluation & Conduct Credit Management System")
fr.font.name = FONT
fr.font.size = Pt(7.5)
fr.font.color.rgb = GRAY
fr = fp.add_run("\tPage ")
fr.font.name = FONT
fr.font.size = Pt(7.5)
fr.font.color.rgb = GRAY
add_field(fp, "PAGE")
fr = fp.add_run(" of ")
fr.font.name = FONT
fr.font.size = Pt(7.5)
fr.font.color.rgb = GRAY
add_field(fp, "NUMPAGES")

# ---------------------------------------------------------------------------
# 1. Executive summary
# ---------------------------------------------------------------------------
h1("1. Executive Summary")
body("CampusEval is a role-based web application for the Student Comprehensive Evaluation and "
     "Conduct Credit Management System. It covers the complete evaluation lifecycle: base academic "
     "scores, bonus-point applications with supporting files, a two-tier review workflow, "
     "disciplinary deductions, automatic total calculation, class and major rankings, dashboard "
     "statistics and Excel exports.")
body("The system was built as an individual 10-day project using Spring Boot 4, Spring Security, "
     "Spring Data JPA, MySQL 8, Vue 3, Element Plus, ECharts, Apache POI and Playwright Core. The "
     "repository follows a layered backend design and a role-aware single-page frontend. The data "
     "model, state machine, scoring formula and API are documented alongside the implementation.")

add_table(
    ["Item", "Summary"],
    [
        ["Topic", "Topic 6 — Student Comprehensive Evaluation & Conduct Credit Management System"],
        ["Roles", "Student, Class Representative, Advisor / Instructor, Administrator"],
        ["Backend", "Java 17, Spring Boot 4.0.10, Spring Security 7, Spring Data JPA, MySQL 8"],
        ["Frontend", "Vue 3, Vue Router 5, Vite 8, Element Plus, ECharts"],
        ["Data", "10 relational tables; database/init.sql; deterministic demo seed"],
        ["Verification", "9 backend integration tests; browser smoke, end-to-end and returned-flow checks"],
        ["Repository", f"github.com/{GITHUB}/{REPO}"],
    ],
    widths=[3.2, 13.8],
    first_col_bold=True,
)
add_caption("Table 1 — Project at a glance.")

h2("Key outcomes at the Day 5 baseline")
bullet("Complete owner, first-tier, second-tier and administration workflows.")
bullet("Two-layer protection: controller role gates plus service-level ownership/class scope checks.")
bullet("Application state machine with comment rules, duplicate-submission blocking, row locks and optimistic locking.")
bullet("Base score, approved bonus and deduction totals with competition ranking (1, 1, 3, …).")
bullet("Class ranking and individual evaluation workbooks generated with Apache POI.")
bullet("Security-tested uploads, scope-checked downloads, review-history audit trail and role-scoped dashboard statistics.")
bullet("Reproducible setup through database/init.sql, Maven wrapper, npm lock file, README and sample accounts.")
add_callout(
    "Current status",
    "Day 5 baseline is complete: the application runs end to end on MySQL, backend tests pass, and browser "
    "smoke and end-to-end scripts complete without console errors. The Day 6 change request and Day 8 "
    "peer-testing outcomes remain to be completed and will be recorded in Sections 9 and 10."
)

# ---------------------------------------------------------------------------
# 2. Introduction
# ---------------------------------------------------------------------------
h1("2. Introduction", page_break=True)
h2("2.1 Context")
body("University comprehensive evaluation combines a base academic score with conduct-credit bonus "
     "and deduction rules. Manual spreadsheets make it difficult to prove who submitted what, who "
     "approved it, which points were finally accepted and why the ranking changed. CampusEval "
     "replaces that manual trail with an auditable, role-controlled workflow.")
h2("2.2 Objectives")
for item in [
    "Model the four roles defined by Topic 6 and enforce data isolation between students, classes, advisors and administrators.",
    "Support configurable bonus and deduction categories with default and maximum points.",
    "Allow students to submit evidence-backed bonus applications and receive a clear review outcome.",
    "Implement a two-tier review workflow with comments and batch review at the second tier.",
    "Calculate totals and rankings automatically from approved claims, base scores and deductions.",
    "Make the result explainable through itemised breakdowns, audit history and Excel exports.",
    "Deliver a reproducible, tested and defence-ready project with a genuine Git history.",
]:
    bullet(item)
h2("2.3 Scope and assumptions")
body("The scope is the current evaluation cycle. Students belong to one class and one major; a class "
     "has one active class representative; advisories are many-to-many between advisors and classes. "
     "Each account has one role. Class representatives are not treated as evaluated students in this "
     "version, which avoids self-review and keeps the four-role model explicit. The implementation "
     "uses the additive score formula rather than weighted categories. Academic-term switching, "
     "notifications and external student-system integration are outside the current scope.")
h2("2.4 Development approach")
body("Work was organised in vertical slices: requirements and data model first, then authentication "
     "and organisation, then the application/review workflow, then scoring, ranking and exports, and "
     "finally the user interface, browser checks and documentation. Each slice was verified through "
     "compilation, automated tests, API checks or a browser flow before being committed. AI assistance "
     "was used throughout and is recorded in Section 7 and in docs/ai-usage-log.md.")

# ---------------------------------------------------------------------------
# 3. Requirements
# ---------------------------------------------------------------------------
h1("3. Requirements", page_break=True)
h2("3.1 Actors and scope")
add_table(
    ["Actor", "Responsibility", "Data scope"],
    [
        ["Student", "Submit and track bonus applications; inspect own evaluation", "Own records only"],
        ["Class Representative", "First-tier approval, rejection or return", "One class"],
        ["Advisor / Instructor", "Second-tier review, final points, batch review, scores and deductions", "Assigned classes"],
        ["Administrator", "Maintain organisation, users, categories and oversight data", "Whole system"],
    ],
    widths=[3.6, 8.2, 5.2],
    first_col_bold=True,
)
add_caption("Table 2 — Actors and data scope.")

h2("3.2 Functional requirements")
add_table(
    ["Area", "Requirement summary"],
    [
        ["Authentication", "Login with username/password; BCrypt storage; disabled accounts rejected; signed JWT with expiry; password change."],
        ["Organisation and users", "Maintain majors, classes, users and role assignments; one active representative per class; protect the last active administrator."],
        ["Evaluation rules", "Maintain bonus/deduction categories with type, default points, maximum points, active state and ordering; default must not exceed maximum."],
        ["Student applications", "Create with category, title, description, requested points and 1–3 valid files; track status; edit/resubmit only when returned; remove files while returned."],
        ["First-tier review", "Class representative approves, rejects or returns own-class applications; reject/return require comments; full history is recorded."],
        ["Second-tier review", "Advisor confirms final points, rejects or returns; batch approve/reject/return is supported and validated all-or-nothing."],
        ["Scores and deductions", "Advisor/admin enters base score and deduction records; only assigned classes for advisors; 0–100 base range."],
        ["Totals and ranking", "Automatic total = base + approved bonus − deductions; class and major rankings; equal totals share a competition rank."],
        ["Exports", "Class ranking sheet and individual report as .xlsx; access checked before generation."],
        ["Statistics", "Role-scoped dashboard counts, status distribution and class averages."],
        ["Audit trail", "Every submit, resubmit, approve, reject and return action recorded with reviewer, comment and time."],
        ["Seed data", "Fresh database receives deterministic accounts, classes, rules, scores and applications in every status."],
    ],
    widths=[3.5, 13.5],
    first_col_bold=True,
)
add_caption("Table 3 — Functional requirements by area. The full ID-indexed list is in docs/requirements.md.")

h2("3.3 Business rules")
add_table(
    ["Rule", "Specification"],
    [
        ["Total score", "base score + sum(approved final points) − sum(deduction points)"],
        ["Base score", "0.00 to 100.00"],
        ["Bonus application", "0 < requested points ≤ category maximum"],
        ["Second-tier approval", "0 < final points ≤ category maximum; final points may differ from requested points"],
        ["Rank ties", "Equal totals receive the same rank; next rank skips (1, 1, 3)"],
        ["Attachments", "1–3 files; PDF/PNG/JPG/JPEG; maximum 5 MB each; magic-byte validation"],
        ["Duplicate submission", "An active application with the same student, category and title is blocked"],
        ["Review comment", "Required for first-tier reject/return and second-tier reject/return"],
        ["Category type", "Cannot change while referenced by applications or deductions"],
        ["Role changes", "A student with evaluation data cannot be changed to another role"],
    ],
    widths=[4.4, 12.6],
    first_col_bold=True,
)
add_caption("Table 4 — Core business rules.")

h2("3.4 Permission matrix")
add_table(
    ["Capability", "Student", "Class rep", "Advisor", "Admin"],
    [
        ["Own application create / edit returned", "Yes", "—", "—", "—"],
        ["View application", "Own", "Own class", "Assigned classes", "All"],
        ["First-tier decision", "—", "Own class", "—", "—"],
        ["Second-tier / batch decision", "—", "—", "Assigned classes", "—"],
        ["Base score / deductions", "—", "—", "Assigned classes", "All"],
        ["Class ranking / class export", "—", "—", "Assigned classes", "All"],
        ["Major ranking", "—", "—", "—", "Yes"],
        ["Own evaluation / report export", "Yes", "—", "Assigned classes", "All"],
        ["Manage organisation and rules", "—", "—", "—", "Yes"],
    ],
    widths=[6.1, 2.6, 2.7, 3.0, 2.6],
    first_col_bold=True,
)
add_caption("Table 5 — Role-based data access. A dash means the capability is not available for that role.")

h2("3.5 Non-functional requirements")
add_table(
    ["Area", "Requirement"],
    [
        ["Security", "JWT authentication, BCrypt, method security, service-level scope checks, upload validation, no dynamic SQL."],
        ["Reliability", "Transactional workflow actions, pessimistic row locks, optimistic version checks, consistent error responses."],
        ["Usability", "Role-specific navigation, clear status tags, review history, itemised breakdowns, responsive layout."],
        ["Reproducibility", "MySQL init script, Maven wrapper, npm lock file, README, sample accounts and deterministic seed."],
        ["Maintainability", "Layered backend, DTOs, central exception handling, reusable Vue components and diagram sources."],
        ["Testability", "H2 integration profile independent of MySQL; browser smoke and end-to-end scripts."],
    ],
    widths=[3.2, 13.8],
    first_col_bold=True,
)
add_caption("Table 6 — Non-functional requirements.")

h2("3.6 Important edge cases")
for item in [
    "Cross-class or cross-student access is rejected at the service layer even when a user guesses another ID.",
    "A stale review action returns 409 Conflict; two reviewers cannot both approve the same pending application.",
    "Second-tier approval is limited by the category maximum; the advisor can award fewer points than requested.",
    "Uploads are rejected when the extension and magic bytes do not agree.",
    "Students without a base score appear with a zero base score rather than disappearing from rankings.",
    "Deleting referenced majors, classes or categories is blocked to preserve historical data.",
]:
    bullet(item)

# ---------------------------------------------------------------------------
# 4. System design
# ---------------------------------------------------------------------------
h1("4. System Design", page_break=True)
h2("4.1 Architecture")
add_picture(DIAGRAMS / "architecture-report.png", 16.4,
            "Figure 1 — Browser, Spring Boot API and persistence components.")
body("The Vue single-page application communicates with a stateless REST API. Spring Security "
     "validates the bearer token on every request; controllers then apply role gates and delegate "
     "business rules to services. Services access MySQL through Spring Data JPA, store attachments "
     "in a local upload directory and generate Excel files with Apache POI.")

h2("4.2 Technology choices")
add_table(
    ["Choice", "Reason"],
    [
        ["Spring Boot 4 / Java 17", "Recommended Spring stack for the topic; current stable framework and security support."],
        ["JWT, stateless API", "Clean separation between Vue development server and REST backend."],
        ["JPA + MySQL", "Relational modelling, transactions and explicit SQL schema for reproducible setup."],
        ["H2 test profile", "Tests run without requiring a local MySQL service."],
        ["Pessimistic lock + @Version", "Prevents double review and stale entity overwrite."],
        ["Apache POI", "Server-side .xlsx generation with formatting."],
        ["Vue 3 + Element Plus", "Component-based interface with tables, forms, dialogs and tags."],
        ["Hash routing", "Static production bundle can be hosted without server-side SPA fallback."],
    ],
    widths=[4.6, 12.4],
    first_col_bold=True,
)
add_caption("Table 7 — Technology decisions.")

h2("4.3 Data model")
add_picture(DIAGRAMS / "er-diagram-report.png", 14.3,
            "Figure 2 — Core entity-relationship model (representative columns). The complete field list is in database/init.sql.")
body("The model contains ten tables. majors and school_classes describe the organisation. users stores all "
     "four roles and links students/representatives to a class. advisor_classes implements the many-to-many "
     "advisor assignment. evaluation_categories defines bonus and deduction rules. bonus_applications is the "
     "workflow centre, with application_attachments and review_history as child records. base_scores stores "
     "one base score per student, while deduction_records stores disciplinary entries.")
add_table(
    ["Table", "Purpose", "Key constraints"],
    [
        ["majors", "Academic majors", "Unique code and name"],
        ["school_classes", "Classes within a major", "Unique code; unique (major_id, name)"],
        ["users", "All role accounts", "Unique username and student_no; optional class_id"],
        ["advisor_classes", "Advisor-to-class assignment", "Composite key (user_id, class_id)"],
        ["evaluation_categories", "Bonus/deduction rules", "Unique name; type check"],
        ["bonus_applications", "Application and state", "Status check; version column"],
        ["application_attachments", "Files for an application", "FK to application"],
        ["review_history", "Audit trail", "Action check; reviewer FK"],
        ["base_scores", "Base academic score", "One score per student"],
        ["deduction_records", "Deduction entries", "FK to student and category"],
    ],
    widths=[5.0, 7.0, 5.0],
    first_col_bold=True,
)
add_caption("Table 8 — Table purposes and key constraints.")

h2("4.4 Application workflow")
add_picture(DIAGRAMS / "application-state.png", 14.6,
            "Figure 3 — Bonus-application state transition workflow.")
add_table(
    ["Current state", "Action", "Actor", "New state", "Comment rule"],
    [
        ["—", "Submit", "Student", "PENDING_FIRST", "At least one attachment required"],
        ["PENDING_FIRST", "Approve", "Class representative", "PENDING_SECOND", "Optional"],
        ["PENDING_FIRST", "Reject", "Class representative", "REJECTED", "Required"],
        ["PENDING_FIRST", "Return", "Class representative", "RETURNED", "Required"],
        ["PENDING_SECOND", "Approve", "Advisor", "APPROVED", "Final points required"],
        ["PENDING_SECOND", "Reject", "Advisor", "REJECTED", "Required"],
        ["PENDING_SECOND", "Return", "Advisor", "RETURNED", "Required"],
        ["RETURNED", "Resubmit", "Student owner", "PENDING_FIRST", "Review fields reset"],
    ],
    widths=[3.2, 2.8, 4.2, 3.6, 3.2],
    first_col_bold=True,
)
add_caption("Table 9 — State transitions and review rules.")

h2("4.5 Score and ranking workflow")
add_picture(DIAGRAMS / "score-workflow.png", 8.2,
            "Figure 4 — Score calculation and ranking workflow.")
body("For each enabled student, the service loads the base score, sums final points of approved "
     "applications and subtracts all deduction records. It sorts by total descending and student number "
     "ascending, then assigns competition ranks. Base scores, bonuses and deductions are batch-loaded "
     "for a whole class or major so the ranking page does not run one query per student.")

h2("4.6 API and error contract")
add_table(
    ["Group", "Representative endpoints"],
    [
        ["Auth", "POST /api/auth/login; GET /api/auth/me; PUT /api/auth/password"],
        ["Applications", "GET /api/applications/my; POST /api/applications; GET/PUT /api/applications/{id}; DELETE .../attachments/{id}"],
        ["First tier", "GET /api/reviews/first; POST /api/reviews/{id}/first"],
        ["Second tier", "GET /api/reviews/second; POST /api/reviews/{id}/second; POST /api/reviews/batch/second"],
        ["Scores", "GET /api/scores/classes; GET /api/scores/students; GET /api/scores/my; PUT /api/scores/base/{id}; deduction CRUD"],
        ["Rankings", "GET /api/rankings/class/{id}; GET /api/rankings/major/{id}"],
        ["Exports", "GET /api/exports/classes/{id}; GET /api/exports/students/{id}"],
        ["Admin", "CRUD under /api/admin/majors, /api/admin/classes, /api/admin/users and /api/admin/categories"],
    ],
    widths=[3.2, 13.8],
    first_col_bold=True,
)
add_caption("Table 10 — Main endpoint groups.")
body("Business and validation failures return a consistent JSON body with timestamp, status, error, "
     "message and fieldErrors. Authorisation failures use 401 or 403; duplicate/stale data uses 409; "
     "invalid input uses 400; oversized uploads use 413.")

h2("4.7 Security design")
bullet("Passwords are BCrypt hashes; the JWT filter reloads the account and rejects disabled users.")
bullet("Every sensitive controller has @PreAuthorize; AccessScopeService checks the concrete class, student or ownership relationship.")
bullet("Creation and review transitions use row locks; @Version adds an optimistic check.")
bullet("Uploads are restricted by extension, magic bytes, size and count; download access is checked through the owning application.")
bullet("No request value is concatenated into SQL; all persistence uses JPA repositories.")
bullet("The default JWT secret and demo credentials are development-only and can be overridden through environment variables.")

h2("4.8 Frontend design")
body("The frontend has four role-specific navigation sets. The router blocks pages by role before "
     "rendering; the backend still validates every call. Shared components provide status tags, dialogs, "
     "attachment downloads and ECharts panels. The student application form keeps file handling manual "
     "so the user can review the selected files before submission. The review queue exposes both tiers "
     "through a shared component, with batch controls only for the advisor tier.")

# ---------------------------------------------------------------------------
# 5. Implementation
# ---------------------------------------------------------------------------
h1("5. Implementation", page_break=True)
h2("5.1 Backend structure")
body("The backend is organised into controller, service, repository, entity, dto, security, config and "
     "exception packages. Controllers are thin: they bind input and delegate to services. Services own "
     "the workflow, scope checks and calculations. Repositories are Spring Data interfaces; entities "
     "carry the relationship mapping and constraints.")
h2("5.2 Authentication and access control")
body("AuthService verifies the password, checks enabled state and issues a JWT. JwtAuthenticationFilter "
     "reads the bearer token, resolves the user and sets an authority of ROLE_<role>. AccessScopeService "
     "contains the resource-level rules: a student can only read self, a class representative can only "
     "act on their class, and an advisor can only act on classes in the advised set.")
h2("5.3 Review workflow and concurrency")
body("ApplicationService validates fields and attachments, writes application and attachment records, "
     "adds an initial review-history row and returns a detailed response. Creating or resubmitting "
     "locks the student row so concurrent duplicate titles cannot slip through. ReviewService locks the "
     "application row, checks the current state, applies the first- or second-tier transition, records "
     "the reviewer fields and appends a history action. Batch decisions validate every selected row "
     "before changing any of them.")
h2("5.4 Score, ranking and statistics")
body("ScoreService computes totals and builds rankings. Student details include the score equation, "
     "class/major rank, approved bonus items and deduction items. StatsService scopes the dashboard to "
     "the current role and returns status counts, class averages and totals. The admin dashboard also "
     "shows an ECharts doughnut and class-average bar chart.")
h2("5.5 Attachments and Excel exports")
body("FileStorageService checks extension and magic bytes, limits size and count, writes a random "
     "stored filename and protects the upload directory from traversal. ExportService produces a class "
     "ranking workbook and a three-sheet individual report using Apache POI. Both endpoints are checked "
     "before the workbook is generated and set a UTF-8 content-disposition filename.")
h2("5.6 User interface")
body("The UI uses a navy-and-gold visual system with a responsive sidebar, role-specific navigation, "
     "status tags, loading states and dialogs. Students see their own applications and evaluation; "
     "reviewers see queues with review history and attachments; administrators see organisation, rules, "
     "score and ranking pages.")
add_closing_picture_group([
    (SHOTS / "admin-dashboard.png", "Figure 5 — Administrator dashboard with workflow and class-average charts."),
    (SHOTS / "admin-rankings.png", "Figure 6 — Class ranking view with export action."),
])
add_closing_picture_group([
    (SHOTS / "advisor-second-review.png", "Figure 7 — Advisor second-tier queue with batch controls."),
    (SHOTS / "student-evaluation.png", "Figure 8 — Student itemised evaluation breakdown."),
])

# ---------------------------------------------------------------------------
# 6. Testing
# ---------------------------------------------------------------------------
h1("6. Testing and Verification", page_break=True)
h2("6.1 Approach")
body("Testing combines backend integration tests, API smoke checks, MySQL setup checks and real-browser "
     "flows. Backend tests use an H2 database in MySQL compatibility mode and do not modify the "
     "MySQL demo data. Browser tests run against the live MySQL-backed backend through Vite.")
h2("6.2 Automated backend tests")
body("The Maven test command runs nine tested cases as of the Day 5 baseline: one context test and eight "
     "behavioural integration tests. All passed.")
add_table(
    ["Test", "Behaviour checked", "Result"],
    [
        ["Context loads", "Spring context starts with the H2 test profile", "Pass"],
        ["Login", "Correct credentials return a JWT; wrong password returns 401", "Pass"],
        ["Score formula", "80 + 5 − 2 = 83 and class rank is returned", "Pass"],
        ["Competition rank", "Two equal totals both rank 1; next student ranks 3", "Pass"],
        ["Role scope", "Student/advisor blocked from admin, rankings and other students' scores", "Pass"],
        ["Review workflow", "Cross-class refusal, missing comment, valid approvals and duplicate decision 409", "Pass"],
        ["Batch approval", "Two pending-second applications are approved at requested points", "Pass"],
        ["Upload signature", "A .png containing non-image text is rejected", "Pass"],
        ["Base-score scope", "Assigned advisor can update; other-class advisor gets 403", "Pass"],
    ],
    widths=[4.2, 10.2, 2.6],
    first_col_bold=True,
)
add_caption("Table 11 — Backend integration tests. Command: mvnw test.")
h2("6.3 Browser and end-to-end checks")
body("Playwright Core drives Microsoft Edge against the running frontend. The smoke script signs in as "
     "all four roles and captures the main pages plus review and score dialogs with no console errors. "
     "The end-to-end script creates an application through the form with a real PNG, approves it at "
     "both tiers and confirms the student sees APPROVED. The returned-application script edits the "
     "seeded returned application, adds a valid file and confirms it returns to PENDING_FIRST.")
add_table(
    ["Check", "Evidence", "Result"],
    [
        ["UI smoke", "15 screenshots under docs/screenshots", "Pass"],
        ["End-to-end", "Student create → rep approve → advisor approve → student view", "Pass"],
        ["Returned flow", "Edit, add attachment and resubmit", "Pass"],
        ["Clean SQL setup", "database/init.sql on a dropped database, then backend start and seed", "Pass"],
        ["Excel exports", "Class and individual .xlsx opened with openpyxl", "Pass"],
        ["Attachment download", "Authorised class-rep download of seeded file", "Pass"],
    ],
    widths=[4.3, 10.2, 2.5],
    first_col_bold=True,
)
add_caption("Table 12 — Browser, data and export verification.")
h2("6.4 Remaining verification before Day 10")
body("The full manual regression list in docs/test-cases.md includes admin edge cases, batch reject/return "
     "comment validation, duplicate user names, attachment removal, and narrow-window UI checks. "
     "These are scheduled for Day 7 and Day 9 regression. The Day 8 peer-testing issues will be tracked "
     "on GitHub and recorded in Section 10.")

# ---------------------------------------------------------------------------
# 7. AI usage
# ---------------------------------------------------------------------------
h1("7. AI Usage Log", page_break=True)
body("AI assistance was used throughout the project under the course's AI policy. This section summarises "
     "the log kept in docs/ai-usage-log.md.")
h2("(a) Tools used")
body("The primary assistant was the DeepSeek Harness coding agent. Supporting non-AI tools included Git, "
     "GitHub CLI, Maven, MySQL, Node.js/npm, Microsoft Edge via Playwright Core, PlantUML and Mermaid. "
     "No other AI coding assistant was required for this repository.")
h2("(b) Modules that used AI assistance")
body("AI assistance contributed to requirements and design drafting, the Spring Boot backend, the Vue "
     "frontend, the demo-data initializer, database script, tests, browser scripts, README, diagrams and "
     "report drafts. Commit grouping and commit messages were also prepared with AI, but every commit "
     "was made on its actual working date and no timestamp was fabricated.")
h2("(c) Specific bugs or design flaws generated by AI")
for text in [
    "The generated Maven parent version initially used 4.0.10.RELEASE, which was not published; it was corrected to 4.0.10 after checking Maven Central.",
    "An obsolete spring.jackson.serialization.write-dates-as-timestamps property was incompatible with Jackson 3 and blocked startup; it was removed.",
    "A default in-memory Spring Security user was still being auto-configured; UserDetailsServiceAutoConfiguration was excluded after confirming the custom JWT flow.",
    "The demo seed helper had an ambiguous argument mapping. It was replaced with an explicit status/final-points/first-action/second-action signature and every call was rewritten.",
    "Review-history creation timestamps originally produced startup-time values in seed data; explicit event timestamps were introduced.",
    "AI-produced table widths caused the Rankings table to overflow at 1440 px; columns were resized after inspecting browser screenshots.",
    "The first state-transition design checked status but did not fully address concurrent reviewers; pessimistic row locking plus @Version was added, and a duplicate-decision test now expects 409.",
    "Role change and last-admin protections were added after reviewing data-integrity edge cases.",
]:
    bullet(text)
h2("(d) Verification and fixes")
body("Each fix was verified by at least one of: a clean Maven build, the nine backend integration tests, "
     "direct API calls with real JWTs, a MySQL schema validation with ddl-auto=validate, a clean "
     "database/init.sql run, Excel workbook inspection, or a browser screenshot/flow. The AI Usage Log "
     "also records the work still required: a line-by-line human review and rehearsal before defence.")
add_callout(
    "Code ownership",
    "Automated tests verify behaviour, but the final defence requires explaining the code. Before Day 10 "
    "the student must complete a module walkthrough and be able to perform a small live code change "
    "without AI assistance."
)

# ---------------------------------------------------------------------------
# 8. Process
# ---------------------------------------------------------------------------
h1("8. Process, Milestones and Git History", page_break=True)
h2("8.1 Course milestones")
add_table(
    ["Checkpoint", "Schedule", "Status at this draft"],
    [
        ["Design Review", "Day 2", "The project was started on Day 4; the design package is included here and in docs/."],
        ["MVP & Git Check", "Day 5", "Complete: working core workflow, commits and this baseline report."],
        ["Mid-Term Change Request", "Day 6", "Pending instructor announcement — reserved in Section 9."],
        ["Peer Testing", "Day 8", "Pending pairing and Git Issues session — reserved in Section 10."],
        ["Issue Fixes", "Day 9", "Planned after peer testing."],
        ["Final Defence", "Day 10", "Planned; defence guide prepared."],
    ],
    widths=[4.2, 2.7, 10.1],
    first_col_bold=True,
)
add_caption("Table 13 — Course milestone status.")
h2("8.2 Genuine Git history")
body("Commits at the Day 5 baseline were made on 18 December 2026. No commit was backdated. "
     "Each commit leaves a coherent, buildable slice.")
add_table(
    ["Commit", "Date", "Summary"],
    [
        ["10b944c", "18 Dec 2026", "Initialize Spring Boot backend project structure"],
        ["bd9c035", "18 Dec 2026", "Implement evaluation workflow backend with RBAC and demo data"],
        ["0e725c7", "18 Dec 2026", "Add role-based Vue frontend and UI smoke scripts"],
        ["756f183", "18 Dec 2026", "Add MySQL init script and integration tests"],
        ["4f26bd9", "18 Dec 2026", "Add requirements, design, plan, test cases and AI usage log"],
        ["4dc7605", "18 Dec 2026", "Add defence guide and returned-application browser test"],
    ],
    widths=[2.4, 3.2, 11.4],
    first_col_bold=True,
)
add_caption("Table 14 — Commit history up to the Day 5 baseline.")
h2("8.3 Remaining plan")
for text in [
    "Day 6: receive the change request, implement it across schema, backend, frontend, tests and docs, and add the evidence here.",
    "Day 7: hardening, manual regression and report/slide refinement.",
    "Day 8: peer-test a classmate's system and file 3–5 reproducible issues with screenshots.",
    "Day 9: fix and close peer-testing issues for this system, update the AI log and finalize the report.",
    "Day 10: rehearse the demo, be ready for edge cases and perform the live code walkthrough.",
]:
    bullet(text)
h2("8.4 Risks and mitigations")
add_table(
    ["Risk", "Mitigation"],
    [
        ["Change request touches unfamiliar areas", "Centralised schema, services and DTOs; do the change first, then polish."],
        ["Peer-testing partner unavailable", "Arrange pairing early; use Git Issues with written reproduction steps and screenshots."],
        ["Environment differences on the lab machine", "README + SQL + portable wrapper; tests run on H2; one-command local start helper."],
        ["Defence exposes shallow understanding", "Defence guide, module walkthrough and live-edge-case rehearsal."],
        ["Late changes/regressions", "Run backend tests and browser scripts before every significant commit."],
    ],
    widths=[5.1, 11.9],
    first_col_bold=True,
)
add_caption("Table 15 — Main delivery risks.")

# ---------------------------------------------------------------------------
# 9. Change request
# ---------------------------------------------------------------------------
h1("9. Mid-Term Change Request", page_break=True)
add_callout(
    "Reserved for the Day 6 announcement",
    "The instructor's 1–2 requirement changes will be recorded here verbatim, followed by the database, "
    "backend, frontend and test changes made in response. The final report must replace this placeholder "
    "with the implemented result and verification evidence."
)
body("The current architecture is ready for extension. The database schema is explicit in "
     "database/init.sql and Hibernate validates against it; API contracts are DTO-based; workflow "
     "decisions live in ReviewService; scoring and ranking live in ScoreService; and all pages consume "
     "the API through a small axios client. A change that adds a field, workflow state, rule or report "
     "can therefore be applied in a predictable sequence: schema → entity/repository → service → DTO and "
     "controller → Vue page → tests → SQL/docs → screenshots.")
for text in [
    "Capture the exact requirement and restate affected roles and workflows.",
    "Update the schema and seed data, with a migration note.",
    "Add or modify backend validation, state transitions and tests.",
    "Extend frontend forms, tables, guards and empty/error states.",
    "Re-run backend tests and browser flows; add a change-request test case.",
    "Record the commit and evidence in this section.",
]:
    numbered(text)

# ---------------------------------------------------------------------------
# 10. Peer testing
# ---------------------------------------------------------------------------
h1("10. Peer Testing and Issue Resolution", page_break=True)
add_callout(
    "Reserved for the Day 8 bug bash",
    "The classmate's system link, the 3–5 Git Issues filed, screenshots and the status of issues filed "
    "against this system will be recorded here after the Day 8 session and the Day 9 fixes."
)
body("The issue template will require environment, preconditions, steps to reproduce, expected result, "
     "actual result, screenshot and severity. Fixes against this system will be committed with the issue "
     "number in the message and re-verified before closing. The planned edge-case list includes "
     "unauthorised cross-class access, duplicate title submission, invalid upload content, missing "
     "comments, duplicate review decisions and second-tier points above the category maximum.")

# ---------------------------------------------------------------------------
# 11. Reproducibility
# ---------------------------------------------------------------------------
h1("11. Reproducibility and Deployment", page_break=True)
h2("11.1 Prerequisites")
body("Java 17, MySQL 8.0+ and Node.js 20+ with npm. The Maven wrapper is included, so no system Maven "
     "installation is required. The backend defaults to localhost MySQL port 3306; the frontend defaults "
     "to port 5173 and proxies /api to port 8080.")
h2("11.2 Database initialisation")
body("As a MySQL user that can create databases and users, run:")
code = doc.add_paragraph()
code.paragraph_format.left_indent = Cm(0.6)
r = code.add_run("mysql -u root -p < database/init.sql")
r.font.name = "Consolas"
r.font.size = Pt(9)
r.font.color.rgb = NAVY
body("The script creates the student_evaluation database, the eval_app user and all ten tables. The "
     "application validates the schema on startup (ddl-auto=validate) and seeds demo data only when the "
     "users table is empty.")
h2("11.3 Environment overrides")
add_table(
    ["Variable", "Default", "Purpose"],
    [
        ["DB_URL", "jdbc:mysql://localhost:3306/student_evaluation?...", "JDBC URL"],
        ["DB_USERNAME", "eval_app", "Database user"],
        ["DB_PASSWORD", "EvalApp@2026", "Database password"],
        ["JWT_SECRET", "development placeholder", "JWT signing secret; override in production"],
        ["JWT_EXPIRATION_MINUTES", "480", "Token lifetime"],
        ["UPLOAD_DIR", "uploads", "Attachment directory"],
        ["SEED_ENABLED", "true", "Enable or disable demo-data seeding"],
        ["SERVER_PORT", "8080", "Backend port"],
        ["CORS_ALLOWED_ORIGINS", "http://localhost:5173,...", "Allowed frontend origins"],
    ],
    widths=[5.0, 6.0, 6.0],
    first_col_bold=True,
)
add_caption("Table 16 — Main configuration overrides.")
h2("11.4 Run commands")
for cmd in [
    "Backend (from repository root):  ./mvnw spring-boot:run  or  mvnw.cmd spring-boot:run",
    "Frontend:  cd frontend; npm install; npm run dev",
    "Backend tests:  ./mvnw test",
    "Browser smoke:  cd frontend; npm run test:ui",
    "End-to-end workflow:  cd frontend; npm run test:e2e",
]:
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Cm(0.5)
    p.paragraph_format.space_after = Pt(2)
    r = p.add_run(cmd)
    r.font.name = "Consolas"
    r.font.size = Pt(8.7)
    r.font.color.rgb = NAVY
h2("11.5 Demo accounts")
body("All seeded accounts use the password Password@123. The full list is in README.md.")
add_table(
    ["Username", "Role", "Scope"],
    [
        ["admin", "Administrator", "All data"],
        ["advisor1", "Advisor / Instructor", "CS 2023 Class 1 and CS 2023 Class 2"],
        ["advisor2", "Advisor / Instructor", "BA 2023 Class 1"],
        ["rep1", "Class Representative", "CS 2023 Class 1"],
        ["rep2", "Class Representative", "CS 2023 Class 2"],
        ["rep3", "Class Representative", "BA 2023 Class 1"],
        ["student1–student4", "Student", "CS 2023 Class 1"],
        ["student5–student8", "Student", "CS 2023 Class 2"],
        ["student9–student12", "Student", "BA 2023 Class 1"],
    ],
    widths=[5.6, 5.0, 6.4],
    first_col_bold=True,
)
add_caption("Table 17 — Demo accounts.")

# ---------------------------------------------------------------------------
# 12. Limitations
# ---------------------------------------------------------------------------
h1("12. Limitations and Future Work", page_break=True)
body("The following limitations are intentional for the 10-day scope and are documented here so the "
     "implementation is not presented as more general than it is.")
for text in [
    "Single evaluation period: there is no academic-term entity or term selector. Scores and rankings represent the current cycle.",
    "One role per account: class representatives are not evaluated students; dual-role accounts would require conflict-of-interest rules.",
    "Additive scoring only: category weights and a weighted-sum mode are not implemented.",
    "Major rankings are admin-only to protect cross-class data scope for individual advisors.",
    "Email/SMS notifications and real-time updates are not implemented.",
    "Local file storage and local MySQL are suitable for the course environment but not for a production deployment.",
    "The JWT secret and demo password are development defaults and must be replaced for any real use.",
    "The frontend and API run as separate development processes; a production reverse proxy or static-resource build step remains future work.",
]:
    bullet(text)
body("Natural extensions include an evaluation-period model, scoring strategy interface, bulk import "
     "for base scores and deductions, appeal workflow, notification service and a deployable Docker "
     "composition. The current service boundaries make these additions incremental rather than a "
     "rewrite.")

# ---------------------------------------------------------------------------
# 13. Conclusion
# ---------------------------------------------------------------------------
h1("13. Conclusion", page_break=True)
body("The Day 5 baseline delivers a complete, testable and explainable implementation of Topic 6. The "
     "four roles, the two-tier review workflow, configurable rules, manual score data, automatic "
     "calculation, rankings and Excel exports are all connected end to end. The most sensitive "
     "operations are protected by role gates, resource scope checks, row locks, validation and an audit "
     "trail.")
body("The remaining work is process work as much as coding: receive and implement the instructor's "
     "change request, run the peer-testing session, close the issues, finalize the report and slides, "
     "and rehearse the live demonstration. The repository, SQL script, tests, documentation and "
     "defence guide are structured to make that work traceable and reproducible.")
body("The next update to this report will replace the reserved change-request and peer-testing sections "
     "with the actual requirements, implementation evidence and issue links.")

# ---------------------------------------------------------------------------
# Appendix
# ---------------------------------------------------------------------------
h1("Appendix A — Repository Artefact Map", page_break=True)
add_table(
    ["Artefact", "Location"],
    [
        ["Proof of setup", "README.md"],
        ["Database script", "database/init.sql"],
        ["Detailed requirements", "docs/requirements.md"],
        ["Detailed design", "docs/design.md"],
        ["Project plan", "docs/project-plan.md"],
        ["Test cases", "docs/test-cases.md"],
        ["AI usage log", "docs/ai-usage-log.md"],
        ["Defence guide", "docs/defense-guide.md"],
        ["ER diagrams", "docs/diagrams/er-diagram.png; docs/diagrams/er-diagram-report.png"],
        ["Workflow diagrams", "docs/diagrams/application-state.png; docs/diagrams/score-workflow.png"],
        ["UI screenshots", "docs/screenshots/"],
        ["Backend source", "src/main/java/com/campus/evaluation/"],
        ["Backend tests", "src/test/java/com/campus/evaluation/"],
        ["Frontend source", "frontend/src/"],
        ["Browser scripts", "frontend/scripts/"],
        ["Sample attachment", "sample-data/supporting-document.png"],
    ],
    widths=[5.2, 11.8],
    first_col_bold=True,
)
add_caption("Table 18 — Repository artefacts supporting the report and live defence.")

doc.core_properties.title = "Student Comprehensive Evaluation & Conduct Credit Management System — Project Report"
doc.core_properties.author = STUDENT
doc.core_properties.subject = "Software Project Training — Individual 10-Day Project (Topic 6)"
doc.core_properties.keywords = "Spring Boot, Vue 3, MySQL, evaluation, RBAC, Excel, course project"
doc.core_properties.comments = "Working draft prepared from the Day 5 baseline; update change-request and peer-testing sections."

OUT.parent.mkdir(parents=True, exist_ok=True)
doc.save(OUT)
print(OUT)
print(f"Tables: {len(doc.tables)}; paragraphs: {len(doc.paragraphs)}; sections: {len(doc.sections)}")

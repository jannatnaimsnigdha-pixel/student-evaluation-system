<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>Score management</h2>
        <p>Enter base academic scores, record disciplinary deductions and inspect the resulting totals.</p>
      </div>
    </div>

    <div class="surface-card panel">
      <div class="toolbar">
        <el-select v-model="selectedClassId" placeholder="Select a class" style="width: 280px" @change="loadRows">
          <el-option v-for="item in classes" :key="item.id" :label="`${item.name} (${item.code})`" :value="item.id" />
        </el-select>
        <span v-if="selectedClass" class="muted">{{ selectedClass.studentCount }} student(s) &middot; {{ selectedClass.majorName }}</span>
        <div class="toolbar-spacer"></div>
        <el-button :disabled="!selectedClassId" @click="loadRows" :loading="loading">
          <el-icon><Refresh /></el-icon> Refresh
        </el-button>
      </div>

      <el-empty v-if="!selectedClassId" description="Choose a class to begin" />
      <el-table v-else v-loading="loading" :data="rows" empty-text="No students in this class">
        <el-table-column prop="studentNo" label="Student number" width="160" />
        <el-table-column prop="fullName" label="Student" min-width="180" />
        <el-table-column label="Base score" width="130" align="right">
          <template #default="{ row }">
            <span :class="{ missing: row.baseScore === null }">{{ formatPoints(row.baseScore, 'Not entered') }}</span>
          </template>
        </el-table-column>
        <el-table-column label="Approved bonus" width="145" align="right">
          <template #default="{ row }">{{ formatPoints(row.bonusTotal) }}</template>
        </el-table-column>
        <el-table-column label="Deductions" width="125" align="right">
          <template #default="{ row }">{{ formatPoints(row.deductionTotal) }}</template>
        </el-table-column>
        <el-table-column label="Total" width="130" align="right">
          <template #default="{ row }">
            <strong class="total-value">{{ formatPoints(row.totalScore) }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openStudent(row)">Manage</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="studentDialog" width="980px" top="5vh" destroy-on-close :title="studentDetail ? `${studentDetail.fullName} · ${studentDetail.studentNo}` : 'Student evaluation'">
      <div v-if="detailLoading" class="detail-loading"><el-skeleton :rows="8" animated /></div>
      <template v-else-if="studentDetail">
        <div class="student-head">
          <div class="student-head-left">
            <span class="avatar-badge large">{{ initials(studentDetail.fullName) }}</span>
            <div>
              <strong>{{ studentDetail.fullName }}</strong>
              <span>{{ studentDetail.className }} &middot; {{ studentDetail.majorName }}</span>
            </div>
          </div>
          <div class="rank-box">
            <div><span>Class rank</span><strong>{{ studentDetail.classRank ?? 'N/A' }} <small>/ {{ studentDetail.classSize }}</small></strong></div>
            <div><span>Major rank</span><strong>{{ studentDetail.majorRank ?? 'N/A' }} <small>/ {{ studentDetail.majorSize }}</small></strong></div>
          </div>
        </div>

        <div class="score-strip">
          <div><span>Base</span><strong>{{ formatPoints(studentDetail.baseScore) }}</strong></div>
          <div class="plus">+</div>
          <div><span>Bonus</span><strong>{{ formatPoints(studentDetail.approvedBonusTotal) }}</strong></div>
          <div class="minus">−</div>
          <div><span>Deductions</span><strong>{{ formatPoints(studentDetail.deductionTotal) }}</strong></div>
          <div class="equals">=</div>
          <div class="total"><span>Total</span><strong>{{ formatPoints(studentDetail.totalScore) }}</strong></div>
        </div>

        <div class="base-row">
          <div>
            <strong>Base academic score</strong>
            <span>Range 0–100. Changes are saved immediately.</span>
          </div>
          <div class="base-actions">
            <el-input-number v-model="baseDraft" :min="0" :max="100" :precision="2" :step="0.5" style="width: 160px" />
            <el-button type="primary" :loading="baseSaving" @click="saveBaseScore">Save base score</el-button>
          </div>
        </div>

        <el-tabs v-model="detailTab" class="detail-tabs">
          <el-tab-pane :label="`Deduction records (${studentDetail.deductionItems.length})`" name="deductions">
            <div class="tab-toolbar">
              <span class="muted">Deductions reduce the total score. Only deduction categories can be used.</span>
              <el-button type="primary" size="small" @click="openDeduction()">
                <el-icon class="el-icon--left"><Plus /></el-icon> Add deduction
              </el-button>
            </div>
            <el-table :data="studentDetail.deductionItems" size="small" empty-text="No deduction records">
              <el-table-column prop="categoryName" label="Category" min-width="170" />
              <el-table-column prop="points" label="Points" width="90" align="right">
                <template #default="{ row }">{{ formatPoints(row.points) }}</template>
              </el-table-column>
              <el-table-column prop="reason" label="Reason" min-width="240" show-overflow-tooltip />
              <el-table-column prop="recordedByName" label="Recorded by" width="150" />
              <el-table-column label="Recorded at" width="170">
                <template #default="{ row }">{{ formatDateTime(row.recordedAt) }}</template>
              </el-table-column>
              <el-table-column label="Actions" width="120" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openDeduction(row)">Edit</el-button>
                  <el-button link type="danger" @click="deleteDeduction(row)">Delete</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <el-tab-pane :label="`Approved bonus items (${studentDetail.bonusItems.length})`" name="bonuses">
            <el-table :data="studentDetail.bonusItems" size="small" empty-text="No approved bonus items">
              <el-table-column prop="categoryName" label="Category" min-width="170" />
              <el-table-column prop="title" label="Title" min-width="220" />
              <el-table-column label="Requested" width="100" align="right">
                <template #default="{ row }">{{ formatPoints(row.requestedPoints) }}</template>
              </el-table-column>
              <el-table-column label="Approved" width="100" align="right">
                <template #default="{ row }">{{ formatPoints(row.finalPoints) }}</template>
              </el-table-column>
              <el-table-column label="Approved at" width="170">
                <template #default="{ row }">{{ formatDateTime(row.approvedAt) }}</template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </template>

      <template #footer>
        <el-button @click="studentDialog = false">Close</el-button>
        <el-button type="primary" plain :disabled="!studentDetail" @click="exportStudent">
          <el-icon class="el-icon--left"><Download /></el-icon> Export individual report
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="deductionDialog" :title="deductionForm.id ? 'Edit deduction' : 'Add deduction'" width="500px" destroy-on-close>
      <el-form ref="deductionFormRef" :model="deductionForm" :rules="deductionRules" label-width="110px">
        <el-form-item label="Category" prop="categoryId">
          <el-select v-model="deductionForm.categoryId" placeholder="Deduction category" style="width: 100%">
            <el-option v-for="item in deductionCategories" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Points" prop="points">
          <el-input-number v-model="deductionForm.points" :min="0.01" :max="99999" :precision="2" :step="0.5" style="width: 180px" />
        </el-form-item>
        <el-form-item label="Reason" prop="reason">
          <el-input v-model="deductionForm.reason" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deductionDialog = false">Cancel</el-button>
        <el-button type="primary" :loading="deductionSaving" @click="saveDeduction">Save deduction</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http, { errorMessage } from '@/api/http'
import { downloadAuthenticated } from '@/api/download'
import { formatDateTime, formatPoints, initials } from '@/constants'

const classes = ref([])
const rows = ref([])
const selectedClassId = ref(null)
const loading = ref(false)
const studentDialog = ref(false)
const detailLoading = ref(false)
const studentDetail = ref(null)
const detailTab = ref('deductions')
const baseDraft = ref(null)
const baseSaving = ref(false)
const deductionCategories = ref([])
const deductionDialog = ref(false)
const deductionSaving = ref(false)
const deductionFormRef = ref()
const deductionForm = reactive({ id: null, categoryId: null, points: 1, reason: '' })

const selectedClass = computed(() => classes.value.find((item) => item.id === selectedClassId.value))

const deductionRules = {
  categoryId: [{ required: true, message: 'Select a deduction category', trigger: 'change' }],
  points: [{ required: true, message: 'Enter points', trigger: 'change' }],
  reason: [{ required: true, message: 'Enter a reason', trigger: 'blur' }]
}

async function loadClasses() {
  try {
    classes.value = await http.get('/scores/classes')
    if (classes.value.length && !selectedClassId.value) {
      selectedClassId.value = classes.value[0].id
      await loadRows()
    }
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load your classes'))
  }
}

async function loadRows() {
  if (!selectedClassId.value) {
    rows.value = []
    return
  }
  loading.value = true
  try {
    rows.value = await http.get('/scores/students', { params: { classId: selectedClassId.value } })
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load student scores'))
  } finally {
    loading.value = false
  }
}

async function openStudent(row) {
  studentDialog.value = true
  detailLoading.value = true
  studentDetail.value = null
  detailTab.value = 'deductions'
  try {
    studentDetail.value = await http.get(`/scores/student/${row.studentId}`)
    baseDraft.value = studentDetail.value.baseScore === null ? null : Number(studentDetail.value.baseScore)
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load the student evaluation'))
    studentDialog.value = false
  } finally {
    detailLoading.value = false
  }
}

async function saveBaseScore() {
  if (!studentDetail.value || baseDraft.value === null) {
    ElMessage.warning('Enter a base score between 0 and 100')
    return
  }
  baseSaving.value = true
  try {
    studentDetail.value = await http.put(`/scores/base/${studentDetail.value.studentId}`, { score: Number(baseDraft.value).toFixed(2) })
    baseDraft.value = Number(studentDetail.value.baseScore)
    ElMessage.success('Base score saved')
    await loadRows()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not save the base score'))
  } finally {
    baseSaving.value = false
  }
}

function openDeduction(row) {
  if (row) {
    Object.assign(deductionForm, {
      id: row.id,
      categoryId: row.categoryId,
      points: Number(row.points),
      reason: row.reason
    })
  } else {
    Object.assign(deductionForm, {
      id: null,
      categoryId: deductionCategories.value[0]?.id || null,
      points: 1,
      reason: ''
    })
  }
  deductionDialog.value = true
}

async function saveDeduction() {
  if (!deductionFormRef.value) return
  try {
    await deductionFormRef.value.validate()
  } catch {
    return
  }
  deductionSaving.value = true
  try {
    const payload = {
      categoryId: deductionForm.categoryId,
      points: Number(deductionForm.points).toFixed(2),
      reason: deductionForm.reason.trim()
    }
    let result
    if (deductionForm.id) {
      result = await http.put(`/deductions/${deductionForm.id}`, payload)
    } else {
      result = await http.post('/deductions', { ...payload, studentId: studentDetail.value.studentId })
    }
    studentDetail.value = result
    baseDraft.value = result.baseScore === null ? null : Number(result.baseScore)
    deductionDialog.value = false
    ElMessage.success(deductionForm.id ? 'Deduction updated' : 'Deduction recorded')
    await loadRows()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not save the deduction'))
  } finally {
    deductionSaving.value = false
  }
}

async function deleteDeduction(row) {
  try {
    await ElMessageBox.confirm(`Delete the ${formatPoints(row.points)} point deduction "${row.reason}"?`, 'Delete deduction', {
      type: 'warning',
      confirmButtonText: 'Delete'
    })
  } catch {
    return
  }
  try {
    const result = await http.delete(`/deductions/${row.id}`)
    studentDetail.value = result
    baseDraft.value = result.baseScore === null ? null : Number(result.baseScore)
    ElMessage.success('Deduction deleted')
    await loadRows()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not delete the deduction'))
  }
}

async function exportStudent() {
  try {
    await downloadAuthenticated(`/exports/students/${studentDetail.value.studentId}`, `student-report-${studentDetail.value.studentNo}.xlsx`)
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not export the report'))
  }
}

onMounted(async () => {
  await loadClasses()
  try {
    deductionCategories.value = await http.get('/categories', { params: { type: 'DEDUCTION' } })
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load deduction categories'))
  }
})
</script>

<style scoped>
.detail-loading {
  padding: 12px 4px;
}

.student-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 18px;
  padding: 4px 0 18px;
}

.student-head-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.student-head-left div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.student-head-left strong {
  color: #17324d;
  font-size: 17px;
}

.student-head-left span:last-child {
  color: #7e8e9f;
  font-size: 12px;
}

.avatar-badge.large {
  width: 52px;
  height: 52px;
  font-size: 17px;
}

.rank-box {
  display: flex;
  gap: 24px;
}

.rank-box div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  text-align: right;
}

.rank-box span {
  color: #8a99a8;
  font-size: 11px;
}

.rank-box strong {
  color: #1b3650;
  font-size: 22px;
}

.rank-box small {
  color: #9aa8b6;
  font-size: 11px;
  font-weight: 500;
}

.score-strip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px;
  border-radius: 12px;
  background: #f6f9fc;
  border: 1px solid #e8eff6;
}

.score-strip > div:not(.plus):not(.minus):not(.equals) {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 0 8px;
}

.score-strip span {
  color: #8292a2;
  font-size: 11px;
}

.score-strip strong {
  color: #1b3650;
  font-size: 23px;
  letter-spacing: -0.03em;
}

.score-strip .total strong {
  color: #b88732;
}

.score-strip .plus,
.score-strip .minus,
.score-strip .equals {
  color: #a2afbc;
  font-size: 18px;
  font-weight: 700;
}

.base-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  padding: 18px 4px;
  border-bottom: 1px solid #edf2f7;
}

.base-row > div:first-child {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.base-row strong {
  color: #1b3650;
  font-size: 13px;
}

.base-row span {
  color: #8a99a8;
  font-size: 11px;
}

.base-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.detail-tabs {
  margin-top: 6px;
}

.tab-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin: 0 0 12px;
}

.tab-toolbar .muted {
  font-size: 11px;
}

.missing {
  color: #b0bcc8;
  font-style: italic;
}

.total-value {
  color: #1c4f7b;
}

@media (max-width: 760px) {
  .score-strip {
    flex-wrap: wrap;
  }

  .score-strip > div:not(.plus):not(.minus):not(.equals) {
    min-width: 40%;
  }

  .base-row {
    flex-direction: column;
    align-items: flex-start;
  }

  .student-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .rank-box {
    text-align: left;
  }

  .rank-box div {
    text-align: left;
  }
}
</style>

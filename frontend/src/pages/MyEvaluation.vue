<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>My evaluation</h2>
        <p>Understand exactly how your total score is built and where you currently rank.</p>
      </div>
      <el-button type="primary" :disabled="!score" :loading="exporting" @click="exportReport">
        <el-icon class="el-icon--left"><Download /></el-icon> Export my report
      </el-button>
    </div>

    <el-skeleton v-if="loading" :rows="9" animated />
    <template v-else-if="score">
      <div class="eval-grid">
        <div class="surface-card panel eval-summary">
          <div class="student-line">
            <span class="avatar-badge">{{ initials(score.fullName) }}</span>
            <div>
              <strong>{{ score.fullName }}</strong>
              <span>{{ score.studentNo }} &middot; {{ score.className }} &middot; {{ score.majorName }}</span>
            </div>
          </div>

          <div class="equation-eval">
            <div class="eval-cell">
              <span>Base score</span>
              <strong>{{ formatPoints(score.baseScore, 'Not entered') }}</strong>
            </div>
            <div class="op">+</div>
            <div class="eval-cell">
              <span>Approved bonus</span>
              <strong class="green">{{ formatPoints(score.approvedBonusTotal) }}</strong>
            </div>
            <div class="op">−</div>
            <div class="eval-cell">
              <span>Deductions</span>
              <strong class="red">{{ formatPoints(score.deductionTotal) }}</strong>
            </div>
            <div class="op equals">=</div>
            <div class="eval-cell total">
              <span>Total score</span>
              <strong>{{ formatPoints(score.totalScore) }}</strong>
            </div>
          </div>

          <div class="rank-strip">
            <div>
              <span>Class rank</span>
              <strong>{{ score.classRank ?? 'N/A' }} <small>/ {{ score.classSize }}</small></strong>
            </div>
            <div>
              <span>Major rank</span>
              <strong>{{ score.majorRank ?? 'N/A' }} <small>/ {{ score.majorSize }}</small></strong>
            </div>
            <div>
              <span>Approved items</span>
              <strong>{{ score.bonusItems.length }}</strong>
            </div>
            <div>
              <span>Deduction records</span>
              <strong>{{ score.deductionItems.length }}</strong>
            </div>
          </div>
        </div>

        <div class="surface-card panel formula-card">
          <h3>How the score is calculated</h3>
          <div class="formula-line">Total score = base score + approved bonus points − deductions</div>
          <ul>
            <li>Pending, rejected and returned applications do not add bonus points.</li>
            <li>Only approved bonus applications contribute their final approved points.</li>
            <li>Every deduction record reduces the total by its recorded points.</li>
            <li>Equal totals receive the same competition rank.</li>
          </ul>
        </div>
      </div>

      <div class="surface-card panel section-gap">
        <h3>Approved bonus items</h3>
        <el-table :data="score.bonusItems" empty-text="No approved bonus items yet">
          <el-table-column prop="categoryName" label="Category" min-width="190" />
          <el-table-column prop="title" label="Application" min-width="240" />
          <el-table-column label="Requested" width="110" align="right">
            <template #default="{ row }">{{ formatPoints(row.requestedPoints) }}</template>
          </el-table-column>
          <el-table-column label="Approved" width="110" align="right">
            <template #default="{ row }">{{ formatPoints(row.finalPoints) }}</template>
          </el-table-column>
          <el-table-column label="Approved at" width="180">
            <template #default="{ row }">{{ formatDateTime(row.approvedAt) }}</template>
          </el-table-column>
        </el-table>
      </div>

      <div class="surface-card panel section-gap">
        <h3>Deduction records</h3>
        <el-table :data="score.deductionItems" empty-text="No deduction records">
          <el-table-column prop="categoryName" label="Category" min-width="180" />
          <el-table-column prop="points" label="Points" width="100" align="right">
            <template #default="{ row }">{{ formatPoints(row.points) }}</template>
          </el-table-column>
          <el-table-column prop="reason" label="Reason" min-width="280" />
          <el-table-column prop="recordedByName" label="Recorded by" width="170" />
          <el-table-column label="Recorded at" width="180">
            <template #default="{ row }">{{ formatDateTime(row.recordedAt) }}</template>
          </el-table-column>
        </el-table>
      </div>
    </template>
    <el-alert v-else :title="loadError || 'No evaluation information is available yet.'" type="info" :closable="false" show-icon class="section-gap" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http, { errorMessage } from '@/api/http'
import { downloadAuthenticated } from '@/api/download'
import { formatDateTime, formatPoints, initials } from '@/constants'

const score = ref(null)
const loading = ref(true)
const exporting = ref(false)
const loadError = ref('')

async function load() {
  loading.value = true
  try {
    score.value = await http.get('/scores/my')
  } catch (error) {
    loadError.value = errorMessage(error, 'Could not load your evaluation.')
  } finally {
    loading.value = false
  }
}

async function exportReport() {
  if (!score.value) return
  exporting.value = true
  try {
    await downloadAuthenticated(`/exports/students/${score.value.studentId}`, `student-report-${score.value.studentNo}.xlsx`)
    ElMessage.success('Report downloaded')
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not export the report'))
  } finally {
    exporting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.eval-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(280px, 0.65fr);
  gap: 18px;
}

.student-line {
  display: flex;
  align-items: center;
  gap: 11px;
  padding-bottom: 16px;
  border-bottom: 1px solid #edf2f7;
}

.student-line div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.student-line strong {
  color: #17324d;
  font-size: 16px;
}

.student-line span:last-child {
  color: #8a99a8;
  font-size: 11px;
}

.equation-eval {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 20px 0 18px;
}

.eval-cell {
  flex: 1;
  min-width: 0;
  padding: 14px;
  border-radius: 11px;
  background: #f6f9fc;
  border: 1px solid #e9f0f6;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.eval-cell span {
  color: #8493a3;
  font-size: 11px;
}

.eval-cell strong {
  color: #19354f;
  font-size: 22px;
  letter-spacing: -0.03em;
}

.eval-cell .green { color: #2e7d65; }
.eval-cell .red { color: #b35a4f; }

.eval-cell.total {
  background: linear-gradient(135deg, #17324d, #2c5f89);
  border-color: transparent;
}

.eval-cell.total span { color: #a9c2d8; }
.eval-cell.total strong { color: #f2cb7d; }

.op {
  color: #a0adba;
  font-weight: 700;
  font-size: 19px;
}

.rank-strip {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  padding-top: 16px;
  border-top: 1px dashed #e3ebf3;
}

.rank-strip div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.rank-strip span {
  color: #8a99a8;
  font-size: 11px;
}

.rank-strip strong {
  color: #1c3852;
  font-size: 21px;
}

.rank-strip small {
  color: #9aa8b6;
  font-size: 11px;
  font-weight: 500;
}

.formula-card h3 {
  margin-bottom: 14px;
}

.formula-line {
  padding: 12px 14px;
  border-radius: 10px;
  background: #f8f4ea;
  color: #7c632e;
  font-size: 12px;
  font-weight: 600;
}

.formula-card ul {
  margin: 16px 0 0;
  padding-left: 18px;
  color: #718293;
  font-size: 12px;
  line-height: 1.9;
}

@media (max-width: 1050px) {
  .eval-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .equation-eval {
    flex-wrap: wrap;
  }

  .op {
    display: none;
  }

  .eval-cell {
    flex-basis: 45%;
  }

  .rank-strip {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>

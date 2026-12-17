<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>Rankings</h2>
        <p>Compare students by class or major. Equal totals share a competition rank (1, 1, 3, ...).</p>
      </div>
      <el-button v-if="scope === 'class'" type="primary" :disabled="!selectedClassId" :loading="exporting" @click="exportClass">
        <el-icon class="el-icon--left"><Download /></el-icon> Export class sheet
      </el-button>
    </div>

    <div class="surface-card panel">
      <div class="toolbar">
        <el-radio-group v-if="isAdmin" v-model="scope" @change="handleScopeChange">
          <el-radio-button value="class">By class</el-radio-button>
          <el-radio-button value="major">By major</el-radio-button>
        </el-radio-group>

        <el-select v-if="scope === 'class'" v-model="selectedClassId" placeholder="Select class" style="width: 270px" @change="loadRanking">
          <el-option v-for="item in classes" :key="item.id" :label="`${item.name} (${item.code})`" :value="item.id" />
        </el-select>
        <el-select v-if="scope === 'major'" v-model="selectedMajorId" placeholder="Select major" style="width: 270px" @change="loadRanking">
          <el-option v-for="item in majors" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>

        <div class="toolbar-spacer"></div>
        <el-button :loading="loading" @click="loadRanking"><el-icon><Refresh /></el-icon> Refresh</el-button>
      </div>

      <div class="rank-summary">
        <div class="rank-summary-item">
          <span>Students ranked</span>
          <strong>{{ rows.length }}</strong>
        </div>
        <div class="rank-summary-item">
          <span>Highest total</span>
          <strong>{{ formatPoints(highest) }}</strong>
        </div>
        <div class="rank-summary-item">
          <span>Average total</span>
          <strong>{{ formatPoints(average) }}</strong>
        </div>
        <div class="rank-summary-item">
          <span>Top-ranked student</span>
          <strong class="summary-name">{{ rows[0]?.fullName || '—' }}</strong>
        </div>
      </div>

      <el-empty v-if="!rows.length && !loading" description="No students found for this selection" />
      <el-table v-else v-loading="loading" :data="rows" :row-class-name="rowClassName" empty-text="No ranking data">
        <el-table-column label="Rank" width="72">
          <template #default="{ row }">
            <span class="rank-badge" :class="rankClass(row.rank)">{{ row.rank }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="studentNo" label="Student number" width="130" />
        <el-table-column prop="fullName" label="Student" min-width="150" />
        <el-table-column prop="className" label="Class" min-width="145" />
        <el-table-column prop="majorName" label="Major" min-width="160" />
        <el-table-column label="Base" width="82" align="right">
          <template #default="{ row }">{{ formatPoints(row.baseScore) }}</template>
        </el-table-column>
        <el-table-column label="Bonus" width="82" align="right">
          <template #default="{ row }">{{ formatPoints(row.bonusTotal) }}</template>
        </el-table-column>
        <el-table-column label="Deductions" width="102" align="right">
          <template #default="{ row }">{{ formatPoints(row.deductionTotal) }}</template>
        </el-table-column>
        <el-table-column label="Total" width="95" align="right">
          <template #default="{ row }"><strong class="total-value">{{ formatPoints(row.totalScore) }}</strong></template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http, { errorMessage } from '@/api/http'
import { downloadAuthenticated } from '@/api/download'
import { useAuth } from '@/stores/auth'
import { formatPoints } from '@/constants'

const auth = useAuth()
const isAdmin = computed(() => auth.state.user?.role === 'ADMIN')
const classes = ref([])
const majors = ref([])
const scope = ref('class')
const selectedClassId = ref(null)
const selectedMajorId = ref(null)
const rows = ref([])
const loading = ref(false)
const exporting = ref(false)

const highest = computed(() => rows.value.length ? rows.value[0].totalScore : null)
const average = computed(() => {
  if (!rows.value.length) return null
  return rows.value.reduce((sum, row) => sum + Number(row.totalScore || 0), 0) / rows.value.length
})

function rankClass(rank) {
  if (rank === 1) return 'gold'
  if (rank === 2) return 'silver'
  if (rank === 3) return 'bronze'
  return ''
}

function rowClassName({ row }) {
  return row.rank <= 3 ? 'top-row' : ''
}

async function loadClasses() {
  try {
    classes.value = await http.get('/scores/classes')
    if (!isAdmin.value) scope.value = 'class'
    if (classes.value.length) {
      selectedClassId.value = classes.value[0].id
    }
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load classes'))
  }
}

async function loadMajors() {
  if (!isAdmin.value) return
  try {
    majors.value = await http.get('/admin/majors')
    if (majors.value.length) selectedMajorId.value = majors.value[0].id
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load majors'))
  }
}

async function loadRanking() {
  if (scope.value === 'class' && !selectedClassId.value) {
    rows.value = []
    return
  }
  if (scope.value === 'major' && !selectedMajorId.value) {
    rows.value = []
    return
  }
  loading.value = true
  try {
    const url = scope.value === 'class'
      ? `/rankings/class/${selectedClassId.value}`
      : `/rankings/major/${selectedMajorId.value}`
    rows.value = await http.get(url)
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load rankings'))
  } finally {
    loading.value = false
  }
}

async function handleScopeChange() {
  await loadRanking()
}

async function exportClass() {
  if (!selectedClassId.value) return
  exporting.value = true
  try {
    const item = classes.value.find((cls) => cls.id === selectedClassId.value)
    await downloadAuthenticated(`/exports/classes/${selectedClassId.value}`, `class-ranking-${item?.code || selectedClassId.value}.xlsx`)
    ElMessage.success('Class ranking workbook downloaded')
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not export the class ranking'))
  } finally {
    exporting.value = false
  }
}

onMounted(async () => {
  await loadClasses()
  await loadMajors()
  await loadRanking()
})
</script>

<style scoped>
.rank-summary {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 18px;
}

.rank-summary-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 14px 16px;
  border: 1px solid #e7eef5;
  background: #f8fafc;
  border-radius: 11px;
}

.rank-summary-item span {
  color: #8796a6;
  font-size: 11px;
}

.rank-summary-item strong {
  color: #19344e;
  font-size: 22px;
  letter-spacing: -0.03em;
}

.rank-summary-item .summary-name {
  font-size: 16px;
  line-height: 28px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 27px;
  height: 27px;
  border-radius: 50%;
  background: #f0f4f8;
  color: #667b90;
  font-size: 12px;
  font-weight: 700;
}

.rank-badge.gold { background: #fbf0d5; color: #a8791e; }
.rank-badge.silver { background: #edf1f5; color: #637386; }
.rank-badge.bronze { background: #f7e7dd; color: #a6663c; }

:deep(.top-row) {
  background: #fcfaf5;
}

.total-value {
  color: #1c4f7b;
}

@media (max-width: 900px) {
  .rank-summary {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>

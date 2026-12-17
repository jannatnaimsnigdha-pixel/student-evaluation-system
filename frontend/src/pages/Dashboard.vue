<template>
  <div class="page-shell dashboard-page">
    <section class="welcome-card">
      <div class="welcome-copy">
        <div class="welcome-eyebrow">{{ roleLabel }}</div>
        <h2>{{ greeting }}, {{ firstName }}.</h2>
        <p>{{ subtitle }}</p>
        <div class="welcome-actions">
          <el-button v-for="action in quickActions" :key="action.path" :type="action.primary ? 'primary' : 'default'"
                     @click="router.push(action.path)">
            {{ action.label }}
            <el-icon class="el-icon--right"><ArrowRight /></el-icon>
          </el-button>
        </div>
      </div>
      <div class="welcome-art">
        <div class="art-ring"></div>
        <div class="art-card">
          <div class="art-icon"><el-icon><Medal /></el-icon></div>
          <div>
            <span>Score formula</span>
            <strong>Base + Bonus − Deductions</strong>
          </div>
        </div>
        <div class="art-caption">Transparent. Auditable. Consistent.</div>
      </div>
    </section>

    <el-alert
      v-if="actionAlert"
      :title="actionAlert"
      :type="actionAlertType"
      show-icon
      :closable="false"
      class="dashboard-alert"
    />

    <el-skeleton v-if="loading" :rows="8" animated class="section-gap" />

    <template v-else-if="stats">
      <div class="metric-grid section-gap">
        <div v-for="card in cards" :key="card.label" class="metric-card">
          <div>
            <div class="metric-label">
              <el-icon><component :is="card.icon" /></el-icon>
              {{ card.label }}
            </div>
            <div class="metric-value">{{ card.value }}</div>
            <div class="metric-sub">{{ card.sub }}</div>
          </div>
          <div class="metric-icon" :class="card.tone">
            <el-icon><component :is="card.icon" /></el-icon>
          </div>
        </div>
      </div>

      <template v-if="isStudent">
        <div class="dashboard-grid section-gap">
          <div class="surface-card panel score-panel">
            <div class="panel-head">
              <div>
                <h3>My score breakdown</h3>
                <p>Every point can be traced to a base score, an approved bonus or a deduction.</p>
              </div>
              <el-button text type="primary" @click="router.push('/student/evaluation')">
                Open full breakdown <el-icon><ArrowRight /></el-icon>
              </el-button>
            </div>
            <div v-if="myScore" class="score-equation">
              <div class="score-cell">
                <span>Base score</span>
                <strong>{{ formatPoints(myScore.baseScore) }}</strong>
              </div>
              <div class="equation-symbol">+</div>
              <div class="score-cell positive">
                <span>Approved bonus</span>
                <strong>{{ formatPoints(myScore.approvedBonusTotal) }}</strong>
              </div>
              <div class="equation-symbol">−</div>
              <div class="score-cell negative">
                <span>Deductions</span>
                <strong>{{ formatPoints(myScore.deductionTotal) }}</strong>
              </div>
              <div class="equation-symbol equals">=</div>
              <div class="score-cell total">
                <span>Total score</span>
                <strong>{{ formatPoints(myScore.totalScore) }}</strong>
              </div>
            </div>
            <div v-if="myScore" class="rank-strip">
              <div>
                <span>Class rank</span>
                <strong>{{ myScore.classRank ?? 'N/A' }} <small>/ {{ myScore.classSize }}</small></strong>
              </div>
              <div>
                <span>Major rank</span>
                <strong>{{ myScore.majorRank ?? 'N/A' }} <small>/ {{ myScore.majorSize }}</small></strong>
              </div>
              <div>
                <span>Approved items</span>
                <strong>{{ myScore.bonusItems.length }}</strong>
              </div>
              <div>
                <span>Deduction records</span>
                <strong>{{ myScore.deductionItems.length }}</strong>
              </div>
            </div>
          </div>

          <div class="surface-card panel">
            <div class="panel-head">
              <div>
                <h3>Application status</h3>
                <p>A quick look at your current submissions.</p>
              </div>
            </div>
            <EChart :option="statusOption" height="230px" />
          </div>
        </div>
      </template>

      <template v-else>
        <div class="dashboard-grid section-gap">
          <div class="surface-card panel">
            <div class="panel-head">
              <div>
                <h3>Review pipeline</h3>
                <p>Where applications currently sit in the two-tier workflow.</p>
              </div>
              <el-tag type="info" effect="plain" round>{{ ROLE_LABELS[role] }}</el-tag>
            </div>
            <EChart :option="statusOption" height="285px" />
          </div>

          <div v-if="showClassAverageChart" class="surface-card panel">
            <div class="panel-head">
              <div>
                <h3>Class averages</h3>
                <p>Average total score by class, including bonus and deductions.</p>
              </div>
            </div>
            <EChart :option="averageOption" height="285px" />
          </div>

          <div v-else class="surface-card panel workflow-card">
            <div class="panel-head">
              <div>
                <h3>Two-tier workflow</h3>
                <p>Each application keeps a complete, auditable trail.</p>
              </div>
            </div>
            <div class="workflow-steps">
              <div class="workflow-step">
                <span class="step-number">01</span>
                <div>
                  <strong>Student submission</strong>
                  <p>Supporting documents are uploaded and points are requested within the category limit.</p>
                </div>
              </div>
              <div class="workflow-step">
                <span class="step-number">02</span>
                <div>
                  <strong>First-tier review</strong>
                  <p>The class representative approves, rejects or returns the application.</p>
                </div>
              </div>
              <div class="workflow-step">
                <span class="step-number">03</span>
                <div>
                  <strong>Second-tier review</strong>
                  <p>The assigned advisor confirms the final points or returns the record.</p>
                </div>
              </div>
              <div class="workflow-step">
                <span class="step-number">04</span>
                <div>
                  <strong>Score and ranking</strong>
                  <p>Approved bonuses update totals, rankings and exportable reports automatically.</p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </template>
    </template>

    <el-alert
      v-if="loadError"
      :title="loadError"
      type="error"
      show-icon
      :closable="false"
      class="section-gap"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http, { errorMessage } from '@/api/http'
import { useAuth } from '@/stores/auth'
import EChart from '@/components/EChart.vue'
import { classAverageChartOption, statusChartOption } from '@/utils/charts'
import { ROLE_LABELS, formatPoints } from '@/constants'

const router = useRouter()
const auth = useAuth()
const stats = ref(null)
const myScore = ref(null)
const loading = ref(true)
const loadError = ref('')

const role = computed(() => auth.state.user?.role || '')
const roleLabel = computed(() => ROLE_LABELS[role.value] || 'Account')
const isStudent = computed(() => role.value === 'STUDENT')
const firstName = computed(() => {
  const name = auth.displayName.value || 'there'
  if (role.value === 'STUDENT') return name.split(/\s+/)[0]
  return name
})

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 12) return 'Good morning'
  if (hour < 18) return 'Good afternoon'
  return 'Good evening'
})

const subtitle = computed(() => {
  if (role.value === 'ADMIN') return 'You have a full view of accounts, evaluation rules, scores and rankings.'
  if (role.value === 'ADVISOR') return 'Review the applications and scores for the classes assigned to you.'
  if (role.value === 'CLASS_REP') return 'Keep your class moving through the first tier of the review workflow.'
  return 'Track your applications, understand your score and stay ready for the next review step.'
})

const quickActions = computed(() => {
  if (role.value === 'ADMIN') {
    return [
      { label: 'Review rules', path: '/admin/categories', primary: true },
      { label: 'Manage users', path: '/admin/users' },
      { label: 'Open rankings', path: '/rankings' }
    ]
  }
  if (role.value === 'ADVISOR') {
    return [
      { label: 'Second-tier queue', path: '/reviews/second', primary: true },
      { label: 'Enter scores', path: '/scores' },
      { label: 'View rankings', path: '/rankings' }
    ]
  }
  if (role.value === 'CLASS_REP') {
    return [{ label: 'Open first-tier queue', path: '/reviews/first', primary: true }]
  }
  return [
    { label: 'New application', path: '/student/applications', primary: true },
    { label: 'My evaluation', path: '/student/evaluation' }
  ]
})

const actionAlert = computed(() => {
  if (!stats.value) return ''
  if (role.value === 'CLASS_REP' && stats.value.pendingFirst > 0) {
    return `${stats.value.pendingFirst} application(s) in your class are waiting for first-tier review.`
  }
  if (role.value === 'ADVISOR' && stats.value.pendingSecond > 0) {
    return `${stats.value.pendingSecond} application(s) in your assigned classes are waiting for second-tier review.`
  }
  if (role.value === 'STUDENT' && (stats.value.pendingFirst + stats.value.pendingSecond) > 0) {
    return `${stats.value.pendingFirst + stats.value.pendingSecond} of your application(s) are still in review.`
  }
  return ''
})

const actionAlertType = computed(() => (role.value === 'STUDENT' ? 'info' : 'warning'))

const cards = computed(() => {
  if (!stats.value) return []
  const s = stats.value
  if (isStudent.value) {
    return [
      { label: 'My applications', value: s.applicationCount, sub: 'Total submissions', icon: 'Tickets', tone: 'blue' },
      { label: 'Awaiting first tier', value: s.pendingFirst, sub: 'Class representative queue', icon: 'Clock', tone: 'amber' },
      { label: 'Awaiting second tier', value: s.pendingSecond, sub: 'Advisor queue', icon: 'Hourglass', tone: 'violet' },
      { label: 'Approved', value: s.approved, sub: 'Bonus points counted', icon: 'CircleCheck', tone: 'green' },
      { label: 'Total score', value: formatPoints(myScore.value?.totalScore), sub: 'Base + bonus − deductions', icon: 'DataAnalysis', tone: 'gold' },
      { label: 'Class rank', value: myScore.value?.classRank ?? '—', sub: `Class size ${myScore.value?.classSize ?? '—'}`, icon: 'Trophy', tone: 'teal' },
      { label: 'Major rank', value: myScore.value?.majorRank ?? '—', sub: `Major size ${myScore.value?.majorSize ?? '—'}`, icon: 'Medal', tone: 'orange' }
    ]
  }
  if (role.value === 'ADMIN' || role.value === 'ADVISOR') {
    return [
      { label: 'Students', value: s.studentCount, sub: `${s.classCount} class(es) in scope`, icon: 'User', tone: 'blue' },
      { label: 'Applications', value: s.applicationCount, sub: 'All statuses', icon: 'Tickets', tone: 'teal' },
      { label: 'Pending first tier', value: s.pendingFirst, sub: 'Class representative review', icon: 'Clock', tone: 'amber' },
      { label: 'Pending second tier', value: s.pendingSecond, sub: 'Advisor review', icon: 'Hourglass', tone: 'violet' },
      { label: 'Approved', value: s.approved, sub: 'Counted bonus records', icon: 'CircleCheck', tone: 'green' },
      { label: 'Average total', value: formatPoints(s.averageTotal), sub: `Highest ${formatPoints(s.highestTotal)}`, icon: 'DataAnalysis', tone: 'gold' }
    ]
  }
  return [
    { label: 'Students', value: s.studentCount, sub: 'In my class', icon: 'User', tone: 'blue' },
    { label: 'Applications', value: s.applicationCount, sub: 'For my class', icon: 'Tickets', tone: 'teal' },
    { label: 'Pending first tier', value: s.pendingFirst, sub: 'Awaiting my review', icon: 'Clock', tone: 'amber' },
    { label: 'Pending second tier', value: s.pendingSecond, sub: 'With the advisor', icon: 'Hourglass', tone: 'violet' },
    { label: 'Approved', value: s.approved, sub: 'Completed applications', icon: 'CircleCheck', tone: 'green' },
    { label: 'Returned', value: s.returned, sub: 'Waiting for student revision', icon: 'RefreshLeft', tone: 'orange' }
  ]
})

const showClassAverageChart = computed(() => {
  return (role.value === 'ADMIN' || role.value === 'ADVISOR') && (stats.value?.classAverages?.length > 0)
})

const statusOption = computed(() => statusChartOption(stats.value?.statusDistribution || []))
const averageOption = computed(() => classAverageChartOption(stats.value?.classAverages || []))

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    stats.value = await http.get('/stats/overview')
    if (isStudent.value) {
      myScore.value = await http.get('/scores/my')
    }
  } catch (error) {
    loadError.value = errorMessage(error, 'Could not load the dashboard.')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.dashboard-page {
  max-width: 1500px;
  margin: 0 auto;
}

.welcome-card {
  position: relative;
  overflow: hidden;
  display: flex;
  justify-content: space-between;
  gap: 30px;
  padding: 30px 32px;
  border-radius: 18px;
  color: #e7f0f8;
  background:
    radial-gradient(circle at 90% 10%, rgba(215, 170, 82, 0.20), transparent 35%),
    linear-gradient(120deg, #142c46, #1e4a70 62%, #265a84);
  box-shadow: 0 18px 50px rgba(20, 44, 70, 0.22);
}

.welcome-copy {
  max-width: 640px;
}

.welcome-eyebrow {
  color: #e7c077;
  font-size: 11px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.15em;
}

.welcome-card h2 {
  margin: 12px 0 8px;
  font-size: clamp(28px, 3vw, 38px);
  letter-spacing: -0.04em;
  font-weight: 700;
  color: #fff;
}

.welcome-card p {
  margin: 0;
  color: #b4cadc;
  font-size: 14px;
  line-height: 1.6;
}

.welcome-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 22px;
}

.welcome-actions .el-button {
  border-color: rgba(255, 255, 255, 0.18);
  background: rgba(255, 255, 255, 0.07);
  color: #edf5fb;
}

.welcome-actions .el-button:hover {
  background: rgba(255, 255, 255, 0.13);
  border-color: rgba(255, 255, 255, 0.28);
}

.welcome-actions .el-button--primary {
  background: #d7aa52;
  border-color: #d7aa52;
  color: #1a3148;
}

.welcome-actions .el-button--primary:hover {
  background: #e5bb67;
  border-color: #e5bb67;
}

.welcome-art {
  position: relative;
  width: 300px;
  flex: 0 0 300px;
  min-height: 150px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: flex-end;
  gap: 16px;
}

.art-ring {
  position: absolute;
  width: 190px;
  height: 190px;
  right: -55px;
  top: -65px;
  border: 1px solid rgba(215, 170, 82, 0.25);
  border-radius: 50%;
}

.art-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.09);
  border: 1px solid rgba(255, 255, 255, 0.13);
  backdrop-filter: blur(8px);
}

.art-icon {
  width: 37px;
  height: 37px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #f0ca7d;
  background: rgba(215, 170, 82, 0.16);
  font-size: 19px;
}

.art-card div:last-child {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.art-card span {
  color: #a8c0d5;
  font-size: 10px;
  text-transform: uppercase;
  letter-spacing: 0.09em;
}

.art-card strong {
  color: #f5f9fd;
  font-size: 12px;
}

.art-caption {
  color: #8aa6be;
  font-size: 11px;
  letter-spacing: 0.03em;
}

.dashboard-alert {
  margin-top: 18px;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(320px, 0.75fr);
  gap: 18px;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.panel-head h3 {
  margin: 0;
}

.panel-head p {
  margin: 5px 0 8px;
  color: #8a99a8;
  font-size: 12px;
  line-height: 1.45;
}

.panel :deep(.el-tag) {
  flex: 0 0 auto;
}

.workflow-card {
  min-height: 285px;
}

.workflow-steps {
  display: grid;
  gap: 12px;
  margin-top: 8px;
}

.workflow-step {
  display: flex;
  gap: 12px;
}

.step-number {
  font-size: 11px;
  font-weight: 700;
  color: #b08d57;
  padding-top: 2px;
  min-width: 22px;
}

.workflow-step strong {
  color: #1c3a55;
  font-size: 13px;
}

.workflow-step p {
  margin: 4px 0 0;
  color: #7e8e9f;
  font-size: 11px;
  line-height: 1.5;
}

.score-panel {
  min-height: 320px;
}

.score-equation {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 18px;
  flex-wrap: wrap;
}

.score-cell {
  flex: 1;
  min-width: 120px;
  padding: 15px 16px;
  border-radius: 12px;
  background: #f5f8fb;
  border: 1px solid #e8eff6;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.score-cell span {
  color: #7e8fa0;
  font-size: 11px;
}

.score-cell strong {
  color: #1b3650;
  font-size: 24px;
  letter-spacing: -0.03em;
}

.score-cell.positive strong {
  color: #2c7a62;
}

.score-cell.negative strong {
  color: #b35a4f;
}

.score-cell.total {
  background: linear-gradient(135deg, #17324d, #2b5d87);
  border-color: transparent;
}

.score-cell.total span {
  color: #a9c2d8;
}

.score-cell.total strong {
  color: #f2cb7d;
}

.equation-symbol {
  color: #9eacba;
  font-size: 20px;
  font-weight: 700;
  flex: 0 0 auto;
}

.rank-strip {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed #e3ebf3;
}

.rank-strip div {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.rank-strip span {
  color: #8a99a8;
  font-size: 11px;
}

.rank-strip strong {
  color: #1b3650;
  font-size: 20px;
  letter-spacing: -0.03em;
}

.rank-strip small {
  color: #9aa8b6;
  font-size: 11px;
  font-weight: 500;
}

.metric-icon.blue { background: #eaf2fa; color: #2e5f8a; }
.metric-icon.amber { background: #fff6e6; color: #b6822e; }
.metric-icon.violet { background: #f1edfa; color: #7455a0; }
.metric-icon.green { background: #eaf6f0; color: #2e7b62; }
.metric-icon.gold { background: #fbf5e9; color: #a77d2f; }
.metric-icon.teal { background: #e8f5f3; color: #2d7f77; }
.metric-icon.orange { background: #fdf0e8; color: #b6643a; }

@media (max-width: 1100px) {
  .welcome-art {
    display: none;
  }

  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .welcome-card {
    padding: 24px 22px;
  }

  .rank-strip {
    grid-template-columns: repeat(2, 1fr);
  }

  .score-equation {
    align-items: stretch;
  }

  .equation-symbol {
    display: none;
  }

  .score-cell {
    flex-basis: 45%;
  }
}
</style>

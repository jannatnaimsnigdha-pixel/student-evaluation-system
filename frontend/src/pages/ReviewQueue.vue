<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>{{ isFirst ? 'First-tier review' : 'Second-tier review' }}</h2>
        <p v-if="isFirst">Review applications submitted by students in your class and approve, reject or return them with comments.</p>
        <p v-else>Review applications approved by class representatives, confirm the final points and use batch actions when appropriate.</p>
      </div>
    </div>

    <div class="surface-card panel">
      <el-tabs v-model="statusFilter" class="queue-tabs">
        <el-tab-pane label="All" name="ALL" />
        <el-tab-pane :label="`Pending first (${counts.PENDING_FIRST})`" name="PENDING_FIRST" />
        <el-tab-pane :label="`Pending second (${counts.PENDING_SECOND})`" name="PENDING_SECOND" />
        <el-tab-pane :label="`Approved (${counts.APPROVED})`" name="APPROVED" />
        <el-tab-pane :label="`Returned (${counts.RETURNED})`" name="RETURNED" />
        <el-tab-pane :label="`Rejected (${counts.REJECTED})`" name="REJECTED" />
      </el-tabs>

      <div class="toolbar queue-toolbar">
        <template v-if="isSecond">
          <span class="muted">{{ selectedRows.length }} selected</span>
          <el-button type="success" plain :disabled="!selectedRows.length" @click="batchDecision('APPROVE')">
            <el-icon><CircleCheck /></el-icon> Batch approve
          </el-button>
          <el-button type="warning" plain :disabled="!selectedRows.length" @click="batchDecision('RETURN')">
            <el-icon><RefreshLeft /></el-icon> Batch return
          </el-button>
          <el-button type="danger" plain :disabled="!selectedRows.length" @click="batchDecision('REJECT')">
            <el-icon><CircleClose /></el-icon> Batch reject
          </el-button>
        </template>
        <div class="toolbar-spacer"></div>
        <el-button :loading="loading" @click="loadRows"><el-icon><Refresh /></el-icon> Refresh</el-button>
      </div>

      <el-table ref="tableRef" v-loading="loading" :data="filteredRows" row-key="id" empty-text="No applications in this queue" @selection-change="handleSelectionChange">
        <el-table-column v-if="isSecond" type="selection" width="48" :selectable="batchSelectable" />
        <el-table-column label="Student" min-width="200">
          <template #default="{ row }">
            <strong class="student-name">{{ row.studentName }}</strong>
            <div class="sub-line">{{ row.studentNo }} &middot; {{ row.className }}</div>
          </template>
        </el-table-column>
        <el-table-column label="Application" min-width="250">
          <template #default="{ row }">
            <strong class="app-title">{{ row.title }}</strong>
            <div class="sub-line">{{ row.categoryName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="Points" width="130">
          <template #default="{ row }">
            <div class="points-cell">
              <strong>{{ formatPoints(row.requestedPoints) }}</strong>
              <span v-if="row.finalPoints !== null">final {{ formatPoints(row.finalPoints) }}</span>
              <span v-else>requested</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Status" width="200">
          <template #default="{ row }">
            <el-tag :type="STATUS_TAG_TYPES[row.status]" effect="light">{{ STATUS_LABELS[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Submitted" width="170">
          <template #default="{ row }">{{ formatDateTime(row.submittedAt) }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="105" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openReview(row)">
              {{ canActOn(row) ? 'Review' : 'View' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="reviewDialog" title="Application review" width="860px" top="5vh" destroy-on-close>
      <div v-if="reviewLoading"><el-skeleton :rows="8" animated /></div>
      <template v-else-if="detail">
        <div class="review-head">
          <div>
            <h3>{{ detail.title }}</h3>
            <p>{{ detail.studentName }} &middot; {{ detail.studentNo }} &middot; {{ detail.className }} &middot; {{ detail.majorName }}</p>
          </div>
          <el-tag :type="STATUS_TAG_TYPES[detail.status]" effect="light" size="large">{{ STATUS_LABELS[detail.status] }}</el-tag>
        </div>

        <el-descriptions :column="2" border>
          <el-descriptions-item label="Category">{{ detail.categoryName }}</el-descriptions-item>
          <el-descriptions-item label="Requested points">{{ formatPoints(detail.requestedPoints) }}</el-descriptions-item>
          <el-descriptions-item label="Final points">{{ formatPoints(detail.finalPoints) }}</el-descriptions-item>
          <el-descriptions-item label="Submitted">{{ formatDateTime(detail.submittedAt) }}</el-descriptions-item>
        </el-descriptions>

        <div class="review-section">
          <h4>Description</h4>
          <p class="review-description">{{ detail.description }}</p>
        </div>

        <div class="review-section">
          <h4>Supporting attachments</h4>
          <div v-if="detail.attachments.length" class="attachment-list">
            <div v-for="file in detail.attachments" :key="file.id" class="attachment-item">
              <el-icon><Paperclip /></el-icon>
              <div class="attachment-copy">
                <strong>{{ file.originalFileName }}</strong>
                <span>{{ formatFileSize(file.sizeBytes) }}</span>
              </div>
              <el-button text type="primary" @click="downloadAttachment(file)">Download</el-button>
            </div>
          </div>
          <el-empty v-else description="No attachments" :image-size="55" />
        </div>

        <div v-if="detail.firstComment || detail.secondComment" class="review-section">
          <h4>Existing review comments</h4>
          <div v-if="detail.firstComment" class="comment-card">
            <span class="comment-role">First tier &middot; {{ detail.firstReviewerName || '—' }}</span>
            <p>{{ detail.firstComment }}</p>
          </div>
          <div v-if="detail.secondComment" class="comment-card second">
            <span class="comment-role">Second tier &middot; {{ detail.secondReviewerName || '—' }}</span>
            <p>{{ detail.secondComment }}</p>
          </div>
        </div>

        <div class="review-section">
          <h4>Review history</h4>
          <el-timeline v-if="detail.history?.length">
            <el-timeline-item v-for="item in detail.history" :key="item.id" :timestamp="formatDateTime(item.createdAt)"
                              :type="timelineType(item.action)" placement="top">
              <div class="timeline-content">
                <strong>{{ REVIEW_ACTION_LABELS[item.action] }}</strong>
                <span v-if="item.comment">{{ item.comment }}</span>
                <small>by {{ item.reviewerName }}</small>
              </div>
            </el-timeline-item>
          </el-timeline>
        </div>

        <div v-if="canAct" class="decision-box">
          <h4>{{ isFirst ? 'First-tier decision' : 'Second-tier decision' }}</h4>
          <el-form label-position="top">
            <el-form-item label="Decision">
              <el-radio-group v-model="decision">
                <el-radio-button value="APPROVE">Approve</el-radio-button>
                <el-radio-button value="REJECT">Reject</el-radio-button>
                <el-radio-button value="RETURN">Return for revision</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item v-if="isSecond && decision === 'APPROVE'" label="Final bonus points">
              <el-input-number v-model="finalPoints" :min="0.01" :max="99999" :precision="2" :step="0.5" style="width: 190px" />
              <span class="field-hint">Confirmed points may differ from the student's request.</span>
            </el-form-item>
            <el-form-item label="Comment">
              <el-input v-model="comment" type="textarea" :rows="3" maxlength="500" show-word-limit
                        :placeholder="decision === 'APPROVE' ? 'Optional note for the student and reviewers' : 'A comment is required for reject or return'" />
            </el-form-item>
          </el-form>
        </div>
        <el-alert v-else type="info" :closable="false" show-icon class="review-section"
                  :title="`This application is currently ${STATUS_LABELS[detail.status].toLowerCase()} and cannot be decided at this stage.`" />
      </template>

      <template #footer>
        <el-button @click="reviewDialog = false">Close</el-button>
        <el-button v-if="canAct" type="primary" :loading="submitting" @click="submitReview">
          Submit {{ isFirst ? 'first-tier' : 'second-tier' }} decision
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http, { errorMessage } from '@/api/http'
import { downloadAuthenticated } from '@/api/download'
import {
  REVIEW_ACTION_LABELS,
  STATUS_LABELS,
  STATUS_TAG_TYPES,
  formatDateTime,
  formatFileSize,
  formatPoints
} from '@/constants'

const props = defineProps({
  tier: { type: String, required: true }
})

const isFirst = computed(() => props.tier === 'first')
const isSecond = computed(() => props.tier === 'second')
const rows = ref([])
const loading = ref(false)
const statusFilter = ref(isFirst.value ? 'PENDING_FIRST' : 'PENDING_SECOND')
const selectedRows = ref([])
const tableRef = ref()

const reviewDialog = ref(false)
const reviewLoading = ref(false)
const detail = ref(null)
const decision = ref('APPROVE')
const finalPoints = ref(null)
const comment = ref('')
const submitting = ref(false)

const counts = computed(() => {
  const result = { PENDING_FIRST: 0, PENDING_SECOND: 0, APPROVED: 0, REJECTED: 0, RETURNED: 0 }
  rows.value.forEach((row) => {
    if (result[row.status] !== undefined) result[row.status] += 1
  })
  return result
})

const filteredRows = computed(() => {
  return statusFilter.value === 'ALL' ? rows.value : rows.value.filter((row) => row.status === statusFilter.value)
})

const canAct = computed(() => {
  if (!detail.value) return false
  return isFirst.value ? detail.value.canFirstReview : detail.value.canSecondReview
})

function canActOn(row) {
  if (isFirst.value) return row.status === 'PENDING_FIRST'
  return row.status === 'PENDING_SECOND'
}

function batchSelectable(row) {
  return row.status === 'PENDING_SECOND'
}

function timelineType(action) {
  if (action.includes('APPROVE')) return 'success'
  if (action.includes('REJECT')) return 'danger'
  if (action.includes('RETURN')) return 'warning'
  return 'primary'
}

function handleSelectionChange(selection) {
  selectedRows.value = selection
}

watch(statusFilter, () => {
  selectedRows.value = []
  tableRef.value?.clearSelection()
})

async function loadRows() {
  loading.value = true
  try {
    rows.value = await http.get(`/reviews/${props.tier}`)
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load the review queue'))
  } finally {
    loading.value = false
  }
}

async function openReview(row) {
  reviewDialog.value = true
  reviewLoading.value = true
  detail.value = null
  decision.value = 'APPROVE'
  finalPoints.value = Number(row.requestedPoints)
  comment.value = ''
  try {
    detail.value = await http.get(`/applications/${row.id}`)
    finalPoints.value = Number(detail.value.requestedPoints)
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load the application'))
    reviewDialog.value = false
  } finally {
    reviewLoading.value = false
  }
}

async function submitReview() {
  if (!detail.value || !canAct.value) return
  if (decision.value !== 'APPROVE' && !comment.value.trim()) {
    ElMessage.warning('Enter a comment for a rejection or return')
    return
  }
  if (isSecond.value && decision.value === 'APPROVE' && (finalPoints.value === null || finalPoints.value === undefined)) {
    ElMessage.warning('Enter the final bonus points')
    return
  }
  submitting.value = true
  try {
    const url = `/reviews/${detail.value.id}/${isFirst.value ? 'first' : 'second'}`
    const payload = {
      decision: decision.value,
      comment: comment.value.trim() || null
    }
    if (isSecond.value) {
      payload.finalPoints = decision.value === 'APPROVE' ? Number(finalPoints.value).toFixed(2) : null
    }
    await http.post(url, payload)
    ElMessage.success('Review submitted')
    reviewDialog.value = false
    await loadRows()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not submit the review'))
  } finally {
    submitting.value = false
  }
}

async function batchDecision(decisionValue) {
  if (!selectedRows.value.length) return
  let batchComment = null
  const actionLabel = decisionValue === 'APPROVE' ? 'approve' : decisionValue === 'REJECT' ? 'reject' : 'return'
  if (decisionValue === 'APPROVE') {
    try {
      await ElMessageBox.confirm(
        `Approve ${selectedRows.value.length} application(s) using each student's requested points?`,
        'Batch approve',
        { type: 'warning', confirmButtonText: 'Approve all' }
      )
    } catch {
      return
    }
  } else {
    try {
      const result = await ElMessageBox.prompt(
        `A comment is required to ${actionLabel} all selected applications.`,
        `Batch ${actionLabel}`,
        {
          confirmButtonText: `Batch ${actionLabel}`,
          inputType: 'textarea',
          inputPlaceholder: 'Review comment',
          inputValidator: (value) => (value && value.trim() ? true : 'Enter a comment')
        }
      )
      batchComment = result.value.trim()
    } catch {
      return
    }
  }
  try {
    const result = await http.post('/reviews/batch/second', {
      applicationIds: selectedRows.value.map((row) => row.id),
      decision: decisionValue,
      comment: batchComment
    })
    ElMessage.success(result.message || 'Batch review completed')
    tableRef.value?.clearSelection()
    selectedRows.value = []
    await loadRows()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not complete the batch review'))
  }
}

async function downloadAttachment(file) {
  try {
    await downloadAuthenticated(file.downloadUrl.replace(/^\/api/, ''), file.originalFileName)
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not download the attachment'))
  }
}

onMounted(loadRows)
</script>

<style scoped>
.queue-tabs {
  margin-top: -10px;
}

.queue-toolbar {
  min-height: 34px;
}

.student-name,
.app-title {
  color: #1a3650;
  font-size: 13px;
}

.sub-line {
  margin-top: 3px;
  color: #8a99a8;
  font-size: 11px;
}

.points-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.points-cell strong {
  color: #1b3650;
  font-size: 14px;
}

.points-cell span {
  color: #94a2b0;
  font-size: 10px;
}

.review-head {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 18px;
}

.review-head h3 {
  margin: 0;
  color: #17324d;
  font-size: 20px;
}

.review-head p {
  margin: 5px 0 0;
  color: #8796a6;
  font-size: 12px;
}

.review-section {
  margin-top: 20px;
}

.review-section h4 {
  margin: 0 0 10px;
  color: #1c3a55;
  font-size: 13px;
}

.review-description {
  margin: 0;
  padding: 13px 15px;
  border-radius: 10px;
  background: #f7fafc;
  border: 1px solid #e9f0f6;
  color: #546a80;
  font-size: 13px;
  line-height: 1.65;
  white-space: pre-wrap;
}

.attachment-list {
  display: grid;
  gap: 8px;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border: 1px solid #e9f0f6;
  border-radius: 10px;
  background: #fbfdff;
}

.attachment-item > .el-icon {
  color: #b08d57;
  font-size: 17px;
}

.attachment-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0;
}

.attachment-copy strong {
  color: #28445e;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.attachment-copy span {
  color: #93a1af;
  font-size: 10px;
}

.comment-card {
  padding: 12px 14px;
  margin-bottom: 9px;
  border-left: 3px solid #d7aa52;
  border-radius: 0 8px 8px 0;
  background: #fdf8ef;
}

.comment-card.second {
  border-left-color: #4e9a8f;
  background: #f1faf8;
}

.comment-role {
  color: #8c6e37;
  font-size: 10px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.06em;
}

.comment-card.second .comment-role {
  color: #38766d;
}

.comment-card p {
  margin: 6px 0 0;
  color: #546677;
  font-size: 12px;
  line-height: 1.55;
}

.timeline-content {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.timeline-content strong {
  color: #1b3650;
  font-size: 12px;
}

.timeline-content span {
  color: #6e8092;
  font-size: 11px;
}

.timeline-content small {
  color: #99a6b3;
  font-size: 10px;
}

.decision-box {
  margin-top: 22px;
  padding: 18px 20px 4px;
  border-radius: 12px;
  background: #f8fbfe;
  border: 1px solid #e5edf6;
}

.decision-box h4 {
  margin: 0 0 14px;
  color: #1c3a55;
  font-size: 14px;
}

.field-hint {
  margin-left: 12px;
  color: #8a99a8;
  font-size: 11px;
}

@media (max-width: 760px) {
  .review-head {
    flex-direction: column;
  }
}
</style>

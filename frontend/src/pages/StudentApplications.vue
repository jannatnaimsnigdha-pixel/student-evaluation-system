<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>My applications</h2>
        <p>Submit bonus-point applications, upload supporting documents and follow every review step.</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon class="el-icon--left"><Plus /></el-icon> New application
      </el-button>
    </div>

    <div class="surface-card panel">
      <el-tabs v-model="statusFilter" class="status-tabs">
        <el-tab-pane label="All" name="ALL" />
        <el-tab-pane :label="`Pending first (${counts.PENDING_FIRST})`" name="PENDING_FIRST" />
        <el-tab-pane :label="`Pending second (${counts.PENDING_SECOND})`" name="PENDING_SECOND" />
        <el-tab-pane :label="`Approved (${counts.APPROVED})`" name="APPROVED" />
        <el-tab-pane :label="`Returned (${counts.RETURNED})`" name="RETURNED" />
        <el-tab-pane :label="`Rejected (${counts.REJECTED})`" name="REJECTED" />
      </el-tabs>

      <div class="toolbar">
        <span class="muted">Use “Edit &amp; resubmit” when an application is returned for revision.</span>
        <div class="toolbar-spacer"></div>
        <el-button :loading="loading" @click="loadRows"><el-icon><Refresh /></el-icon> Refresh</el-button>
      </div>

      <el-table v-loading="loading" :data="filteredRows" empty-text="No applications yet">
        <el-table-column prop="title" label="Application" min-width="240">
          <template #default="{ row }">
            <strong class="app-title">{{ row.title }}</strong>
            <div class="app-meta">{{ row.categoryName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="Status" width="200">
          <template #default="{ row }">
            <el-tag :type="STATUS_TAG_TYPES[row.status]" effect="light">{{ STATUS_LABELS[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Requested" width="105" align="right">
          <template #default="{ row }">{{ formatPoints(row.requestedPoints) }}</template>
        </el-table-column>
        <el-table-column label="Final" width="95" align="right">
          <template #default="{ row }">{{ formatPoints(row.finalPoints) }}</template>
        </el-table-column>
        <el-table-column label="Attachments" width="110" align="center">
          <template #default="{ row }">
            <el-tag type="info" effect="plain">{{ row.attachmentCount }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Submitted" width="175">
          <template #default="{ row }">{{ formatDateTime(row.submittedAt) }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="175" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">View</el-button>
            <el-button v-if="row.status === 'RETURNED'" link type="warning" @click="openEdit(row)">Edit &amp; resubmit</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="detailDialog" title="Application detail" width="820px" top="6vh" destroy-on-close>
      <div v-if="detailLoading"><el-skeleton :rows="8" animated /></div>
      <template v-else-if="detail">
        <div class="detail-top">
          <div>
            <h3>{{ detail.title }}</h3>
            <p>{{ detail.categoryName }} &middot; {{ detail.className }} &middot; {{ detail.majorName }}</p>
          </div>
          <el-tag :type="STATUS_TAG_TYPES[detail.status]" effect="light" size="large">{{ STATUS_LABELS[detail.status] }}</el-tag>
        </div>

        <el-descriptions :column="2" border>
          <el-descriptions-item label="Requested points">{{ formatPoints(detail.requestedPoints) }}</el-descriptions-item>
          <el-descriptions-item label="Final points">{{ formatPoints(detail.finalPoints) }}</el-descriptions-item>
          <el-descriptions-item label="Submitted">{{ formatDateTime(detail.submittedAt) }}</el-descriptions-item>
          <el-descriptions-item label="Last updated">{{ formatDateTime(detail.updatedAt) }}</el-descriptions-item>
          <el-descriptions-item label="Student">{{ detail.studentName }} ({{ detail.studentNo }})</el-descriptions-item>
          <el-descriptions-item label="Category type">{{ detail.categoryType === 'BONUS' ? 'Bonus' : 'Deduction' }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-section">
          <h4>Description</h4>
          <p class="detail-description">{{ detail.description }}</p>
        </div>

        <div class="detail-section">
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
          <el-empty v-else description="No attachments" :image-size="60" />
        </div>

        <div v-if="detail.firstComment || detail.secondComment" class="detail-section">
          <h4>Review comments</h4>
          <div v-if="detail.firstComment" class="comment-card">
            <span class="comment-role">First-tier reviewer &middot; {{ detail.firstReviewerName || '—' }}</span>
            <p>{{ detail.firstComment }}</p>
          </div>
          <div v-if="detail.secondComment" class="comment-card second">
            <span class="comment-role">Second-tier reviewer &middot; {{ detail.secondReviewerName || '—' }}</span>
            <p>{{ detail.secondComment }}</p>
          </div>
        </div>

        <div class="detail-section">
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
          <el-empty v-else description="No history records" :image-size="60" />
        </div>
      </template>
      <template #footer>
        <el-button @click="detailDialog = false">Close</el-button>
        <el-button v-if="detail?.status === 'RETURNED'" type="warning" @click="editFromDetail">Edit &amp; resubmit</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="formDialog" :title="editingId ? 'Edit and resubmit application' : 'New bonus application'" width="680px" top="5vh" destroy-on-close>
      <el-alert v-if="editingId && detail?.status === 'RETURNED'" type="warning" :closable="false" show-icon
                :title="returnComment || 'This application was returned for revision. Update it and resubmit.'" class="return-alert" />
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="130px">
        <el-form-item label="Category" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="Select a bonus category" style="width: 100%" @change="onCategoryChange">
            <el-option v-for="item in categoryOptions" :key="item.id" :label="`${item.name} (max ${formatPoints(item.maxPoints)})`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Title" prop="title">
          <el-input v-model="form.title" maxlength="150" placeholder="Short summary, e.g. Regional Programming Contest" />
        </el-form-item>
        <el-form-item label="Description" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="1000" show-word-limit placeholder="Describe the activity and your contribution" />
        </el-form-item>
        <el-form-item label="Requested points" prop="requestedPoints">
          <el-input-number v-model="form.requestedPoints" :min="0.01" :max="99999" :precision="2" :step="0.5" style="width: 180px" />
          <span v-if="selectedCategory" class="field-hint">Maximum for this category: {{ formatPoints(selectedCategory.maxPoints) }}</span>
        </el-form-item>

        <el-form-item v-if="editingId && existingAttachments.length" label="Current files">
          <div class="existing-files">
            <div v-for="file in existingAttachments" :key="file.id" class="existing-file">
              <el-icon><Paperclip /></el-icon>
              <span>{{ file.originalFileName }}</span>
              <el-button link type="danger" :loading="removingId === file.id" @click="removeExisting(file)">Remove</el-button>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="Add attachments">
          <el-upload
            v-model:file-list="uploadFiles"
            action="#"
            :auto-upload="false"
            multiple
            accept=".pdf,.png,.jpg,.jpeg"
            drag
            class="upload-box"
          >
            <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
            <div class="el-upload__text">Drop files here or <em>click to select</em></div>
            <template #tip>
              <div class="el-upload__tip">PDF, PNG, JPG or JPEG, up to 5 MB each. Maximum 3 attachments in total.</div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formDialog = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">
          {{ editingId ? 'Resubmit application' : 'Submit application' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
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

const rows = ref([])
const categories = ref([])
const loading = ref(false)
const statusFilter = ref('ALL')

const detailDialog = ref(false)
const detailLoading = ref(false)
const detail = ref(null)
const detailId = ref(null)

const formDialog = ref(false)
const formRef = ref()
const saving = ref(false)
const editingId = ref(null)
const uploadFiles = ref([])
const existingAttachments = ref([])
const removingId = ref(null)
const form = reactive({
  categoryId: null,
  title: '',
  description: '',
  requestedPoints: 3
})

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

const categoryOptions = computed(() => {
  if (!editingId.value || !detail.value) return categories.value
  const exists = categories.value.some((item) => item.id === detail.value.categoryId)
  if (exists) return categories.value
  return [...categories.value, {
    id: detail.value.categoryId,
    name: `${detail.value.categoryName} (inactive)`,
    maxPoints: detail.value.requestedPoints
  }]
})

const selectedCategory = computed(() => categoryOptions.value.find((item) => item.id === form.categoryId))

const returnComment = computed(() => {
  if (!detail.value) return ''
  return detail.value.secondComment || detail.value.firstComment || ''
})

const formRules = {
  categoryId: [{ required: true, message: 'Select a category', trigger: 'change' }],
  title: [{ required: true, message: 'Title is required', trigger: 'blur' }],
  description: [{ required: true, message: 'Description is required', trigger: 'blur' }],
  requestedPoints: [{ required: true, message: 'Enter requested points', trigger: 'change' }]
}

function timelineType(action) {
  if (action.includes('APPROVE')) return 'success'
  if (action.includes('REJECT')) return 'danger'
  if (action.includes('RETURN')) return 'warning'
  return 'primary'
}

async function loadRows() {
  loading.value = true
  try {
    rows.value = await http.get('/applications/my')
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load applications'))
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    categories.value = await http.get('/categories', { params: { type: 'BONUS' } })
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load bonus categories'))
  }
}

async function openDetail(id) {
  detailId.value = id
  detailDialog.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await http.get(`/applications/${id}`)
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load the application'))
    detailDialog.value = false
  } finally {
    detailLoading.value = false
  }
}

function resetForm() {
  editingId.value = null
  detail.value = null
  uploadFiles.value = []
  existingAttachments.value = []
  Object.assign(form, {
    categoryId: categories.value[0]?.id || null,
    title: '',
    description: '',
    requestedPoints: categories.value[0]?.defaultPoints ? Number(categories.value[0].defaultPoints) : 3
  })
}

function openCreate() {
  resetForm()
  formDialog.value = true
}

async function openEdit(row) {
  resetForm()
  editingId.value = row.id
  formDialog.value = true
  try {
    detail.value = await http.get(`/applications/${row.id}`)
    existingAttachments.value = [...detail.value.attachments]
    Object.assign(form, {
      categoryId: detail.value.categoryId,
      title: detail.value.title,
      description: detail.value.description,
      requestedPoints: Number(detail.value.requestedPoints)
    })
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load the application'))
    formDialog.value = false
  }
}

function editFromDetail() {
  if (!detail.value) return
  detailDialog.value = false
  openEdit({ id: detail.value.id })
}

function onCategoryChange() {
  const category = selectedCategory.value
  if (category?.defaultPoints !== undefined) {
    form.requestedPoints = Number(category.defaultPoints)
  }
}

async function removeExisting(file) {
  removingId.value = file.id
  try {
    detail.value = await http.delete(`/applications/${detail.value.id}/attachments/${file.id}`)
    existingAttachments.value = detail.value.attachments
    ElMessage.success('Attachment removed')
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not remove the attachment'))
  } finally {
    removingId.value = null
  }
}

async function submitForm() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  const totalAttachments = existingAttachments.value.length + uploadFiles.value.length
  if (totalAttachments === 0) {
    ElMessage.warning('At least one supporting attachment is required')
    return
  }
  if (totalAttachments > 3) {
    ElMessage.warning('At most 3 attachments are allowed')
    return
  }
  saving.value = true
  try {
    const formData = new FormData()
    formData.append('categoryId', form.categoryId)
    formData.append('title', form.title.trim())
    formData.append('description', form.description.trim())
    formData.append('requestedPoints', Number(form.requestedPoints).toFixed(2))
    uploadFiles.value.forEach((file) => {
      if (file.raw) formData.append('attachments', file.raw)
    })
    if (editingId.value) {
      await http.put(`/applications/${editingId.value}`, formData)
      ElMessage.success('Application resubmitted')
    } else {
      await http.post('/applications', formData)
      ElMessage.success('Application submitted')
    }
    formDialog.value = false
    await loadRows()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not submit the application'))
  } finally {
    saving.value = false
  }
}

async function downloadAttachment(file) {
  try {
    await downloadAuthenticated(file.downloadUrl.replace(/^\/api/, ''), file.originalFileName)
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not download the attachment'))
  }
}

onMounted(async () => {
  await Promise.all([loadCategories(), loadRows()])
})
</script>

<style scoped>
.status-tabs {
  margin-top: -10px;
}

.app-title {
  color: #1a3650;
  font-size: 13px;
}

.app-meta {
  margin-top: 3px;
  color: #8a99a8;
  font-size: 11px;
}

.detail-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
  margin-bottom: 18px;
}

.detail-top h3 {
  margin: 0;
  color: #17324d;
  font-size: 20px;
}

.detail-top p {
  margin: 5px 0 0;
  color: #8a99a8;
  font-size: 12px;
}

.detail-section {
  margin-top: 22px;
}

.detail-section h4 {
  margin: 0 0 10px;
  color: #1c3a55;
  font-size: 13px;
}

.detail-description {
  margin: 0;
  padding: 13px 15px;
  border-radius: 10px;
  background: #f7fafc;
  border: 1px solid #e9f0f6;
  color: #53697e;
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

.return-alert {
  margin-bottom: 18px;
}

.field-hint {
  margin-left: 12px;
  color: #8a99a8;
  font-size: 11px;
}

.existing-files {
  width: 100%;
  display: grid;
  gap: 7px;
}

.existing-file {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  border-radius: 8px;
  background: #f7fafc;
  border: 1px solid #e8eff6;
}

.existing-file > .el-icon {
  color: #b08d57;
}

.existing-file span {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #39546c;
  font-size: 12px;
}

.upload-box {
  width: 100%;
}

.upload-box :deep(.el-upload-dragger) {
  padding: 20px 12px;
  border-radius: 10px;
  background: #fbfdff;
}

.upload-box :deep(.el-icon--upload) {
  margin-bottom: 4px;
  font-size: 30px;
  color: #9ab2c8;
}

.upload-box :deep(.el-upload__tip) {
  color: #94a2b0;
  font-size: 10px;
}

@media (max-width: 760px) {
  .detail-top {
    flex-direction: column;
  }

  .field-hint {
    display: block;
    margin: 8px 0 0;
  }
}
</style>

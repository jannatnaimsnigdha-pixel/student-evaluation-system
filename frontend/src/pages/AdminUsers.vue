<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>User accounts</h2>
        <p>Maintain the four roles, link classes and advisors, and control account access.</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon class="el-icon--left"><Plus /></el-icon> Add user
      </el-button>
    </div>

    <div class="surface-card panel">
      <div class="toolbar">
        <el-select v-model="roleFilter" placeholder="All roles" clearable style="width: 190px">
          <el-option v-for="(label, value) in ROLE_LABELS" :key="value" :label="label" :value="value" />
        </el-select>
        <el-input v-model="keyword" clearable :prefix-icon="Search" placeholder="Search username, name, student no or email" style="max-width: 360px" />
        <div class="toolbar-spacer"></div>
        <span class="muted">{{ filteredRows.length }} account(s)</span>
      </div>

      <el-table v-loading="loading" :data="filteredRows" empty-text="No users found">
        <el-table-column label="Account" min-width="190">
          <template #default="{ row }">
            <div class="user-cell">
              <span class="avatar-badge">{{ initials(row.fullName) }}</span>
              <div>
                <strong>{{ row.fullName }}</strong>
                <small>{{ row.username }}</small>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Role" width="170">
          <template #default="{ row }">
            <el-tag :type="roleTag(row.role)" effect="plain">{{ ROLE_LABELS[row.role] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Teaching / class scope" min-width="210">
          <template #default="{ row }">{{ scopeLabel(row) }}</template>
        </el-table-column>
        <el-table-column prop="studentNo" label="Student number" width="150" />
        <el-table-column prop="email" label="Email" min-width="190" show-overflow-tooltip />
        <el-table-column label="Status" width="100">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'" effect="light">{{ row.enabled ? 'Active' : 'Disabled' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">Edit</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? 'Edit user account' : 'Add user account'" width="600px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="Username" prop="username">
              <el-input v-model="form.username" maxlength="50" :disabled="Boolean(editingId)" placeholder="e.g. student13" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Role" prop="role">
              <el-select v-model="form.role" style="width: 100%" :disabled="isEditingSelf">
                <el-option v-for="(label, value) in ROLE_LABELS" :key="value" :label="label" :value="value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="Full name" prop="fullName">
              <el-input v-model="form.fullName" maxlength="100" placeholder="Display name" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Email" prop="email">
              <el-input v-model="form.email" maxlength="150" placeholder="name@campus.edu" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item v-if="form.role === 'STUDENT' || form.role === 'CLASS_REP'" label="Class" prop="classId">
          <el-select v-model="form.classId" placeholder="Select a class" style="width: 100%">
            <el-option v-for="item in classes" :key="item.id" :label="`${item.name} (${item.code})`" :value="item.id" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="form.role === 'ADVISOR'" label="Advised classes" prop="advisedClassIds">
          <el-select v-model="form.advisedClassIds" multiple collapse-tags collapse-tags-tooltip placeholder="Select one or more classes" style="width: 100%">
            <el-option v-for="item in classes" :key="item.id" :label="`${item.name} (${item.code})`" :value="item.id" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="form.role === 'STUDENT' || form.role === 'CLASS_REP'" label="Student number" prop="studentNo">
          <el-input v-model="form.studentNo" maxlength="30" :placeholder="form.role === 'STUDENT' ? 'Required for student accounts' : 'Optional for class representatives'" />
        </el-form-item>

        <el-form-item :label="editingId ? 'Reset password' : 'Password'" prop="password">
          <el-input v-model="form.password" type="password" show-password autocomplete="new-password"
                    :placeholder="editingId ? 'Leave blank to keep the current password' : 'At least 8 characters'" />
        </el-form-item>

        <el-form-item label="Account enabled">
          <el-switch v-model="form.enabled" :disabled="isEditingSelf" />
        </el-form-item>

        <el-alert
          v-if="form.role === 'CLASS_REP'"
          type="info"
          :closable="false"
          show-icon
          title="A class can have only one active class representative."
        />
        <el-alert
          v-if="editingId && isEditingSelf"
          type="info"
          :closable="false"
          show-icon
          title="You cannot change your own role or disable your own account."
          class="self-note"
        />
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="save">Save account</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import http, { errorMessage } from '@/api/http'
import { useAuth } from '@/stores/auth'
import { ROLE_LABELS, initials } from '@/constants'

const auth = useAuth()
const rows = ref([])
const classes = ref([])
const loading = ref(false)
const keyword = ref('')
const roleFilter = ref('')
const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref()

const form = reactive({
  username: '',
  fullName: '',
  email: '',
  studentNo: '',
  role: 'STUDENT',
  classId: null,
  advisedClassIds: [],
  enabled: true,
  password: ''
})

const isEditingSelf = computed(() => editingId.value && editingId.value === auth.state.user?.id)

const roleTags = {
  ADMIN: 'danger',
  ADVISOR: 'warning',
  CLASS_REP: 'primary',
  STUDENT: 'success'
}

const rules = {
  username: [{ required: true, message: 'Username is required', trigger: 'blur' }],
  fullName: [{ required: true, message: 'Full name is required', trigger: 'blur' }],
  role: [{ required: true, message: 'Role is required', trigger: 'change' }],
  email: [{
    validator: (_rule, value, callback) => {
      if (!value || /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) callback()
      else callback(new Error('Enter a valid email address'))
    },
    trigger: 'blur'
  }],
  classId: [{
    validator: (_rule, value, callback) => {
      if ((form.role === 'STUDENT' || form.role === 'CLASS_REP') && !value) callback(new Error('Select a class'))
      else callback()
    },
    trigger: 'change'
  }],
  advisedClassIds: [{
    validator: (_rule, value, callback) => {
      if (form.role === 'ADVISOR' && (!value || value.length === 0)) callback(new Error('Select at least one class'))
      else callback()
    },
    trigger: 'change'
  }],
  studentNo: [{
    validator: (_rule, value, callback) => {
      if (form.role === 'STUDENT' && !value?.trim()) callback(new Error('Student number is required for students'))
      else callback()
    },
    trigger: 'blur'
  }],
  password: [{
    validator: (_rule, value, callback) => {
      const required = !editingId.value
      if (required && !value) callback(new Error('Password is required'))
      else if (value && (value.length < 8 || value.length > 72)) callback(new Error('Use 8 to 72 characters'))
      else callback()
    },
    trigger: 'blur'
  }]
}

const filteredRows = computed(() => {
  const term = keyword.value.trim().toLowerCase()
  return rows.value.filter((row) => {
    const roleMatch = !roleFilter.value || row.role === roleFilter.value
    const keyMatch = !term || [row.username, row.fullName, row.studentNo, row.email]
      .filter(Boolean)
      .some((value) => value.toLowerCase().includes(term))
    return roleMatch && keyMatch
  })
})

function roleTag(role) {
  return roleTags[role] || 'info'
}

function scopeLabel(row) {
  if (row.role === 'ADVISOR') return row.advisedClassNames?.length ? row.advisedClassNames.join(', ') : 'No classes assigned'
  if (row.role === 'STUDENT' || row.role === 'CLASS_REP') return row.className || 'No class assigned'
  return 'System-wide'
}

async function load() {
  loading.value = true
  try {
    ;[rows.value, classes.value] = await Promise.all([
      http.get('/admin/users'),
      http.get('/admin/classes')
    ])
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load user accounts'))
  } finally {
    loading.value = false
  }
}

function resetForm() {
  Object.assign(form, {
    username: '',
    fullName: '',
    email: '',
    studentNo: '',
    role: 'STUDENT',
    classId: classes.value[0]?.id || null,
    advisedClassIds: [],
    enabled: true,
    password: ''
  })
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    username: row.username,
    fullName: row.fullName,
    email: row.email || '',
    studentNo: row.studentNo || '',
    role: row.role,
    classId: row.classId || null,
    advisedClassIds: row.advisedClassIds ? Array.from(row.advisedClassIds) : [],
    enabled: row.enabled,
    password: ''
  })
  dialogVisible.value = true
}

async function save() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    const studentRole = form.role === 'STUDENT' || form.role === 'CLASS_REP'
    const payload = {
      fullName: form.fullName.trim(),
      email: form.email.trim(),
      studentNo: studentRole ? form.studentNo.trim() : null,
      role: form.role,
      classId: studentRole ? form.classId : null,
      advisedClassIds: form.role === 'ADVISOR' ? form.advisedClassIds : [],
      enabled: form.enabled
    }
    if (editingId.value) {
      if (form.password) payload.newPassword = form.password
      await http.put(`/admin/users/${editingId.value}`, payload)
    } else {
      await http.post('/admin/users', {
        ...payload,
        username: form.username.trim(),
        password: form.password
      })
    }
    ElMessage.success(editingId.value ? 'User account updated' : 'User account created')
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not save the user account'))
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-cell > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.user-cell strong {
  color: #1b3650;
  font-size: 13px;
}

.user-cell small {
  color: #8d9bab;
  font-size: 11px;
}

.self-note {
  margin-top: 10px;
}
</style>

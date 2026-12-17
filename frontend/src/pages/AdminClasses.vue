<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>Classes</h2>
        <p>Create the classes that students, class representatives and advisors are assigned to.</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon class="el-icon--left"><Plus /></el-icon> Add class
      </el-button>
    </div>

    <div class="surface-card panel">
      <div class="toolbar">
        <el-select v-model="majorFilter" placeholder="All majors" clearable style="width: 240px">
          <el-option v-for="major in majors" :key="major.id" :label="major.name" :value="major.id" />
        </el-select>
        <el-input v-model="keyword" placeholder="Filter by code or name" clearable :prefix-icon="Search" style="max-width: 300px" />
        <div class="toolbar-spacer"></div>
        <span class="muted">{{ filteredRows.length }} class(es)</span>
      </div>
      <el-table v-loading="loading" :data="filteredRows" empty-text="No classes yet">
        <el-table-column prop="code" label="Code" width="140" />
        <el-table-column prop="name" label="Class name" min-width="220" />
        <el-table-column prop="majorName" label="Major" min-width="200" />
        <el-table-column prop="studentCount" label="Students" width="110">
          <template #default="{ row }">
            <el-tag type="info" effect="plain">{{ row.studentCount }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">Edit</el-button>
            <el-button link type="danger" @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? 'Edit class' : 'Add class'" width="500px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="Major" prop="majorId">
          <el-select v-model="form.majorId" placeholder="Select a major" style="width: 100%">
            <el-option v-for="major in majors" :key="major.id" :label="major.name" :value="major.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Code" prop="code">
          <el-input v-model="form.code" maxlength="30" placeholder="e.g. CS-2023-1" />
        </el-form-item>
        <el-form-item label="Name" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="e.g. CS 2023 Class 1" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="save">Save class</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import http, { errorMessage } from '@/api/http'

const rows = ref([])
const majors = ref([])
const loading = ref(false)
const keyword = ref('')
const majorFilter = ref(null)
const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref()
const form = reactive({ majorId: null, code: '', name: '' })
const rules = {
  majorId: [{ required: true, message: 'Select a major', trigger: 'change' }],
  code: [{ required: true, message: 'Class code is required', trigger: 'blur' }],
  name: [{ required: true, message: 'Class name is required', trigger: 'blur' }]
}

const filteredRows = computed(() => {
  const term = keyword.value.trim().toLowerCase()
  return rows.value.filter((row) => {
    const majorMatch = !majorFilter.value || row.majorId === majorFilter.value
    const keyMatch = !term || row.code.toLowerCase().includes(term) || row.name.toLowerCase().includes(term)
    return majorMatch && keyMatch
  })
})

async function load() {
  loading.value = true
  try {
    ;[rows.value, majors.value] = await Promise.all([
      http.get('/admin/classes'),
      http.get('/admin/majors')
    ])
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load classes'))
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  form.majorId = majors.value[0]?.id || null
  form.code = ''
  form.name = ''
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.majorId = row.majorId
  form.code = row.code
  form.name = row.name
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
    const payload = { majorId: form.majorId, code: form.code.trim(), name: form.name.trim() }
    if (editingId.value) {
      await http.put(`/admin/classes/${editingId.value}`, payload)
    } else {
      await http.post('/admin/classes', payload)
    }
    ElMessage.success(editingId.value ? 'Class updated' : 'Class created')
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not save the class'))
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`Delete class "${row.name}"? This is only possible when it has no assigned accounts.`, 'Delete class', {
      type: 'warning',
      confirmButtonText: 'Delete'
    })
  } catch {
    return
  }
  try {
    await http.delete(`/admin/classes/${row.id}`)
    ElMessage.success('Class deleted')
    await load()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not delete the class'))
  }
}

onMounted(load)
</script>

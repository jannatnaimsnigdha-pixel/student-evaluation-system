<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>Majors</h2>
        <p>Maintain the academic majors that classes and major-level rankings belong to.</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon class="el-icon--left"><Plus /></el-icon> Add major
      </el-button>
    </div>

    <div class="surface-card panel">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="Filter majors by code or name" clearable :prefix-icon="Search" style="max-width: 320px" />
        <div class="toolbar-spacer"></div>
        <span class="muted">{{ filteredRows.length }} major(s)</span>
      </div>
      <el-table v-loading="loading" :data="filteredRows" empty-text="No majors yet">
        <el-table-column prop="code" label="Code" width="140" />
        <el-table-column prop="name" label="Major name" min-width="220" />
        <el-table-column prop="classCount" label="Classes" width="120">
          <template #default="{ row }">
            <el-tag type="info" effect="plain">{{ row.classCount }}</el-tag>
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

    <el-dialog v-model="dialogVisible" :title="editingId ? 'Edit major' : 'Add major'" width="480px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="Code" prop="code">
          <el-input v-model="form.code" maxlength="30" placeholder="e.g. CS" />
        </el-form-item>
        <el-form-item label="Name" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="e.g. Computer Science" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="save">Save major</el-button>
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
const loading = ref(false)
const keyword = ref('')
const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref()
const form = reactive({ code: '', name: '' })
const rules = {
  code: [{ required: true, message: 'Major code is required', trigger: 'blur' }],
  name: [{ required: true, message: 'Major name is required', trigger: 'blur' }]
}

const filteredRows = computed(() => {
  const term = keyword.value.trim().toLowerCase()
  if (!term) return rows.value
  return rows.value.filter((row) => row.code.toLowerCase().includes(term) || row.name.toLowerCase().includes(term))
})

async function load() {
  loading.value = true
  try {
    rows.value = await http.get('/admin/majors')
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load majors'))
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.code = ''
  form.name = ''
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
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
    const payload = { code: form.code.trim(), name: form.name.trim() }
    if (editingId.value) {
      await http.put(`/admin/majors/${editingId.value}`, payload)
    } else {
      await http.post('/admin/majors', payload)
    }
    ElMessage.success(editingId.value ? 'Major updated' : 'Major created')
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not save the major'))
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`Delete major "${row.name}"? This is only possible when it has no classes.`, 'Delete major', {
      type: 'warning',
      confirmButtonText: 'Delete'
    })
  } catch {
    return
  }
  try {
    await http.delete(`/admin/majors/${row.id}`)
    ElMessage.success('Major deleted')
    await load()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not delete the major'))
  }
}

onMounted(load)
</script>

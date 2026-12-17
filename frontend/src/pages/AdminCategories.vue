<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>Evaluation rules</h2>
        <p>Configure the bonus and deduction categories, their default values and their maximum points.</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon class="el-icon--left"><Plus /></el-icon> Add category
      </el-button>
    </div>

    <div class="rule-note surface-card">
      <el-icon><InfoFilled /></el-icon>
      <div>
        <strong>Score formula</strong>
        <span>Total score = base score + approved bonus points − deductions. Category weights are not used in this additive mode.</span>
      </div>
    </div>

    <div class="surface-card panel section-gap">
      <el-table v-loading="loading" :data="rows" empty-text="No categories yet">
        <el-table-column prop="name" label="Category" min-width="230" />
        <el-table-column label="Type" width="120">
          <template #default="{ row }">
            <el-tag :type="row.type === 'BONUS' ? 'success' : 'danger'" effect="plain">
              {{ row.type === 'BONUS' ? 'Bonus' : 'Deduction' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Default" width="110" align="right">
          <template #default="{ row }">{{ formatPoints(row.defaultPoints) }}</template>
        </el-table-column>
        <el-table-column label="Maximum" width="110" align="right">
          <template #default="{ row }">{{ formatPoints(row.maxPoints) }}</template>
        </el-table-column>
        <el-table-column label="Active" width="100">
          <template #default="{ row }">
            <el-tag :type="row.active ? 'success' : 'info'" effect="light">
              {{ row.active ? 'Active' : 'Inactive' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="Description" min-width="260" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="Order" width="80" />
        <el-table-column label="Actions" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">Edit</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? 'Edit category' : 'Add category'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="Name" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="Category name" />
        </el-form-item>
        <el-form-item label="Type" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio-button value="BONUS">Bonus</el-radio-button>
            <el-radio-button value="DEDUCTION">Deduction</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="Default points" prop="defaultPoints">
          <el-input-number v-model="form.defaultPoints" :min="0" :max="99999" :precision="2" :step="0.5" style="width: 210px" />
        </el-form-item>
        <el-form-item label="Maximum points" prop="maxPoints">
          <el-input-number v-model="form.maxPoints" :min="0.01" :max="99999" :precision="2" :step="0.5" style="width: 210px" />
        </el-form-item>
        <el-form-item label="Sort order">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" style="width: 210px" />
        </el-form-item>
        <el-form-item label="Active">
          <el-switch v-model="form.active" />
        </el-form-item>
        <el-form-item label="Description">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" @click="save">Save category</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http, { errorMessage } from '@/api/http'
import { formatPoints } from '@/constants'

const rows = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref()
const form = reactive({
  name: '',
  type: 'BONUS',
  defaultPoints: 3,
  maxPoints: 10,
  active: true,
  description: '',
  sortOrder: 0
})

const rules = {
  name: [{ required: true, message: 'Category name is required', trigger: 'blur' }],
  type: [{ required: true, message: 'Choose a type', trigger: 'change' }],
  defaultPoints: [{ required: true, message: 'Enter default points', trigger: 'change' }],
  maxPoints: [
    { required: true, message: 'Enter maximum points', trigger: 'change' },
    {
      validator: (_rule, value, callback) => {
        if (value < form.defaultPoints) callback(new Error('Maximum must be at least the default'))
        else callback()
      },
      trigger: 'change'
    }
  ]
}

async function load() {
  loading.value = true
  try {
    rows.value = await http.get('/admin/categories')
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not load categories'))
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    name: '',
    type: 'BONUS',
    defaultPoints: 3,
    maxPoints: 10,
    active: true,
    description: '',
    sortOrder: rows.value.length + 1
  })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
    type: row.type,
    defaultPoints: Number(row.defaultPoints),
    maxPoints: Number(row.maxPoints),
    active: row.active,
    description: row.description || '',
    sortOrder: row.sortOrder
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
    const payload = {
      name: form.name.trim(),
      type: form.type,
      defaultPoints: Number(form.defaultPoints).toFixed(2),
      maxPoints: Number(form.maxPoints).toFixed(2),
      active: form.active,
      description: form.description.trim(),
      sortOrder: form.sortOrder
    }
    if (editingId.value) {
      await http.put(`/admin/categories/${editingId.value}`, payload)
    } else {
      await http.post('/admin/categories', payload)
    }
    ElMessage.success(editingId.value ? 'Category updated' : 'Category created')
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not save the category'))
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.rule-note {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px 20px;
  color: #536c84;
  background: #f8fbfe;
}

.rule-note > .el-icon {
  margin-top: 3px;
  color: #b08d57;
  font-size: 18px;
}

.rule-note div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.rule-note strong {
  font-size: 13px;
  color: #1c3a55;
}

.rule-note span {
  font-size: 12px;
  line-height: 1.5;
}
</style>

<template>
  <div class="app-layout">
    <aside class="sidebar" :class="{ collapsed }">
      <div class="brand" @click="router.push('/')">
        <div class="brand-mark">
          <el-icon><Reading /></el-icon>
        </div>
        <div v-if="!collapsed" class="brand-copy">
          <strong>CampusEval</strong>
          <span>Comprehensive Evaluation</span>
        </div>
      </div>

      <el-menu
        :default-active="route.path"
        router
        :collapse="collapsed"
        :collapse-transition="false"
        class="side-menu"
      >
        <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <template #title>{{ item.label }}</template>
        </el-menu-item>
      </el-menu>

      <div v-if="!collapsed" class="sidebar-note">
        <div class="note-title">Conduct &amp; credit review</div>
        <div class="note-text">Base score, bonus points, deductions, review workflow and ranking in one place.</div>
      </div>
    </aside>

    <div class="main-shell">
      <header class="topbar">
        <div class="topbar-left">
          <button class="collapse-btn" type="button" @click="collapsed = !collapsed">
            <el-icon :size="18"><Fold v-if="!collapsed" /><Expand v-else /></el-icon>
          </button>
          <div>
            <div class="topbar-kicker">Student Comprehensive Evaluation</div>
            <h1>{{ route.meta.title || 'Dashboard' }}</h1>
          </div>
        </div>

        <div class="topbar-right">
          <span class="role-pill">{{ ROLE_LABELS[auth.state.user?.role] || 'Account' }}</span>
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="user-button" type="button">
              <span class="avatar-badge">{{ initials(auth.displayName.value) }}</span>
              <span class="user-copy">
                <strong>{{ auth.displayName.value }}</strong>
                <small>{{ auth.state.user?.username }}</small>
              </span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="password">
                  <el-icon><Lock /></el-icon> Change password
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon> Sign out
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view />
      </main>

      <footer class="app-footer">
        <span>CampusEval · 10-day software project · Spring Boot + Vue 3 + MySQL</span>
        <span>2026</span>
      </footer>
    </div>

    <el-dialog v-model="passwordDialog" title="Change password" width="460px" destroy-on-close>
      <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-position="top">
        <el-form-item label="Current password" prop="currentPassword">
          <el-input v-model="passwordForm.currentPassword" type="password" show-password autocomplete="current-password" />
        </el-form-item>
        <el-form-item label="New password" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password autocomplete="new-password" />
        </el-form-item>
        <el-form-item label="Confirm new password" prop="confirmPassword">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password autocomplete="new-password" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="passwordDialog = false">Cancel</el-button>
        <el-button type="primary" :loading="passwordSaving" @click="submitPassword">Update password</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http, { errorMessage } from '@/api/http'
import { useAuth } from '@/stores/auth'
import { ROLE_LABELS, initials } from '@/constants'

const route = useRoute()
const router = useRouter()
const auth = useAuth()
const collapsed = ref(window.innerWidth < 1180)

const menuItems = computed(() => {
  const role = auth.state.user?.role
  if (role === 'ADMIN') {
    return [
      { path: '/', label: 'Dashboard', icon: 'HomeFilled' },
      { path: '/admin/majors', label: 'Majors', icon: 'OfficeBuilding' },
      { path: '/admin/classes', label: 'Classes', icon: 'Collection' },
      { path: '/admin/users', label: 'User accounts', icon: 'User' },
      { path: '/admin/categories', label: 'Evaluation rules', icon: 'Setting' },
      { path: '/scores', label: 'Score management', icon: 'EditPen' },
      { path: '/rankings', label: 'Rankings', icon: 'Trophy' }
    ]
  }
  if (role === 'ADVISOR') {
    return [
      { path: '/', label: 'Dashboard', icon: 'HomeFilled' },
      { path: '/reviews/second', label: 'Second-tier review', icon: 'DocumentChecked' },
      { path: '/scores', label: 'Score management', icon: 'EditPen' },
      { path: '/rankings', label: 'Rankings', icon: 'Trophy' }
    ]
  }
  if (role === 'CLASS_REP') {
    return [
      { path: '/', label: 'Dashboard', icon: 'HomeFilled' },
      { path: '/reviews/first', label: 'First-tier review', icon: 'DocumentChecked' }
    ]
  }
  return [
    { path: '/', label: 'Dashboard', icon: 'HomeFilled' },
    { path: '/student/applications', label: 'My applications', icon: 'Tickets' },
    { path: '/student/evaluation', label: 'My evaluation', icon: 'DataAnalysis' }
  ]
})

const passwordDialog = ref(false)
const passwordSaving = ref(false)
const passwordFormRef = ref()
const passwordForm = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const passwordRules = {
  currentPassword: [{ required: true, message: 'Enter your current password', trigger: 'blur' }],
  newPassword: [
    { required: true, message: 'Enter a new password', trigger: 'blur' },
    { min: 8, max: 72, message: 'Use 8 to 72 characters', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: 'Confirm the new password', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== passwordForm.newPassword) callback(new Error('Passwords do not match'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

function handleCommand(command) {
  if (command === 'logout') {
    auth.logout()
    router.push('/login')
    return
  }
  if (command === 'password') {
    passwordForm.currentPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    passwordDialog.value = true
  }
}

async function submitPassword() {
  if (!passwordFormRef.value) return
  try {
    await passwordFormRef.value.validate()
  } catch {
    return
  }
  passwordSaving.value = true
  try {
    await http.put('/auth/password', {
      currentPassword: passwordForm.currentPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('Password updated')
    passwordDialog.value = false
  } catch (error) {
    ElMessage.error(errorMessage(error, 'Could not update the password'))
  } finally {
    passwordSaving.value = false
  }
}
</script>

<style scoped>
.app-layout {
  display: flex;
  min-height: 100%;
  background: var(--page-bg);
}

.sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  width: 248px;
  flex: 0 0 248px;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #142c46 0%, #173b5c 56%, #1b486d 100%);
  color: #e9f0f7;
  transition: width 0.2s ease, flex-basis 0.2s ease;
  z-index: 5;
}

.sidebar.collapsed {
  width: 78px;
  flex-basis: 78px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 22px 18px 20px;
  cursor: pointer;
  min-height: 78px;
}

.brand-mark {
  width: 40px;
  height: 40px;
  flex: 0 0 40px;
  border-radius: 12px;
  background: linear-gradient(135deg, #d7aa52, #f0ca7d);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #17324d;
  font-size: 21px;
}

.brand-copy {
  display: flex;
  flex-direction: column;
  min-width: 0;
  line-height: 1.2;
}

.brand-copy strong {
  font-size: 18px;
  letter-spacing: -0.02em;
  color: #fff;
}

.brand-copy span {
  margin-top: 4px;
  font-size: 10px;
  text-transform: uppercase;
  letter-spacing: 0.11em;
  color: #a9c1d6;
  white-space: nowrap;
}

.side-menu {
  border-right: none;
  background: transparent;
  padding: 8px 10px;
  flex: 1;
}

.side-menu :deep(.el-menu-item) {
  height: 46px;
  line-height: 46px;
  margin: 3px 0;
  border-radius: 10px;
  color: #c8d9e8;
  font-size: 13px;
}

.side-menu :deep(.el-menu-item .el-icon) {
  color: #9fb9cf;
  margin-right: 10px;
}

.side-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

.side-menu :deep(.el-menu-item.is-active) {
  background: rgba(215, 170, 82, 0.16);
  color: #f6d898;
}

.side-menu :deep(.el-menu-item.is-active .el-icon) {
  color: #f0c979;
}

.side-menu.el-menu--collapse :deep(.el-menu-item .el-icon) {
  margin-right: 0;
}

.sidebar-note {
  margin: 14px 14px 18px;
  padding: 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.note-title {
  color: #e6cb94;
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.07em;
}

.note-text {
  margin-top: 8px;
  color: #a6bdd1;
  font-size: 11px;
  line-height: 1.55;
}

.main-shell {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.topbar {
  height: 78px;
  flex: 0 0 78px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  background: rgba(255, 255, 255, 0.86);
  border-bottom: 1px solid #e8eef5;
  backdrop-filter: blur(10px);
  position: sticky;
  top: 0;
  z-index: 4;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.collapse-btn {
  width: 34px;
  height: 34px;
  border: 1px solid #e2eaf1;
  border-radius: 9px;
  background: #fff;
  color: #527391;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.topbar-kicker {
  color: #8a99a8;
  font-size: 10px;
  text-transform: uppercase;
  letter-spacing: 0.12em;
}

.topbar h1 {
  margin: 3px 0 0;
  font-size: 21px;
  font-weight: 650;
  letter-spacing: -0.02em;
  color: #132b42;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.role-pill {
  padding: 5px 11px;
  border-radius: 999px;
  background: #eef4f9;
  color: #42617d;
  font-size: 11px;
  font-weight: 600;
  white-space: nowrap;
}

.user-button {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 5px 8px;
  border: 0;
  background: transparent;
  cursor: pointer;
  color: #324a60;
  border-radius: 10px;
}

.user-button:hover {
  background: #f2f6fa;
}

.user-copy {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  line-height: 1.2;
}

.user-copy strong {
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  color: #17324d;
}

.user-copy small {
  margin-top: 2px;
  font-size: 10px;
  color: #8a99a8;
}

.content {
  flex: 1;
}

.app-footer {
  display: flex;
  justify-content: space-between;
  padding: 14px 28px 18px;
  color: #97a5b4;
  font-size: 11px;
  border-top: 1px solid #e9eff5;
}

@media (max-width: 1180px) {
  .role-pill {
    display: none;
  }

  .user-copy {
    display: none;
  }
}

@media (max-width: 760px) {
  .sidebar {
    width: 78px;
    flex-basis: 78px;
  }

  .brand {
    justify-content: center;
    padding: 18px 8px;
  }

  .brand-copy {
    display: none;
  }

  .sidebar-note {
    display: none;
  }

  .topbar {
    padding: 0 14px;
  }

  .topbar-kicker {
    display: none;
  }

  .topbar h1 {
    font-size: 18px;
  }

  .app-footer {
    padding: 12px 14px 16px;
    flex-direction: column;
    gap: 4px;
  }
}
</style>

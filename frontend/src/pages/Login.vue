<template>
  <div class="login-page">
    <div class="login-glow login-glow-a"></div>
    <div class="login-glow login-glow-b"></div>

    <section class="login-showcase">
      <div class="showcase-brand">
        <div class="showcase-mark">
          <el-icon><Reading /></el-icon>
        </div>
        <span>CampusEval</span>
      </div>

      <div class="showcase-copy">
        <div class="eyebrow">Student comprehensive evaluation</div>
        <h1>Fair, traceable<br />conduct credit decisions.</h1>
        <p>
          Manage bonus applications, two-tier reviews, base scores, deductions and rankings
          in one transparent workflow.
        </p>
      </div>

      <div class="showcase-points">
        <div class="showcase-point">
          <el-icon><UserFilled /></el-icon>
          <div>
            <strong>Role-based access</strong>
            <span>Students, class representatives, advisors and administrators see only what they should.</span>
          </div>
        </div>
        <div class="showcase-point">
          <el-icon><DocumentChecked /></el-icon>
          <div>
            <strong>Two-tier review</strong>
            <span>Every returned, rejected and approved application keeps a complete review trail.</span>
          </div>
        </div>
        <div class="showcase-point">
          <el-icon><DataAnalysis /></el-icon>
          <div>
            <strong>Explainable score calculation</strong>
            <span>Total score = base score + approved bonus points − deductions.</span>
          </div>
        </div>
      </div>

      <div class="showcase-note">Course project · Spring Boot · Vue 3 · MySQL</div>
    </section>

    <section class="login-panel">
      <div class="login-card">
        <div class="login-card-head">
          <div class="small-brand">CampusEval</div>
          <h2>Welcome back</h2>
          <p>Sign in with your role account to continue.</p>
        </div>

        <el-alert
          v-if="submitError"
          :title="submitError"
          type="error"
          show-icon
          :closable="false"
          class="login-alert"
        />

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
          @keyup.enter="submit"
        >
          <el-form-item label="Username" prop="username">
            <el-input
              v-model="form.username"
              placeholder="Enter your username"
              autocomplete="username"
              :prefix-icon="User"
            />
          </el-form-item>
          <el-form-item label="Password" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="Enter your password"
              autocomplete="current-password"
              show-password
              :prefix-icon="Lock"
            />
          </el-form-item>
          <el-button type="primary" class="login-button" :loading="loading" @click="submit">
            Sign in
            <el-icon v-if="!loading" class="button-arrow"><ArrowRight /></el-icon>
          </el-button>
        </el-form>

        <div class="demo-hint">
          <el-icon><InfoFilled /></el-icon>
          <span>Sample accounts for each role are listed in <strong>README.md</strong>.</span>
        </div>
      </div>

      <p class="login-footnote">Only approved accounts can access the evaluation workspace.</p>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Lock, User } from '@element-plus/icons-vue'
import { useAuth } from '@/stores/auth'
import { errorMessage } from '@/api/http'

const auth = useAuth()
const router = useRouter()
const route = useRoute()

const formRef = ref()
const loading = ref(false)
const submitError = ref('')
const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: 'Enter your username', trigger: 'blur' }],
  password: [{ required: true, message: 'Enter your password', trigger: 'blur' }]
}

async function submit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  loading.value = true
  submitError.value = ''
  try {
    await auth.login({ username: form.username.trim(), password: form.password })
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    router.replace(redirect)
  } catch (error) {
    submitError.value = errorMessage(error, 'Sign in failed. Please check your credentials.')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(420px, 0.85fr);
  overflow: hidden;
  background: #0f2338;
}

.login-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(4px);
  pointer-events: none;
}

.login-glow-a {
  width: 520px;
  height: 520px;
  left: -150px;
  top: -190px;
  background: radial-gradient(circle, rgba(215, 170, 82, 0.22), transparent 66%);
}

.login-glow-b {
  width: 680px;
  height: 680px;
  left: 30%;
  bottom: -480px;
  background: radial-gradient(circle, rgba(70, 137, 190, 0.24), transparent 68%);
}

.login-showcase {
  position: relative;
  z-index: 1;
  color: #e7f0f8;
  padding: 48px 58px 42px;
  display: flex;
  flex-direction: column;
  background:
    linear-gradient(145deg, rgba(15, 35, 56, 0.72), rgba(22, 60, 94, 0.7)),
    radial-gradient(circle at 20% 20%, #1c456a, #0f2338 62%);
}

.showcase-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: -0.02em;
}

.showcase-mark {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: linear-gradient(135deg, #d7aa52, #f0ca7d);
  color: #17324d;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 21px;
}

.showcase-copy {
  margin-top: auto;
  padding-top: 80px;
  max-width: 580px;
}

.eyebrow {
  color: #d9b26a;
  font-size: 12px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.18em;
}

.showcase-copy h1 {
  margin: 16px 0 0;
  font-size: clamp(38px, 4.3vw, 62px);
  line-height: 1.02;
  letter-spacing: -0.045em;
  font-weight: 700;
  color: #f7fafc;
}

.showcase-copy p {
  margin: 22px 0 0;
  max-width: 500px;
  color: #a9c0d6;
  font-size: 16px;
  line-height: 1.65;
}

.showcase-points {
  margin-top: 45px;
  display: grid;
  gap: 14px;
  max-width: 560px;
}

.showcase-point {
  display: flex;
  align-items: flex-start;
  gap: 13px;
  padding: 13px 15px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.035);
}

.showcase-point > .el-icon {
  margin-top: 2px;
  color: #e0b764;
  font-size: 18px;
  flex: 0 0 auto;
}

.showcase-point div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.showcase-point strong {
  color: #edf5fb;
  font-size: 13px;
}

.showcase-point span {
  color: #9db5ca;
  font-size: 11px;
  line-height: 1.45;
}

.showcase-note {
  margin-top: auto;
  padding-top: 30px;
  color: #6f8aa2;
  font-size: 11px;
  letter-spacing: 0.03em;
}

.login-panel {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
  background: #f4f7fb;
}

.login-card {
  width: min(100%, 420px);
  padding: 34px 34px 28px;
  background: #fff;
  border: 1px solid #e8eff6;
  border-radius: 20px;
  box-shadow: 0 24px 70px rgba(18, 43, 66, 0.14);
}

.login-card-head h2 {
  margin: 0;
  color: #142b41;
  font-size: 27px;
  letter-spacing: -0.03em;
}

.login-card-head p {
  margin: 8px 0 22px;
  color: #7b8b9c;
  font-size: 13px;
}

.small-brand {
  display: none;
  margin-bottom: 14px;
  color: #2e5f8a;
  font-weight: 700;
  letter-spacing: -0.01em;
}

.login-alert {
  margin-bottom: 16px;
}

.login-button {
  width: 100%;
  height: 46px;
  margin-top: 6px;
  font-weight: 600;
  border-radius: 10px;
}

.button-arrow {
  margin-left: 6px;
}

.demo-hint {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  margin-top: 22px;
  padding-top: 17px;
  border-top: 1px solid #edf2f7;
  color: #8997a6;
  font-size: 11px;
  line-height: 1.5;
}

.demo-hint .el-icon {
  margin-top: 2px;
  color: #b08d57;
}

.demo-hint strong {
  color: #526b82;
  font-weight: 600;
}

.login-footnote {
  margin: 18px 0 0;
  color: #97a6b5;
  font-size: 11px;
}

@media (max-width: 980px) {
  .login-page {
    grid-template-columns: 1fr;
    background: #f4f7fb;
  }

  .login-showcase {
    display: none;
  }

  .login-panel {
    min-height: 100vh;
    padding: 30px 20px;
  }

  .small-brand {
    display: block;
  }
}
</style>

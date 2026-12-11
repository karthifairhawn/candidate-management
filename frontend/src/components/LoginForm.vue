<script setup>
import { reactive, ref } from 'vue'
import { useAuth } from '../composables/useAuth'

const emit = defineEmits(['switch-to-signup'])
const { login, setInitialPassword } = useAuth()

const isFirstLoginSetup = ref(false)

const form = reactive({
  email: '',
  password: '',
  confirmPassword: '',
})

const showPassword = ref(false)
const loading = ref(false)
const errorMessage = ref('')
const infoMessage = ref('')
const fieldErrors = ref({})

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

function clearFieldError(field) {
  if (fieldErrors.value[field]) {
    const next = { ...fieldErrors.value }
    delete next[field]
    fieldErrors.value = next
  }
}

function validate() {
  const errors = {}
  const email = form.email.trim()

  if (!email) {
    errors.email = 'Work email is required'
  } else if (!EMAIL_REGEX.test(email)) {
    errors.email = 'Enter a valid email address'
  }

  if (!form.password) {
    errors.password = 'Password is required'
  } else if (isFirstLoginSetup.value && form.password.length < 8) {
    errors.password = 'Password must be at least 8 characters'
  }

  if (isFirstLoginSetup.value && form.password !== form.confirmPassword) {
    errors.confirmPassword = 'Passwords do not match'
  }

  fieldErrors.value = errors
  return Object.keys(errors).length === 0
}

function enterFirstLoginMode(notice = '') {
  isFirstLoginSetup.value = true
  form.password = ''
  form.confirmPassword = ''
  errorMessage.value = ''
  fieldErrors.value = {}
  infoMessage.value = notice
}

function backToLogin() {
  isFirstLoginSetup.value = false
  form.password = ''
  form.confirmPassword = ''
  errorMessage.value = ''
  infoMessage.value = ''
  fieldErrors.value = {}
}

async function handleSubmit() {
  errorMessage.value = ''
  infoMessage.value = ''
  if (!validate()) {
    return
  }

  loading.value = true
  try {
    if (isFirstLoginSetup.value) {
      await setInitialPassword({
        email: form.email.trim(),
        password: form.password,
      })
    } else {
      await login({
        email: form.email.trim(),
        password: form.password,
      })
    }
  } catch (err) {
    if (!isFirstLoginSetup.value && (err.status === 428 || err.message === 'PASSWORD_SETUP_REQUIRED')) {
      enterFirstLoginMode('Welcome! Since this is your first login, please create a password for your account.')
      return
    }
    errorMessage.value = err.message || 'Authentication failed'
    if (err.fieldErrors) {
      fieldErrors.value = err.fieldErrors
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <form class="auth-form" novalidate @submit.prevent="handleSubmit">
    <div class="auth-heading">
      <h2>{{ isFirstLoginSetup ? 'Set your password' : 'Welcome back' }}</h2>
      <p>
        {{
          isFirstLoginSetup
            ? 'Complete your invited account setup to enter your organisation portal.'
            : "Sign in to access your organisation's recruiting workspace."
        }}
      </p>
    </div>

    <div v-if="infoMessage" class="alert alert-success">{{ infoMessage }}</div>
    <div v-if="errorMessage" class="alert alert-error">{{ errorMessage }}</div>

    <div class="field">
      <label for="login-email">Work Email <span class="req">*</span></label>
      <input
        id="login-email"
        v-model="form.email"
        class="input"
        :class="{ 'input-error': fieldErrors.email }"
        type="email"
        autocomplete="email"
        placeholder="jane@acme.com"
        @input="clearFieldError('email')"
      />
      <span v-if="fieldErrors.email" class="field-error">{{ fieldErrors.email }}</span>
    </div>

    <div class="field">
      <label for="login-password">
        {{ isFirstLoginSetup ? 'New Password' : 'Password' }} <span class="req">*</span>
      </label>
      <div class="password-wrap">
        <input
          id="login-password"
          v-model="form.password"
          class="input"
          :class="{ 'input-error': fieldErrors.password }"
          :type="showPassword ? 'text' : 'password'"
          :autocomplete="isFirstLoginSetup ? 'new-password' : 'current-password'"
          :placeholder="isFirstLoginSetup ? 'Minimum 8 characters' : 'Enter your password'"
          @input="clearFieldError('password')"
        />
        <button
          type="button"
          class="toggle-pw"
          @click="showPassword = !showPassword"
        >
          {{ showPassword ? 'Hide' : 'Show' }}
        </button>
      </div>
      <span v-if="fieldErrors.password" class="field-error">{{ fieldErrors.password }}</span>
    </div>

    <div v-if="isFirstLoginSetup" class="field">
      <label for="confirm-password">Confirm Password <span class="req">*</span></label>
      <input
        id="confirm-password"
        v-model="form.confirmPassword"
        class="input"
        :class="{ 'input-error': fieldErrors.confirmPassword }"
        :type="showPassword ? 'text' : 'password'"
        autocomplete="new-password"
        placeholder="Re-enter your password"
        @input="clearFieldError('confirmPassword')"
      />
      <span v-if="fieldErrors.confirmPassword" class="field-error">
        {{ fieldErrors.confirmPassword }}
      </span>
    </div>

    <button type="submit" class="btn btn-primary btn-full" :disabled="loading">
      {{
        loading
          ? isFirstLoginSetup
            ? 'Setting password...'
            : 'Signing in...'
          : isFirstLoginSetup
            ? 'Set Password & Sign In'
            : 'Sign In to Portal'
      }}
    </button>

    <div class="auth-links">
      <a
        v-if="!isFirstLoginSetup"
        href="#"
        @click.prevent="enterFirstLoginMode('Enter your invited work email and choose a password.')"
      >
        Invited user? Set your password
      </a>
      <a v-else href="#" @click.prevent="backToLogin">← Back to Sign In</a>
    </div>

    <p class="auth-footer">
      New to Recruit CRM?
      <a href="#" @click.prevent="emit('switch-to-signup')">Create an organisation</a>
    </p>
  </form>
</template>

<style scoped>
.auth-form {
  display: flex;
  flex-direction: column;
  gap: 1.15rem;
}

.auth-heading h2 {
  margin: 0 0 0.3rem;
  font-size: 1.5rem;
  font-weight: 700;
  color: var(--slate-900);
  letter-spacing: -0.02em;
}

.auth-heading p {
  margin: 0;
  font-size: 0.92rem;
  color: var(--slate-500);
}

.input-error {
  border-color: var(--rose-600) !important;
}

.password-wrap {
  position: relative;
}

.password-wrap .input {
  padding-right: 4rem;
}

.toggle-pw {
  position: absolute;
  right: 0.65rem;
  top: 50%;
  transform: translateY(-50%);
  background: transparent;
  border: none;
  color: var(--slate-500);
  font-size: 0.78rem;
  font-weight: 600;
  cursor: pointer;
  padding: 0.25rem 0.4rem;
}

.toggle-pw:hover {
  color: var(--slate-800);
}

.auth-links {
  text-align: center;
  font-size: 0.85rem;
}

.auth-footer {
  margin: 0;
  text-align: center;
  font-size: 0.88rem;
  color: var(--slate-600);
}
</style>

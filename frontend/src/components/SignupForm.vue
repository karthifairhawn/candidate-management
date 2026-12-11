<script setup>
import { nextTick, reactive, ref } from 'vue'
import { useAuth } from '../composables/useAuth'

const emit = defineEmits(['switch-to-login'])
const { signup } = useAuth()

const currentStep = ref(1)
const firstNameInput = ref(null)
const orgNameInput = ref(null)

const form = reactive({
  firstName: '',
  lastName: '',
  email: '',
  password: '',
  organisationName: '',
  domain: '',
  industry: '',
  description: '',
})

const showPassword = ref(false)
const loading = ref(false)
const errorMessage = ref('')
const fieldErrors = ref({})

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const DOMAIN_REGEX = /^(https?:\/\/)?([a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(\/.*)?$/

function clearFieldError(field) {
  if (fieldErrors.value[field]) {
    const next = { ...fieldErrors.value }
    delete next[field]
    fieldErrors.value = next
  }
}

function validateUserStep() {
  const errors = {}
  const firstName = form.firstName.trim()
  const lastName = form.lastName.trim()
  const email = form.email.trim()

  if (!firstName) {
    errors.firstName = 'First name is required'
  } else if (firstName.length > 100) {
    errors.firstName = 'First name must be at most 100 characters'
  }

  if (!lastName) {
    errors.lastName = 'Last name is required'
  } else if (lastName.length > 100) {
    errors.lastName = 'Last name must be at most 100 characters'
  }

  if (!email) {
    errors.email = 'Work email is required'
  } else if (!EMAIL_REGEX.test(email)) {
    errors.email = 'Enter a valid email address'
  } else if (email.length > 150) {
    errors.email = 'Email must be at most 150 characters'
  }

  if (!form.password) {
    errors.password = 'Password is required'
  } else if (form.password.length < 8) {
    errors.password = 'Password must be at least 8 characters'
  } else if (form.password.length > 100) {
    errors.password = 'Password must be at most 100 characters'
  }

  fieldErrors.value = errors
  return Object.keys(errors).length === 0
}

function validateOrgStep() {
  const errors = {}
  const orgName = form.organisationName.trim()
  const industry = form.industry.trim()
  const domain = form.domain.trim()
  const description = form.description.trim()

  if (!orgName) {
    errors['organisation.name'] = 'Organisation name is required'
  } else if (orgName.length > 150) {
    errors['organisation.name'] = 'Organisation name must be at most 150 characters'
  }

  if (industry.length > 100) {
    errors['organisation.industry'] = 'Industry must be at most 100 characters'
  }

  if (domain) {
    if (domain.length > 150) {
      errors['organisation.domain'] = 'Domain must be at most 150 characters'
    } else if (!DOMAIN_REGEX.test(domain)) {
      errors['organisation.domain'] = 'Enter a valid domain (e.g. acme.com)'
    }
  }

  if (description.length > 500) {
    errors['organisation.description'] = 'Description must be at most 500 characters'
  }

  fieldErrors.value = errors
  return Object.keys(errors).length === 0
}

async function handleNext() {
  errorMessage.value = ''
  if (validateUserStep()) {
    currentStep.value = 2
    await nextTick()
    orgNameInput.value?.focus()
  }
}

async function handleBack() {
  errorMessage.value = ''
  fieldErrors.value = {}
  currentStep.value = 1
  await nextTick()
  firstNameInput.value?.focus()
}

async function handleSubmit() {
  errorMessage.value = ''
  if (!validateOrgStep()) {
    return
  }

  loading.value = true
  try {
    await signup({
      organisation: {
        name: form.organisationName.trim(),
        domain: form.domain.trim() || null,
        industry: form.industry.trim() || null,
        description: form.description.trim() || null,
      },
      firstName: form.firstName.trim(),
      lastName: form.lastName.trim(),
      email: form.email.trim(),
      password: form.password,
    })
  } catch (err) {
    errorMessage.value = err.message || 'Signup failed. Please check your details.'
    if (err.fieldErrors) {
      fieldErrors.value = err.fieldErrors
      if (
        err.fieldErrors.firstName ||
        err.fieldErrors.lastName ||
        err.fieldErrors.email ||
        err.fieldErrors.password
      ) {
        currentStep.value = 1
      }
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <form class="wizard" novalidate @submit.prevent="currentStep === 1 ? handleNext() : handleSubmit()">
    <div class="auth-heading">
      <h2>{{ currentStep === 1 ? 'Create your account' : 'Set up your organisation' }}</h2>
      <p>
        {{
          currentStep === 1
            ? 'Start with your details as the portal administrator.'
            : 'Tell us about your organisation to launch your workspace.'
        }}
      </p>
    </div>

    <div v-if="errorMessage" class="alert alert-error">{{ errorMessage }}</div>

    <!-- User Details -->
    <div v-if="currentStep === 1" class="step-card">
      <div class="form-grid-2">
        <div class="field">
          <label for="first-name">First Name <span class="req">*</span></label>
          <input
            id="first-name"
            ref="firstNameInput"
            v-model="form.firstName"
            class="input"
            :class="{ 'input-error': fieldErrors.firstName }"
            type="text"
            maxlength="100"
            placeholder="Jane"
            autofocus
            @input="clearFieldError('firstName')"
          />
          <span v-if="fieldErrors.firstName" class="field-error">{{ fieldErrors.firstName }}</span>
        </div>
        <div class="field">
          <label for="last-name">Last Name <span class="req">*</span></label>
          <input
            id="last-name"
            v-model="form.lastName"
            class="input"
            :class="{ 'input-error': fieldErrors.lastName }"
            type="text"
            maxlength="100"
            placeholder="Doe"
            @input="clearFieldError('lastName')"
          />
          <span v-if="fieldErrors.lastName" class="field-error">{{ fieldErrors.lastName }}</span>
        </div>
      </div>

      <div class="field">
        <label for="signup-email">Work Email <span class="req">*</span></label>
        <input
          id="signup-email"
          v-model="form.email"
          class="input"
          :class="{ 'input-error': fieldErrors.email }"
          type="email"
          maxlength="150"
          placeholder="jane@acme.com"
          @input="clearFieldError('email')"
        />
        <span v-if="fieldErrors.email" class="field-error">{{ fieldErrors.email }}</span>
      </div>

      <div class="field">
        <label for="signup-password">Password <span class="req">*</span></label>
        <div class="password-wrap">
          <input
            id="signup-password"
            v-model="form.password"
            class="input"
            :class="{ 'input-error': fieldErrors.password }"
            :type="showPassword ? 'text' : 'password'"
            maxlength="100"
            placeholder="Minimum 8 characters"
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
    </div>

    <!-- Organisation Details -->
    <div v-else class="step-card">
      <div class="field">
        <label for="org-name">Organisation Name <span class="req">*</span></label>
        <input
          id="org-name"
          ref="orgNameInput"
          v-model="form.organisationName"
          class="input"
          :class="{ 'input-error': fieldErrors['organisation.name'] }"
          type="text"
          maxlength="150"
          placeholder="e.g. Acme Recruiting"
          autofocus
          @input="clearFieldError('organisation.name')"
        />
        <span v-if="fieldErrors['organisation.name']" class="field-error">
          {{ fieldErrors['organisation.name'] }}
        </span>
      </div>

      <div class="form-grid-2">
        <div class="field">
          <label for="org-industry">Industry</label>
          <input
            id="org-industry"
            v-model="form.industry"
            class="input"
            :class="{ 'input-error': fieldErrors['organisation.industry'] }"
            type="text"
            maxlength="100"
            placeholder="e.g. Technology"
            @input="clearFieldError('organisation.industry')"
          />
          <span v-if="fieldErrors['organisation.industry']" class="field-error">
            {{ fieldErrors['organisation.industry'] }}
          </span>
        </div>
        <div class="field">
          <label for="org-domain">Website / Domain</label>
          <input
            id="org-domain"
            v-model="form.domain"
            class="input"
            :class="{ 'input-error': fieldErrors['organisation.domain'] }"
            type="text"
            maxlength="150"
            placeholder="e.g. acme.com"
            @input="clearFieldError('organisation.domain')"
          />
          <span v-if="fieldErrors['organisation.domain']" class="field-error">
            {{ fieldErrors['organisation.domain'] }}
          </span>
        </div>
      </div>

      <div class="field">
        <label for="org-desc">Description</label>
        <textarea
          id="org-desc"
          v-model="form.description"
          class="textarea"
          :class="{ 'input-error': fieldErrors['organisation.description'] }"
          rows="3"
          maxlength="500"
          placeholder="Briefly describe your hiring team or organisation"
          @input="clearFieldError('organisation.description')"
        />
        <span v-if="fieldErrors['organisation.description']" class="field-error">
          {{ fieldErrors['organisation.description'] }}
        </span>
      </div>
    </div>

    <div class="wizard-actions">
      <button
        v-if="currentStep === 2"
        type="button"
        class="btn btn-secondary"
        :disabled="loading"
        @click="handleBack"
      >
        ← Back
      </button>

      <button
        v-if="currentStep === 1"
        type="submit"
        class="btn btn-primary btn-full"
      >
        Continue →
      </button>
      <button
        v-else
        type="submit"
        class="btn btn-primary"
        :disabled="loading"
      >
        {{ loading ? 'Creating portal...' : 'Create Organisation' }}
      </button>
    </div>

    <p class="auth-footer">
      Already have an organisation portal?
      <a href="#" @click.prevent="emit('switch-to-login')">Sign in</a>
    </p>
  </form>
</template>

<style scoped>
.wizard {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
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
  font-size: 0.9rem;
  color: var(--slate-500);
}

.step-card {
  display: flex;
  flex-direction: column;
  gap: 0.95rem;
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

.wizard-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
}

.auth-footer {
  margin: 0;
  text-align: center;
  font-size: 0.88rem;
  color: var(--slate-600);
}
</style>

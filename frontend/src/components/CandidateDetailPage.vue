<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { apiDownload, apiRequest, apiUpload } from '../services/api'

const props = defineProps({
  stages: { type: Array, default: () => [] },
  isAdmin: { type: Boolean, default: false },
})

const route = useRoute()
const router = useRouter()

const candidate = ref(null)
const loading = ref(true)
const errorMessage = ref('')
const isEditing = ref(false)
const saving = ref(false)
const deleting = ref(false)
const feedback = ref({ type: '', text: '' })
const fieldErrors = ref({})

// Recruiter Notes timeline state
const notes = ref([])
const newNoteContent = ref('')
const addingNote = ref(false)

// File Attachments state (Resume + Additional Attachments)
const attachments = ref([])
const uploadingResume = ref(false)
const uploadingOther = ref(false)
const resumeInput = ref(null)
const otherFileInput = ref(null)

const resumeFiles = computed(() => attachments.value.filter((a) => a.category === 'RESUME'))
const otherFiles = computed(() => attachments.value.filter((a) => a.category !== 'RESUME'))

const currencies = ['USD', 'INR', 'EUR', 'GBP', 'CAD', 'AUD', 'SGD']
const genders = ['Male', 'Female', 'Non-binary', 'Prefer not to say']
const countries = [
  'India',
  'United States',
  'United Kingdom',
  'Canada',
  'Australia',
  'Germany',
  'France',
  'Singapore',
  'United Arab Emirates',
  'Netherlands',
  'Ireland',
  'Japan',
  'Other',
]

const fallbackStages = [
  { stageKey: 'NEW', name: 'New', color: '#6366F1' },
  { stageKey: 'SCREENING', name: 'Screening', color: '#0EA5E9' },
  { stageKey: 'INTERVIEW', name: 'Interview', color: '#F59E0B' },
  { stageKey: 'OFFER', name: 'Offer', color: '#8B5CF6' },
  { stageKey: 'HIRED', name: 'Hired', color: '#10B981' },
  { stageKey: 'REJECTED', name: 'Rejected', color: '#EF4444' },
]

const stageOptions = computed(() => (props.stages?.length ? props.stages : fallbackStages))

const form = reactive({
  firstName: '',
  lastName: '',
  email: '',
  secondaryEmail: '',
  phone: '',
  secondaryPhone: '',
  currentTitle: '',
  location: '',
  skills: '',
  experienceYears: '',
  status: 'NEW',
  notes: '',
  dateOfBirth: '',
  gender: '',
  nationality: '',
  linkedinUrl: '',
  githubUrl: '',
  portfolioUrl: '',
  currentSalaryAmount: '',
  currentSalaryCurrency: 'USD',
})

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const E164_REGEX = /^\+[1-9]\d{6,14}$/
const LINKEDIN_REGEX = /^https?:\/\/([a-zA-Z0-9-]+\.)?linkedin\.com\/.+$/
const GITHUB_REGEX = /^https?:\/\/(www\.)?github\.com\/.+$/
const URL_REGEX = /^https?:\/\/.+$/

function populateForm(c) {
  Object.assign(form, {
    firstName: c.firstName || '',
    lastName: c.lastName || '',
    email: c.email || '',
    secondaryEmail: c.secondaryEmail || '',
    phone: c.phone || '',
    secondaryPhone: c.secondaryPhone || '',
    currentTitle: c.currentTitle || '',
    location: c.location || '',
    skills: c.skills || '',
    experienceYears: c.experienceYears ?? '',
    status: c.status || 'NEW',
    notes: c.notes || '',
    dateOfBirth: c.dateOfBirth || '',
    gender: c.gender || '',
    nationality: c.nationality || '',
    linkedinUrl: c.linkedinUrl || '',
    githubUrl: c.githubUrl || '',
    portfolioUrl: c.portfolioUrl || '',
    currentSalaryAmount: c.currentSalaryAmount ?? '',
    currentSalaryCurrency: c.currentSalaryCurrency || 'USD',
  })
}

async function fetchCandidate() {
  loading.value = true
  errorMessage.value = ''
  feedback.value = { type: '', text: '' }
  try {
    const [data, notesData, attachmentsData] = await Promise.all([
      apiRequest(`/candidates/${route.params.id}`),
      apiRequest(`/candidates/${route.params.id}/notes`),
      apiRequest(`/candidates/${route.params.id}/attachments`),
    ])
    candidate.value = data
    notes.value = notesData
    attachments.value = attachmentsData
    populateForm(data)
    if (route.query.edit === '1') {
      isEditing.value = true
    }
  } catch (err) {
    errorMessage.value = err.message || 'Candidate not found'
  } finally {
    loading.value = false
  }
}

async function handleAddNote() {
  const content = newNoteContent.value.trim()
  if (!content || !candidate.value) return
  addingNote.value = true
  feedback.value = { type: '', text: '' }
  try {
    const created = await apiRequest(`/candidates/${candidate.value.id}/notes`, {
      method: 'POST',
      body: JSON.stringify({ content }),
    })
    notes.value.unshift(created)
    newNoteContent.value = ''
  } catch (err) {
    feedback.value = { type: 'error', text: err.message || 'Could not add note' }
  } finally {
    addingNote.value = false
  }
}

async function handleDeleteNote(noteId) {
  if (!candidate.value) return
  try {
    await apiRequest(`/candidates/${candidate.value.id}/notes/${noteId}`, { method: 'DELETE' })
    notes.value = notes.value.filter((n) => n.id !== noteId)
  } catch (err) {
    feedback.value = { type: 'error', text: err.message || 'Could not delete note' }
  }
}

async function handleFileUpload(event, category) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file || !candidate.value) return

  if (category === 'RESUME') uploadingResume.value = true
  else uploadingOther.value = true
  feedback.value = { type: '', text: '' }

  try {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('category', category)
    const uploaded = await apiUpload(`/candidates/${candidate.value.id}/attachments`, formData)
    attachments.value.unshift(uploaded)
    feedback.value = {
      type: 'success',
      text: category === 'RESUME' ? 'Resume uploaded.' : `Attached "${uploaded.fileName}".`,
    }
  } catch (err) {
    feedback.value = { type: 'error', text: err.message || 'Upload failed' }
  } finally {
    uploadingResume.value = false
    uploadingOther.value = false
  }
}

async function handleDownload(att) {
  try {
    await apiDownload(`/candidates/${candidate.value.id}/attachments/${att.id}/download`, att.fileName)
  } catch (err) {
    feedback.value = { type: 'error', text: err.message || 'Download failed' }
  }
}

async function handleDeleteAttachment(att) {
  if (!confirm(`Remove "${att.fileName}"?`)) return
  try {
    await apiRequest(`/candidates/${candidate.value.id}/attachments/${att.id}`, { method: 'DELETE' })
    attachments.value = attachments.value.filter((a) => a.id !== att.id)
  } catch (err) {
    feedback.value = { type: 'error', text: err.message || 'Could not delete attachment' }
  }
}

function formatBytes(bytes) {
  if (!bytes) return '0 B'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

function formatDateTime(iso) {
  if (!iso) return ''
  return new Date(iso).toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function authorInitials(name) {
  if (!name) return 'R'
  return name
    .split(' ')
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase()
}

watch(() => route.params.id, fetchCandidate)

function clearFieldError(field) {
  if (fieldErrors.value[field]) {
    const next = { ...fieldErrors.value }
    delete next[field]
    fieldErrors.value = next
  }
}

function validateForm() {
  const errors = {}
  if (!form.firstName.trim()) errors.firstName = 'First name is required'
  if (!form.lastName.trim()) errors.lastName = 'Last name is required'
  if (!form.email.trim()) {
    errors.email = 'Email is required'
  } else if (!EMAIL_REGEX.test(form.email.trim())) {
    errors.email = 'Enter a valid email address'
  }
  if (form.secondaryEmail.trim() && !EMAIL_REGEX.test(form.secondaryEmail.trim())) {
    errors.secondaryEmail = 'Enter a valid secondary email'
  }
  if (form.phone.trim() && !E164_REGEX.test(form.phone.trim())) {
    errors.phone = 'Use E.164 format (e.g. +14155552671)'
  }
  if (form.secondaryPhone.trim() && !E164_REGEX.test(form.secondaryPhone.trim())) {
    errors.secondaryPhone = 'Use E.164 format (e.g. +14155552671)'
  }
  if (form.linkedinUrl.trim() && !LINKEDIN_REGEX.test(form.linkedinUrl.trim())) {
    errors.linkedinUrl = 'Must be a valid linkedin.com URL'
  }
  if (form.githubUrl.trim() && !GITHUB_REGEX.test(form.githubUrl.trim())) {
    errors.githubUrl = 'Must be a valid github.com URL'
  }
  if (form.portfolioUrl.trim() && !URL_REGEX.test(form.portfolioUrl.trim())) {
    errors.portfolioUrl = 'Must start with http:// or https://'
  }
  if (form.currentSalaryAmount !== '' && Number(form.currentSalaryAmount) < 0) {
    errors.currentSalaryAmount = 'Salary cannot be negative'
  }
  fieldErrors.value = errors
  return Object.keys(errors).length === 0
}

function buildPayload(overrideStatus = null) {
  return {
    firstName: form.firstName.trim(),
    lastName: form.lastName.trim(),
    email: form.email.trim(),
    secondaryEmail: form.secondaryEmail.trim() || null,
    phone: form.phone.trim() || null,
    secondaryPhone: form.secondaryPhone.trim() || null,
    currentTitle: form.currentTitle.trim() || null,
    location: form.location.trim() || null,
    skills: form.skills.trim() || null,
    experienceYears: form.experienceYears === '' ? null : Number(form.experienceYears),
    status: overrideStatus || form.status || 'NEW',
    notes: form.notes.trim() || null,
    dateOfBirth: props.isAdmin ? form.dateOfBirth || null : null,
    gender: props.isAdmin ? form.gender || null : null,
    nationality: form.nationality || null,
    linkedinUrl: form.linkedinUrl.trim() || null,
    githubUrl: form.githubUrl.trim() || null,
    portfolioUrl: form.portfolioUrl.trim() || null,
    currentSalaryAmount: form.currentSalaryAmount === '' ? null : Number(form.currentSalaryAmount),
    currentSalaryCurrency: form.currentSalaryAmount === '' ? null : form.currentSalaryCurrency || 'USD',
  }
}

async function handleSave() {
  feedback.value = { type: '', text: '' }
  if (!validateForm()) return

  saving.value = true
  try {
    const updated = await apiRequest(`/candidates/${candidate.value.id}`, {
      method: 'PUT',
      body: JSON.stringify(buildPayload()),
    })
    candidate.value = updated
    populateForm(updated)
    isEditing.value = false
    feedback.value = { type: 'success', text: 'Candidate profile updated.' }
  } catch (err) {
    feedback.value = { type: 'error', text: err.message || 'Failed to update candidate' }
    if (err.fieldErrors) fieldErrors.value = err.fieldErrors
  } finally {
    saving.value = false
  }
}

async function handleQuickStageChange(newStage) {
  if (!candidate.value || candidate.value.status === newStage) return
  feedback.value = { type: '', text: '' }
  try {
    const updated = await apiRequest(`/candidates/${candidate.value.id}`, {
      method: 'PUT',
      body: JSON.stringify(buildPayload(newStage)),
    })
    candidate.value = updated
    populateForm(updated)
    feedback.value = { type: 'success', text: 'Stage updated.' }
  } catch (err) {
    feedback.value = { type: 'error', text: err.message || 'Failed to update stage' }
  }
}

async function handleDelete() {
  if (!candidate.value) return
  if (!confirm(`Delete candidate ${candidate.value.firstName} ${candidate.value.lastName}?`)) return
  deleting.value = true
  try {
    await apiRequest(`/candidates/${candidate.value.id}`, { method: 'DELETE' })
    router.push({ name: 'candidates' })
  } catch (err) {
    feedback.value = { type: 'error', text: err.message || 'Failed to delete candidate' }
  } finally {
    deleting.value = false
  }
}

const currentStageMeta = computed(() => {
  const key = candidate.value?.status
  return stageOptions.value.find((s) => s.stageKey === key) || { name: key || 'New', color: '#6366F1' }
})

const skillList = computed(() => {
  if (!candidate.value?.skills) return []
  return candidate.value.skills.split(',').map((s) => s.trim()).filter(Boolean)
})

const initials = computed(() => {
  const f = candidate.value?.firstName?.[0] || ''
  const l = candidate.value?.lastName?.[0] || ''
  return (f + l).toUpperCase() || 'C'
})

function formatSalary(amount, currency) {
  if (amount == null) return '—'
  return `${currency || 'USD'} ${Number(amount).toLocaleString()}`
}

onMounted(fetchCandidate)
</script>

<template>
  <div class="detail-page">
    <div class="breadcrumb-bar">
      <button type="button" class="back-btn" @click="router.push({ name: 'candidates' })">
        ← Back to Candidates
      </button>
    </div>

    <div v-if="loading" class="panel loading-panel">Loading candidate profile...</div>

    <div v-else-if="errorMessage" class="panel loading-panel">
      <p class="alert alert-error" style="max-width: 460px; margin: 0 auto 1rem">{{ errorMessage }}</p>
      <button type="button" class="btn btn-secondary" @click="router.push({ name: 'candidates' })">
        Return to Candidates
      </button>
    </div>

    <template v-else-if="candidate">
      <div
        v-if="feedback.text"
        class="alert"
        :class="feedback.type === 'success' ? 'alert-success' : 'alert-error'"
      >
        {{ feedback.text }}
      </div>

      <!-- Profile Hero Header -->
      <section class="hero-card">
        <div class="hero-left">
          <div class="avatar-xl">{{ initials }}</div>
          <div>
            <div class="hero-name-row">
              <h1>{{ candidate.firstName }} {{ candidate.lastName }}</h1>
              <span class="stage-pill">
                <span class="stage-dot" :style="{ backgroundColor: currentStageMeta.color }" />
                {{ currentStageMeta.name }}
              </span>
            </div>
            <p class="hero-sub">
              {{ candidate.currentTitle || 'No title specified' }}
              <span v-if="candidate.location"> · {{ candidate.location }}</span>
              <span v-if="candidate.experienceYears != null"> · {{ candidate.experienceYears }} yrs exp</span>
            </p>
          </div>
        </div>

        <div class="hero-actions">
          <button
            v-if="!isEditing"
            type="button"
            class="btn btn-primary"
            @click="isEditing = true"
          >
            Edit Profile
          </button>
          <button
            type="button"
            class="btn btn-danger"
            :disabled="deleting"
            @click="handleDelete"
          >
            {{ deleting ? 'Deleting...' : 'Delete' }}
          </button>
        </div>
      </section>

      <!-- FULL-PAGE EDIT MODE -->
      <form v-if="isEditing" class="panel edit-form" novalidate @submit.prevent="handleSave">
        <div class="panel-title-row">
          <h3>Edit Candidate Information</h3>
          <button type="button" class="btn btn-secondary" @click="isEditing = false; populateForm(candidate)">
            Cancel
          </button>
        </div>

        <div class="form-grid-2">
          <div class="field">
            <label>First Name <span class="req">*</span></label>
            <input v-model="form.firstName" class="input" type="text" @input="clearFieldError('firstName')" />
            <span v-if="fieldErrors.firstName" class="field-error">{{ fieldErrors.firstName }}</span>
          </div>
          <div class="field">
            <label>Last Name <span class="req">*</span></label>
            <input v-model="form.lastName" class="input" type="text" @input="clearFieldError('lastName')" />
            <span v-if="fieldErrors.lastName" class="field-error">{{ fieldErrors.lastName }}</span>
          </div>
        </div>

        <div class="form-grid-2">
          <div class="field">
            <label>Primary Email <span class="req">*</span></label>
            <input v-model="form.email" class="input" type="email" @input="clearFieldError('email')" />
            <span v-if="fieldErrors.email" class="field-error">{{ fieldErrors.email }}</span>
          </div>
          <div class="field">
            <label>Secondary Email</label>
            <input v-model="form.secondaryEmail" class="input" type="email" @input="clearFieldError('secondaryEmail')" />
            <span v-if="fieldErrors.secondaryEmail" class="field-error">{{ fieldErrors.secondaryEmail }}</span>
          </div>
        </div>

        <div class="form-grid-2">
          <div class="field">
            <label>Primary Phone (E.164)</label>
            <input v-model="form.phone" class="input" type="text" placeholder="+14155552671" @input="clearFieldError('phone')" />
            <span v-if="fieldErrors.phone" class="field-error">{{ fieldErrors.phone }}</span>
          </div>
          <div class="field">
            <label>Secondary Phone (E.164)</label>
            <input v-model="form.secondaryPhone" class="input" type="text" placeholder="+919876543210" @input="clearFieldError('secondaryPhone')" />
            <span v-if="fieldErrors.secondaryPhone" class="field-error">{{ fieldErrors.secondaryPhone }}</span>
          </div>
        </div>

        <div class="form-grid-2">
          <div class="field">
            <label>Current Title</label>
            <input v-model="form.currentTitle" class="input" type="text" />
          </div>
          <div class="field">
            <label>Location</label>
            <input v-model="form.location" class="input" type="text" />
          </div>
        </div>

        <div class="form-grid-2">
          <div class="field">
            <label>Experience (years)</label>
            <input v-model="form.experienceYears" class="input" type="number" min="0" max="70" />
          </div>
          <div class="field">
            <label>Stage</label>
            <select v-model="form.status" class="select">
              <option v-for="st in stageOptions" :key="st.stageKey" :value="st.stageKey">{{ st.name }}</option>
            </select>
          </div>
        </div>

        <div class="field">
          <label>Skills (comma-separated)</label>
          <input v-model="form.skills" class="input" type="text" />
        </div>

        <div class="form-grid-2">
          <div class="field">
            <label>LinkedIn URL</label>
            <input v-model="form.linkedinUrl" class="input" type="url" @input="clearFieldError('linkedinUrl')" />
            <span v-if="fieldErrors.linkedinUrl" class="field-error">{{ fieldErrors.linkedinUrl }}</span>
          </div>
          <div class="field">
            <label>GitHub URL</label>
            <input v-model="form.githubUrl" class="input" type="url" @input="clearFieldError('githubUrl')" />
            <span v-if="fieldErrors.githubUrl" class="field-error">{{ fieldErrors.githubUrl }}</span>
          </div>
        </div>

        <div class="form-grid-2">
          <div class="field">
            <label>Portfolio URL</label>
            <input v-model="form.portfolioUrl" class="input" type="url" @input="clearFieldError('portfolioUrl')" />
            <span v-if="fieldErrors.portfolioUrl" class="field-error">{{ fieldErrors.portfolioUrl }}</span>
          </div>
          <div class="field">
            <label>Nationality</label>
            <select v-model="form.nationality" class="select">
              <option value="">Select country</option>
              <option v-for="country in countries" :key="country" :value="country">{{ country }}</option>
            </select>
          </div>
        </div>

        <div v-if="candidate.canViewSalary" class="form-grid-2">
          <div class="field">
            <label>Current Salary Amount</label>
            <input v-model="form.currentSalaryAmount" class="input" type="number" min="0" step="0.01" @input="clearFieldError('currentSalaryAmount')" />
            <span v-if="fieldErrors.currentSalaryAmount" class="field-error">{{ fieldErrors.currentSalaryAmount }}</span>
          </div>
          <div class="field">
            <label>Currency</label>
            <select v-model="form.currentSalaryCurrency" class="select">
              <option v-for="cur in currencies" :key="cur" :value="cur">{{ cur }}</option>
            </select>
          </div>
        </div>

        <div v-if="isAdmin" class="compliance-box">
          <div class="section-title">Compliance Fields (Admin Only)</div>
          <div class="form-grid-2">
            <div class="field">
              <label>Date of Birth</label>
              <input v-model="form.dateOfBirth" class="input" type="date" />
            </div>
            <div class="field">
              <label>Gender</label>
              <select v-model="form.gender" class="select">
                <option value="">Not specified</option>
                <option v-for="g in genders" :key="g" :value="g">{{ g }}</option>
              </select>
            </div>
          </div>
        </div>

        <div class="field">
          <label>Notes</label>
          <textarea v-model="form.notes" class="textarea" rows="3" />
        </div>

        <div class="form-footer">
          <button type="button" class="btn btn-secondary" @click="isEditing = false; populateForm(candidate)">
            Cancel
          </button>
          <button type="submit" class="btn btn-primary" :disabled="saving">
            {{ saving ? 'Saving...' : 'Save Changes' }}
          </button>
        </div>
      </form>

      <!-- FULL-PAGE VIEW MODE (2-Column Layout: Left = Candidate Details, Right = Recruiter Notes) -->
      <div v-else class="detail-grid">
        <div class="detail-main">
          <div class="left-top-grid">
            <section class="panel">
              <h3 class="card-title">Contact &amp; Identity</h3>
              <dl class="info-grid">
                <div><dt>Primary Email</dt><dd>{{ candidate.email }}</dd></div>
                <div><dt>Secondary Email</dt><dd>{{ candidate.secondaryEmail || '—' }}</dd></div>
                <div><dt>Primary Phone</dt><dd>{{ candidate.phone || '—' }}</dd></div>
                <div><dt>Secondary Phone</dt><dd>{{ candidate.secondaryPhone || '—' }}</dd></div>
                <div><dt>Location</dt><dd>{{ candidate.location || '—' }}</dd></div>
                <div><dt>Nationality</dt><dd>{{ candidate.nationality || '—' }}</dd></div>
              </dl>
            </section>

            <div class="left-side-stack">
              <section class="panel">
                <h3 class="card-title">Hiring Stage</h3>
                <div class="field">
                  <label>Move to stage</label>
                  <select
                    class="select"
                    :value="candidate.status"
                    @change="handleQuickStageChange($event.target.value)"
                  >
                    <option v-for="st in stageOptions" :key="st.stageKey" :value="st.stageKey">
                      {{ st.name }}
                    </option>
                  </select>
                </div>
              </section>

              <section v-if="candidate.canViewSalary" class="panel">
                <h3 class="card-title">Compensation</h3>
                <div class="salary-value">
                  {{ formatSalary(candidate.currentSalaryAmount, candidate.currentSalaryCurrency) }}
                </div>
                <p class="salary-note">Visible to owner recruiter &amp; admin only. Excluded from client exports.</p>
              </section>
            </div>
          </div>

          <div class="two-col-cards">
            <section class="panel">
              <div class="card-title-row">
                <h3 class="card-title" style="margin: 0">Resume</h3>
                <button
                  type="button"
                  class="btn btn-secondary btn-xs"
                  :disabled="uploadingResume"
                  @click="resumeInput?.click()"
                >
                  {{ uploadingResume ? 'Uploading...' : resumeFiles.length ? 'Upload New' : 'Upload Resume' }}
                </button>
                <input
                  ref="resumeInput"
                  type="file"
                  accept=".pdf,.doc,.docx,.txt,.rtf"
                  hidden
                  @change="handleFileUpload($event, 'RESUME')"
                />
              </div>

              <div v-if="resumeFiles.length" class="file-list">
                <div v-for="file in resumeFiles" :key="file.id" class="file-item resume-item">
                  <div class="file-icon">PDF</div>
                  <div class="file-info">
                    <div class="file-name" :title="file.fileName">{{ file.fileName }}</div>
                    <div class="file-meta">
                      {{ formatBytes(file.fileSize) }} · {{ file.uploadedByName }}
                    </div>
                  </div>
                  <div class="file-actions">
                    <button type="button" class="file-action-btn" title="Download" @click="handleDownload(file)">
                      ↓
                    </button>
                    <button
                      type="button"
                      class="file-action-btn danger"
                      title="Delete"
                      @click="handleDeleteAttachment(file)"
                    >
                      ✕
                    </button>
                  </div>
                </div>
              </div>
              <div v-else class="upload-empty" @click="resumeInput?.click()">
                <span>No resume uploaded yet</span>
                <small>Click to upload PDF, DOC, or DOCX (max 10 MB)</small>
              </div>
            </section>

            <section class="panel">
              <div class="card-title-row">
                <h3 class="card-title" style="margin: 0">Additional Attachments</h3>
                <button
                  type="button"
                  class="btn btn-secondary btn-xs"
                  :disabled="uploadingOther"
                  @click="otherFileInput?.click()"
                >
                  {{ uploadingOther ? 'Uploading...' : '+ Add File' }}
                </button>
                <input
                  ref="otherFileInput"
                  type="file"
                  hidden
                  @change="handleFileUpload($event, 'OTHER')"
                />
              </div>

              <div v-if="otherFiles.length" class="file-list">
                <div v-for="file in otherFiles" :key="file.id" class="file-item">
                  <div class="file-icon other">FILE</div>
                  <div class="file-info">
                    <div class="file-name" :title="file.fileName">{{ file.fileName }}</div>
                    <div class="file-meta">
                      {{ formatBytes(file.fileSize) }} · {{ file.uploadedByName }}
                    </div>
                  </div>
                  <div class="file-actions">
                    <button type="button" class="file-action-btn" title="Download" @click="handleDownload(file)">
                      ↓
                    </button>
                    <button
                      type="button"
                      class="file-action-btn danger"
                      title="Delete"
                      @click="handleDeleteAttachment(file)"
                    >
                      ✕
                    </button>
                  </div>
                </div>
              </div>
              <div v-else class="upload-empty" @click="otherFileInput?.click()">
                <span>No additional files</span>
                <small>Offer letters, portfolios, certificates, work samples</small>
              </div>
            </section>
          </div>

          <div class="two-col-cards">
            <section class="panel">
              <h3 class="card-title">Skills</h3>
              <div v-if="skillList.length" class="skill-chips">
                <span v-for="skill in skillList" :key="skill" class="skill-chip">{{ skill }}</span>
              </div>
              <p v-else class="muted">No skills listed yet.</p>
            </section>

            <section class="panel">
              <h3 class="card-title">Social &amp; Portfolio</h3>
              <div class="links-stack">
                <a v-if="candidate.linkedinUrl" :href="candidate.linkedinUrl" target="_blank" rel="noopener" class="link-row">
                  <span>LinkedIn</span><span>↗</span>
                </a>
                <a v-if="candidate.githubUrl" :href="candidate.githubUrl" target="_blank" rel="noopener" class="link-row">
                  <span>GitHub</span><span>↗</span>
                </a>
                <a v-if="candidate.portfolioUrl" :href="candidate.portfolioUrl" target="_blank" rel="noopener" class="link-row">
                  <span>Portfolio</span><span>↗</span>
                </a>
                <p v-if="!candidate.linkedinUrl && !candidate.githubUrl && !candidate.portfolioUrl" class="muted">
                  No links added.
                </p>
              </div>
            </section>
          </div>

          <section v-if="isAdmin" class="panel compliance-panel">
            <h3 class="card-title">Compliance Details (Admin Only)</h3>
            <dl class="info-grid">
              <div><dt>Date of Birth</dt><dd>{{ candidate.dateOfBirth || '—' }}</dd></div>
              <div><dt>Gender</dt><dd>{{ candidate.gender || '—' }}</dd></div>
            </dl>
          </section>
        </div>

        <!-- RIGHT PANE: Dedicated Recruiter Notes -->
        <aside class="detail-side">
          <section class="panel notes-pane">
            <div class="card-title-row">
              <h3 class="card-title" style="margin: 0">Recruiter Notes</h3>
              <span class="count-pill">{{ notes.length }}</span>
            </div>

            <form class="note-composer" @submit.prevent="handleAddNote">
              <textarea
                v-model="newNoteContent"
                class="textarea note-input"
                rows="3"
                placeholder="Add an interview note, screening takeaway, or follow-up reminder..."
              />
              <div class="note-composer-actions">
                <span class="muted">Visible to your team</span>
                <button
                  type="submit"
                  class="btn btn-primary btn-sm"
                  :disabled="addingNote || !newNoteContent.trim()"
                >
                  {{ addingNote ? 'Adding...' : 'Add Note' }}
                </button>
              </div>
            </form>

            <div v-if="candidate.notes" class="legacy-note">
              <div class="legacy-note-label">Initial Profile Note</div>
              <div class="note-body">{{ candidate.notes }}</div>
            </div>

            <div v-if="notes.length" class="notes-timeline">
              <article v-for="note in notes" :key="note.id" class="note-card">
                <div class="note-avatar">{{ authorInitials(note.authorName) }}</div>
                <div class="note-content">
                  <div class="note-meta">
                    <strong>{{ note.authorName }}</strong>
                    <span class="note-time">{{ formatDateTime(note.createdAt) }}</span>
                    <button
                      type="button"
                      class="note-delete-btn"
                      title="Delete note"
                      @click="handleDeleteNote(note.id)"
                    >
                      ✕
                    </button>
                  </div>
                  <p class="note-body">{{ note.content }}</p>
                </div>
              </article>
            </div>
            <p v-else-if="!candidate.notes" class="muted" style="margin-top: 0.75rem">
              No recruiter notes yet. Add your first note above.
            </p>
          </section>
        </aside>
      </div>
    </template>
  </div>
</template>

<style scoped>
.detail-page {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
  width: 100%;
}

.back-btn {
  background: transparent;
  border: none;
  color: var(--slate-600);
  font: inherit;
  font-size: 0.88rem;
  font-weight: 600;
  cursor: pointer;
  padding: 0.25rem 0;
}

.back-btn:hover {
  color: var(--brand-600);
}

.hero-card {
  background: #ffffff;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-lg);
  padding: 1.5rem 1.75rem;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1.25rem;
  flex-wrap: wrap;
  box-shadow: var(--shadow-sm);
}

.hero-left {
  display: flex;
  align-items: center;
  gap: 1.15rem;
}

.avatar-xl {
  width: 60px;
  height: 60px;
  border-radius: 999px;
  background: var(--brand-600);
  color: #ffffff;
  font-size: 1.25rem;
  font-weight: 700;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.hero-name-row {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  flex-wrap: wrap;
}

.hero-name-row h1 {
  margin: 0;
  font-size: 1.5rem;
  letter-spacing: -0.02em;
}

.stage-pill {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
  padding: 0.2rem 0.65rem;
  border-radius: 999px;
  background: var(--slate-100);
  color: var(--slate-800);
  font-size: 0.78rem;
  font-weight: 600;
}

.stage-dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
}

.hero-sub {
  margin: 0.25rem 0 0;
  color: var(--slate-500);
  font-size: 0.9rem;
}

.hero-actions {
  display: flex;
  gap: 0.65rem;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 390px;
  gap: 1.25rem;
  align-items: start;
}

.left-top-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(240px, 1fr);
  gap: 1.25rem;
  align-items: start;
}

.left-side-stack {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.two-col-cards {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 1.25rem;
  align-items: start;
}

.notes-pane {
  position: sticky;
  top: 1rem;
  max-height: calc(100vh - 110px);
  display: flex;
  flex-direction: column;
}

.notes-pane .notes-timeline {
  overflow-y: auto;
  padding-right: 0.25rem;
}

@media (max-width: 1100px) {
  .detail-grid,
  .left-top-grid,
  .two-col-cards {
    grid-template-columns: 1fr;
  }

  .notes-pane {
    position: static;
    max-height: none;
  }
}

.detail-main,
.detail-side {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.panel {
  background: #ffffff;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-lg);
  padding: 1.35rem 1.5rem;
  box-shadow: var(--shadow-sm);
}

.loading-panel {
  text-align: center;
  padding: 3rem;
  color: var(--slate-500);
}

.card-title {
  margin: 0 0 1rem;
  font-size: 0.95rem;
  font-weight: 700;
  color: var(--slate-900);
}

.info-grid {
  margin: 0;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 1rem 1.25rem;
}

.info-grid dt {
  font-size: 0.75rem;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: var(--slate-500);
}

.info-grid dd {
  margin: 0.25rem 0 0;
  font-size: 0.92rem;
  font-weight: 500;
  color: var(--slate-900);
}

.skill-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
}

.skill-chip {
  font-size: 0.78rem;
  font-weight: 600;
  background: var(--brand-50);
  color: var(--brand-700);
  padding: 0.22rem 0.65rem;
  border-radius: 999px;
}

.notes-label {
  font-size: 0.75rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: var(--slate-500);
  margin-bottom: 0.45rem;
}

.notes-box {
  background: var(--slate-50);
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-sm);
  padding: 0.85rem 1rem;
  font-size: 0.9rem;
  color: var(--slate-700);
  white-space: pre-wrap;
}

.links-stack {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.link-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.6rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--slate-200);
  background: var(--slate-50);
  font-size: 0.88rem;
  font-weight: 600;
}

.link-row:hover {
  border-color: var(--brand-500);
  background: var(--brand-50);
  text-decoration: none;
}

.salary-value {
  font-size: 1.4rem;
  font-weight: 700;
  color: var(--slate-900);
}

.salary-note {
  margin: 0.4rem 0 0;
  font-size: 0.78rem;
  color: var(--slate-500);
}

.compliance-panel {
  background: #fffbeb;
  border-color: #fde68a;
}

.compliance-box {
  background: #fffbeb;
  border: 1px solid #fde68a;
  border-radius: var(--radius-sm);
  padding: 1rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.section-title {
  font-size: 0.74rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: var(--brand-600);
}

.edit-form {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.panel-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.panel-title-row h3 {
  margin: 0;
}

.form-footer {
  display: flex;
  justify-content: flex-end;
  gap: 0.75rem;
  padding-top: 0.5rem;
}

.btn-danger {
  background: var(--rose-600);
  color: #ffffff;
}

.btn-danger:hover:not(:disabled) {
  background: var(--rose-700);
}

.muted {
  color: var(--slate-500);
  margin: 0;
}

@media (max-width: 960px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}
.card-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
  margin-bottom: 0.9rem;
}

.count-pill {
  padding: 0.12rem 0.5rem;
  border-radius: 999px;
  background: var(--slate-100);
  color: var(--slate-700);
  font-size: 0.75rem;
  font-weight: 700;
}

.btn-sm {
  padding: 0.42rem 0.85rem;
  font-size: 0.82rem;
}

.btn-xs {
  padding: 0.3rem 0.65rem;
  font-size: 0.76rem;
}

.note-composer {
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
  margin-bottom: 1rem;
}

.note-input {
  resize: vertical;
  min-height: 76px;
}

.note-composer-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
}

.legacy-note {
  background: var(--slate-50);
  border: 1px dashed var(--slate-200);
  border-radius: var(--radius-md);
  padding: 0.75rem 0.9rem;
  margin-bottom: 0.85rem;
}

.legacy-note-label {
  font-size: 0.72rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: var(--slate-500);
  margin-bottom: 0.25rem;
}

.notes-timeline {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.note-card {
  display: flex;
  gap: 0.75rem;
  padding: 0.85rem 0.95rem;
  background: var(--slate-50);
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-md);
}

.note-avatar {
  width: 32px;
  height: 32px;
  border-radius: 999px;
  background: var(--brand-50);
  color: var(--brand-700);
  font-size: 0.74rem;
  font-weight: 700;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.note-content {
  flex: 1;
  min-width: 0;
}

.note-meta {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.8rem;
  margin-bottom: 0.3rem;
}

.note-time {
  color: var(--slate-500);
  font-size: 0.75rem;
}

.note-delete-btn {
  margin-left: auto;
  background: transparent;
  border: none;
  color: var(--slate-400);
  cursor: pointer;
  font-size: 0.8rem;
  padding: 0.1rem 0.25rem;
  border-radius: 4px;
}

.note-delete-btn:hover {
  color: var(--rose-600);
  background: #fee2e2;
}

.note-body {
  margin: 0;
  font-size: 0.88rem;
  color: var(--slate-800);
  white-space: pre-wrap;
  line-height: 1.48;
}

.file-list {
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
}

.file-item {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  padding: 0.65rem 0.75rem;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-md);
  background: var(--slate-50);
}

.resume-item {
  border-color: #c7d2fe;
  background: #eef2ff;
}

.file-icon {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: var(--brand-600);
  color: #ffffff;
  font-size: 0.64rem;
  font-weight: 800;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.file-icon.other {
  background: var(--slate-700);
}

.file-info {
  flex: 1;
  min-width: 0;
}

.file-name {
  font-size: 0.82rem;
  font-weight: 600;
  color: var(--slate-900);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.file-meta {
  font-size: 0.72rem;
  color: var(--slate-500);
}

.file-actions {
  display: flex;
  gap: 0.25rem;
}

.file-action-btn {
  width: 26px;
  height: 26px;
  border-radius: 6px;
  border: 1px solid var(--slate-200);
  background: #ffffff;
  color: var(--slate-700);
  font-size: 0.78rem;
  font-weight: 700;
  cursor: pointer;
  display: grid;
  place-items: center;
}

.file-action-btn:hover {
  border-color: var(--brand-500);
  color: var(--brand-600);
}

.file-action-btn.danger:hover {
  border-color: var(--rose-600);
  color: var(--rose-600);
  background: #fef2f2;
}

.upload-empty {
  border: 1.5px dashed var(--slate-300);
  border-radius: var(--radius-md);
  padding: 1rem 0.75rem;
  text-align: center;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
  transition: border-color 0.15s ease, background-color 0.15s ease;
}

.upload-empty:hover {
  border-color: var(--brand-500);
  background: var(--brand-50);
}

.upload-empty span {
  font-size: 0.84rem;
  font-weight: 600;
  color: var(--slate-700);
}

.upload-empty small {
  font-size: 0.74rem;
  color: var(--slate-500);
}
</style>

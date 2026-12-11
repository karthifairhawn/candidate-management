<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { apiRequest } from '../services/api'

const props = defineProps({
  searchQuery: { type: String, default: '' },
  filters: {
    type: Object,
    default: () => ({ skills: '', minExperience: '', status: '' }),
  },
  stages: {
    type: Array,
    default: () => [],
  },
  isAdmin: { type: Boolean, default: false },
  organisationName: { type: String, default: '' },
})

const emit = defineEmits(['count-updated', 'reset-filters'])

const candidates = ref([])
const loading = ref(false)
const listError = ref('')

// View mode: 'list' | 'kanban'
const viewMode = ref('list')
const draggingId = ref(null)
const dragOverStage = ref(null)

// Modal state: null | 'add' | 'profile'
const modalMode = ref(null)
const selectedCandidate = ref(null)
const isEditingProfile = ref(false)
const saving = ref(false)
const deleting = ref(false)
const formError = ref('')
const fieldErrors = ref({})

const fallbackStages = [
  { stageKey: 'NEW', name: 'New', color: '#6366F1', isDefault: true },
  { stageKey: 'SCREENING', name: 'Screening', color: '#0EA5E9', isDefault: false },
  { stageKey: 'INTERVIEW', name: 'Interview', color: '#F59E0B', isDefault: false },
  { stageKey: 'OFFER', name: 'Offer', color: '#8B5CF6', isDefault: false },
  { stageKey: 'HIRED', name: 'Hired', color: '#10B981', isDefault: false },
  { stageKey: 'REJECTED', name: 'Rejected', color: '#EF4444', isDefault: false },
]

const stageDefinitions = computed(() => {
  const list = props.stages?.length ? props.stages : fallbackStages
  return list.map((s) => ({
    key: s.stageKey,
    label: s.name,
    color: s.color || '#6366F1',
    isDefault: Boolean(s.isDefault),
  }))
})

const defaultStageKey = computed(() => {
  const def = stageDefinitions.value.find((s) => s.isDefault)
  return def ? def.key : stageDefinitions.value[0]?.key || 'NEW'
})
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

const emptyForm = () => ({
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

const form = reactive(emptyForm())

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const E164_REGEX = /^\+[1-9]\d{6,14}$/
const LINKEDIN_REGEX = /^https?:\/\/([a-zA-Z0-9-]+\.)?linkedin\.com\/.+$/
const GITHUB_REGEX = /^https?:\/\/(www\.)?github\.com\/.+$/
const URL_REGEX = /^https?:\/\/.+$/

const activeFilterCount = computed(() => {
  let count = 0
  if (props.filters.skills?.trim()) count++
  if (props.filters.minExperience !== '' && props.filters.minExperience !== null) count++
  if (props.filters.status) count++
  return count
})

const hasActiveSearchOrFilter = computed(() => Boolean(props.searchQuery.trim() || activeFilterCount.value > 0))

const candidatesByStage = computed(() => {
  const grouped = {}
  for (const stage of stageDefinitions.value) {
    grouped[stage.key] = []
  }
  const fallbackKey = defaultStageKey.value
  for (const c of candidates.value) {
    const key = grouped[c.status] ? c.status : fallbackKey
    if (grouped[key]) {
      grouped[key].push(c)
    }
  }
  return grouped
})

let fetchTimer = null

async function fetchCandidates() {
  loading.value = true
  listError.value = ''
  try {
    const params = new URLSearchParams()
    if (props.searchQuery.trim()) params.set('q', props.searchQuery.trim())
    if (props.filters.status) params.set('status', props.filters.status)
    if (props.filters.skills?.trim()) params.set('skills', props.filters.skills.trim())
    if (props.filters.minExperience !== '' && props.filters.minExperience !== null) {
      params.set('minExperience', String(props.filters.minExperience))
    }

    const qs = params.toString()
    candidates.value = await apiRequest(`/candidates${qs ? `?${qs}` : ''}`)
    emit('count-updated', candidates.value.length)
  } catch (err) {
    listError.value = err.message || 'Failed to load candidates'
  } finally {
    loading.value = false
  }
}

function scheduleFetch() {
  clearTimeout(fetchTimer)
  fetchTimer = setTimeout(fetchCandidates, 200)
}

watch(
  () => [props.searchQuery, props.filters.skills, props.filters.minExperience, props.filters.status],
  scheduleFetch
)

function openAddModal(initialStage = null) {
  Object.assign(form, emptyForm(), { status: initialStage || defaultStageKey.value })
  formError.value = ''
  fieldErrors.value = {}
  selectedCandidate.value = null
  isEditingProfile.value = false
  modalMode.value = 'add'
}

function openProfileModal(candidate, editImmediately = false) {
  selectedCandidate.value = candidate
  Object.assign(form, {
    firstName: candidate.firstName || '',
    lastName: candidate.lastName || '',
    email: candidate.email || '',
    secondaryEmail: candidate.secondaryEmail || '',
    phone: candidate.phone || '',
    secondaryPhone: candidate.secondaryPhone || '',
    currentTitle: candidate.currentTitle || '',
    location: candidate.location || '',
    skills: candidate.skills || '',
    experienceYears: candidate.experienceYears ?? '',
    status: candidate.status || 'NEW',
    notes: candidate.notes || '',
    dateOfBirth: candidate.dateOfBirth || '',
    gender: candidate.gender || '',
    nationality: candidate.nationality || '',
    linkedinUrl: candidate.linkedinUrl || '',
    githubUrl: candidate.githubUrl || '',
    portfolioUrl: candidate.portfolioUrl || '',
    currentSalaryAmount: candidate.currentSalaryAmount ?? '',
    currentSalaryCurrency: candidate.currentSalaryCurrency || 'USD',
  })
  formError.value = ''
  fieldErrors.value = {}
  isEditingProfile.value = editImmediately
  modalMode.value = 'profile'
}

function closeModal() {
  modalMode.value = null
  selectedCandidate.value = null
  isEditingProfile.value = false
}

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
    errors.linkedinUrl = 'Must be a valid linkedin.com URL (https://linkedin.com/...)'
  }
  if (form.githubUrl.trim() && !GITHUB_REGEX.test(form.githubUrl.trim())) {
    errors.githubUrl = 'Must be a valid github.com URL (https://github.com/...)'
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

function buildPayload() {
  return {
    firstName: form.firstName.trim(),
    lastName: form.lastName.trim(),
    email: form.email.trim(),
    secondaryEmail: modalMode.value === 'profile' ? form.secondaryEmail.trim() || null : null,
    phone: form.phone.trim() || null,
    secondaryPhone: modalMode.value === 'profile' ? form.secondaryPhone.trim() || null : null,
    currentTitle: form.currentTitle.trim() || null,
    location: form.location.trim() || null,
    skills: form.skills.trim() || null,
    experienceYears: form.experienceYears === '' ? null : Number(form.experienceYears),
    status: form.status || 'NEW',
    notes: form.notes.trim() || null,
    dateOfBirth: modalMode.value === 'profile' && props.isAdmin ? form.dateOfBirth || null : null,
    gender: modalMode.value === 'profile' && props.isAdmin ? form.gender || null : null,
    nationality: modalMode.value === 'profile' ? form.nationality || null : null,
    linkedinUrl: form.linkedinUrl.trim() || null,
    githubUrl: form.githubUrl.trim() || null,
    portfolioUrl: form.portfolioUrl.trim() || null,
    currentSalaryAmount: form.currentSalaryAmount === '' ? null : Number(form.currentSalaryAmount),
    currentSalaryCurrency: form.currentSalaryAmount === '' ? null : form.currentSalaryCurrency || 'USD',
  }
}

async function handleSave() {
  formError.value = ''
  if (!validateForm()) return

  saving.value = true
  try {
    const payload = buildPayload()
    if (modalMode.value === 'add') {
      await apiRequest('/candidates', {
        method: 'POST',
        body: JSON.stringify(payload),
      })
      closeModal()
      await fetchCandidates()
    } else if (selectedCandidate.value) {
      const updated = await apiRequest(`/candidates/${selectedCandidate.value.id}`, {
        method: 'PUT',
        body: JSON.stringify(payload),
      })
      selectedCandidate.value = updated
      isEditingProfile.value = false
      await fetchCandidates()
    }
  } catch (err) {
    formError.value = err.message || 'Failed to save candidate'
    if (err.fieldErrors) fieldErrors.value = err.fieldErrors
  } finally {
    saving.value = false
  }
}

async function moveCandidateStage(candidate, newStage) {
  if (!candidate || candidate.status === newStage) return
  const previousStage = candidate.status
  candidate.status = newStage
  listError.value = ''

  try {
    const payload = {
      firstName: candidate.firstName,
      lastName: candidate.lastName,
      email: candidate.email,
      secondaryEmail: candidate.secondaryEmail || null,
      phone: candidate.phone || null,
      secondaryPhone: candidate.secondaryPhone || null,
      currentTitle: candidate.currentTitle || null,
      location: candidate.location || null,
      skills: candidate.skills || null,
      experienceYears: candidate.experienceYears,
      status: newStage,
      notes: candidate.notes || null,
      dateOfBirth: candidate.dateOfBirth || null,
      gender: candidate.gender || null,
      nationality: candidate.nationality || null,
      linkedinUrl: candidate.linkedinUrl || null,
      githubUrl: candidate.githubUrl || null,
      portfolioUrl: candidate.portfolioUrl || null,
      currentSalaryAmount: candidate.currentSalaryAmount,
      currentSalaryCurrency: candidate.currentSalaryCurrency || null,
    }
    const updated = await apiRequest(`/candidates/${candidate.id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    })
    Object.assign(candidate, updated)
  } catch (err) {
    candidate.status = previousStage
    listError.value = err.message || 'Could not update candidate stage'
  }
}

function onDragStart(candidate, event) {
  draggingId.value = candidate.id
  event.dataTransfer.effectAllowed = 'move'
  event.dataTransfer.setData('text/plain', String(candidate.id))
}

function onDragOver(stageKey) {
  dragOverStage.value = stageKey
}

function onDragLeave(stageKey) {
  if (dragOverStage.value === stageKey) {
    dragOverStage.value = null
  }
}

function onDrop(stageKey) {
  const id = draggingId.value
  draggingId.value = null
  dragOverStage.value = null
  if (!id) return
  const candidate = candidates.value.find((c) => c.id === id)
  if (candidate) {
    moveCandidateStage(candidate, stageKey)
  }
}

async function handleDelete(candidate) {
  if (!confirm(`Delete candidate ${candidate.firstName} ${candidate.lastName}?`)) return
  deleting.value = true
  try {
    await apiRequest(`/candidates/${candidate.id}`, { method: 'DELETE' })
    closeModal()
    await fetchCandidates()
  } catch (err) {
    formError.value = err.message || 'Failed to delete candidate'
  } finally {
    deleting.value = false
  }
}

function formatSkills(skills, limit = 4) {
  if (!skills) return []
  return skills
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
    .slice(0, limit)
}

function formatSalary(amount, currency) {
  if (amount == null) return '—'
  return `${currency || 'USD'} ${Number(amount).toLocaleString()}`
}

function getStageMeta(stageKey) {
  return stageDefinitions.value.find((s) => s.key === stageKey) || stageDefinitions.value[0] || { key: 'NEW', label: 'New', color: '#6366F1' }
}

function getInitials(firstName, lastName) {
  return `${firstName?.[0] || ''}${lastName?.[0] || ''}`.toUpperCase() || 'C'
}

onMounted(fetchCandidates)
</script>

<template>
  <div class="candidates-wrap">
    <!-- Header Bar -->
    <div class="canvas-header">
      <div>
        <div class="title-row">
          <h1>Candidates</h1>
          <span class="count-pill">{{ candidates.length }}</span>
        </div>
        <p class="muted">
          Track, search, and move candidates across hiring stages in <strong>{{ organisationName }}</strong>.
        </p>
      </div>

      <div class="header-actions">
        <div class="view-switcher" role="tablist" aria-label="Candidate view mode">
          <button
            type="button"
            class="view-btn"
            :class="{ active: viewMode === 'list' }"
            title="List view"
            aria-label="List view"
            @click="viewMode = 'list'"
          >
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="8" y1="6" x2="21" y2="6" />
              <line x1="8" y1="12" x2="21" y2="12" />
              <line x1="8" y1="18" x2="21" y2="18" />
              <line x1="3" y1="6" x2="3.01" y2="6" />
              <line x1="3" y1="12" x2="3.01" y2="12" />
              <line x1="3" y1="18" x2="3.01" y2="18" />
            </svg>
          </button>
          <button
            type="button"
            class="view-btn"
            :class="{ active: viewMode === 'kanban' }"
            title="Kanban view"
            aria-label="Kanban view"
            @click="viewMode = 'kanban'"
          >
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
              <rect x="3" y="3" width="5" height="18" rx="1" />
              <rect x="10" y="3" width="5" height="12" rx="1" />
              <rect x="17" y="3" width="4" height="15" rx="1" />
            </svg>
          </button>
        </div>

        <button type="button" class="btn btn-primary" @click="openAddModal('NEW')">+ Add Candidate</button>
      </div>
    </div>

    <!-- Active Search / Filter Chips -->
    <div v-if="hasActiveSearchOrFilter" class="active-criteria">
      <span v-if="searchQuery" class="chip">Search: "{{ searchQuery }}"</span>
      <span v-if="filters.skills" class="chip">Skills: {{ filters.skills }}</span>
      <span v-if="filters.minExperience !== ''" class="chip">Min Exp: {{ filters.minExperience }} yrs</span>
      <span v-if="filters.status" class="chip">Stage: {{ getStageMeta(filters.status).label }}</span>
      <button type="button" class="text-btn" @click="emit('reset-filters')">Clear all</button>
    </div>

    <div v-if="listError" class="alert alert-error">{{ listError }}</div>

    <!-- LOADING -->
    <section v-if="loading" class="panel loading-panel">
      Loading candidates...
    </section>

    <!-- RICH EMPTY STATE -->
    <section v-else-if="candidates.length === 0" class="empty-hero">
      <template v-if="hasActiveSearchOrFilter">
        <svg viewBox="0 0 200 130" width="200" height="130" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
          <circle cx="92" cy="58" r="34" fill="#EEF2FF" stroke="#6366F1" stroke-width="2" />
          <line x1="118" y1="84" x2="144" y2="110" stroke="#4F46E5" stroke-width="6" stroke-linecap="round" />
          <line x1="80" y1="58" x2="104" y2="58" stroke="#94A3B8" stroke-width="3" stroke-linecap="round" />
        </svg>
        <h2>No matching candidates</h2>
        <p class="empty-desc">
          We couldn't find any candidates matching your current search or stage filters.
        </p>
        <div class="empty-actions">
          <button type="button" class="btn btn-secondary" @click="emit('reset-filters')">
            Clear Search &amp; Filters
          </button>
          <button type="button" class="btn btn-primary" @click="openAddModal('NEW')">
            + Add Candidate
          </button>
        </div>
      </template>

      <template v-else>
        <svg class="empty-art" viewBox="0 0 420 180" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
          <rect x="12" y="14" width="120" height="152" rx="14" fill="#F8FAFC" stroke="#E2E8F0" />
          <circle cx="32" cy="34" r="5" fill="#6366F1" />
          <rect x="44" y="30" width="54" height="8" rx="4" fill="#CBD5E1" />
          <rect x="24" y="52" width="96" height="46" rx="10" fill="#FFFFFF" stroke="#E2E8F0" />
          <circle cx="42" cy="70" r="9" fill="#EEF2FF" />
          <rect x="58" y="65" width="48" height="6" rx="3" fill="#4F46E5" />
          <rect x="58" y="76" width="36" height="5" rx="2.5" fill="#CBD5E1" />
          <rect x="24" y="108" width="96" height="46" rx="10" fill="#FFFFFF" stroke="#E2E8F0" />
          <circle cx="42" cy="126" r="9" fill="#ECFDF5" />
          <rect x="58" y="121" width="44" height="6" rx="3" fill="#10B981" />
          <rect x="58" y="132" width="32" height="5" rx="2.5" fill="#CBD5E1" />

          <rect x="150" y="14" width="120" height="152" rx="14" fill="#EEF2FF" stroke="#C7D2FE" />
          <circle cx="170" cy="34" r="5" fill="#F59E0B" />
          <rect x="182" y="30" width="60" height="8" rx="4" fill="#818CF8" />
          <rect x="162" y="52" width="96" height="58" rx="10" fill="#FFFFFF" stroke="#6366F1" stroke-width="1.5" />
          <circle cx="180" cy="72" r="10" fill="#4F46E5" />
          <rect x="196" y="66" width="50" height="6" rx="3" fill="#0F172A" />
          <rect x="196" y="77" width="38" height="5" rx="2.5" fill="#94A3B8" />
          <rect x="172" y="92" width="34" height="10" rx="5" fill="#EEF2FF" />
          <rect x="212" y="92" width="36" height="10" rx="5" fill="#ECFDF5" />

          <rect x="288" y="14" width="120" height="152" rx="14" fill="#F8FAFC" stroke="#E2E8F0" />
          <circle cx="308" cy="34" r="5" fill="#10B981" />
          <rect x="320" y="30" width="48" height="8" rx="4" fill="#CBD5E1" />
          <rect x="300" y="52" width="96" height="46" rx="10" fill="#FFFFFF" stroke="#A7F3D0" />
          <circle cx="318" cy="75" r="10" fill="#10B981" />
          <path d="M314 75l3 3 5-6" stroke="#FFFFFF" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
          <rect x="334" y="69" width="48" height="6" rx="3" fill="#047857" />
          <rect x="334" y="80" width="34" height="5" rx="2.5" fill="#94A3B8" />
        </svg>

        <h2>Build your candidate pipeline</h2>
        <p class="empty-desc">
          Start adding candidates to <strong>{{ organisationName }}</strong>. Track them in a clean
          table or drag them across hiring stages in Kanban view.
        </p>

        <button type="button" class="btn btn-primary btn-lg" @click="openAddModal('NEW')">
          + Add Your First Candidate
        </button>

      </template>
    </section>

    <!-- VIEW 1: FULL-WIDTH LISTING VIEW -->
    <section v-else-if="viewMode === 'list'" class="panel table-panel">
      <div class="table-wrap">
        <table class="data-table">
          <thead>
            <tr>
              <th>Candidate</th>
              <th>Role &amp; Location</th>
              <th>Skills</th>
              <th>Experience</th>
              <th>Stage</th>
              <th>Links</th>
              <th style="text-align: right">Actions</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="c in candidates" :key="c.id" class="clickable-row" @click="openProfileModal(c)">
              <td>
                <div class="member-cell">
                  <div class="avatar avatar-sm">{{ getInitials(c.firstName, c.lastName) }}</div>
                  <div>
                    <div class="member-name">{{ c.firstName }} {{ c.lastName }}</div>
                    <div class="sub-text">{{ c.email }}</div>
                  </div>
                </div>
              </td>
              <td>
                <div class="role-text">{{ c.currentTitle || '—' }}</div>
                <div class="sub-text">{{ c.location || '' }}</div>
              </td>
              <td>
                <div class="skill-chips">
                  <span v-for="skill in formatSkills(c.skills)" :key="skill" class="skill-chip">
                    {{ skill }}
                  </span>
                </div>
              </td>
              <td>{{ c.experienceYears != null ? `${c.experienceYears} yrs` : '—' }}</td>
              <td @click.stop>
                <select
                  class="stage-select"
                  :value="c.status"
                  @change="moveCandidateStage(c, $event.target.value)"
                >
                  <option v-for="stage in stageDefinitions" :key="stage.key" :value="stage.key">
                    {{ stage.label }}
                  </option>
                </select>
              </td>
              <td @click.stop>
                <div class="social-links">
                  <a v-if="c.linkedinUrl" :href="c.linkedinUrl" target="_blank" rel="noopener" class="link-pill" title="LinkedIn">in</a>
                  <a v-if="c.githubUrl" :href="c.githubUrl" target="_blank" rel="noopener" class="link-pill" title="GitHub">gh</a>
                  <a v-if="c.portfolioUrl" :href="c.portfolioUrl" target="_blank" rel="noopener" class="link-pill" title="Portfolio">web</a>
                  <span v-if="!c.linkedinUrl && !c.githubUrl && !c.portfolioUrl" class="sub-text">—</span>
                </div>
              </td>
              <td style="text-align: right" @click.stop>
                <button type="button" class="text-btn" @click="openProfileModal(c, true)">Edit</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- VIEW 2: FULL-WIDTH STAGE-BASED KANBAN BOARD -->
    <section v-else class="kanban-board">
      <div
        v-for="stage in stageDefinitions"
        :key="stage.key"
        class="kanban-column"
        :class="{ 'drag-over': dragOverStage === stage.key }"
        @dragover.prevent="onDragOver(stage.key)"
        @dragleave="onDragLeave(stage.key)"
        @drop.prevent="onDrop(stage.key)"
      >
        <header class="kanban-col-header">
          <div class="kanban-col-title">
            <span class="stage-dot" :style="{ backgroundColor: stage.color }" />
            <span>{{ stage.label }}</span>
            <span class="stage-count">{{ candidatesByStage[stage.key].length }}</span>
          </div>
          <button
            type="button"
            class="col-add-btn"
            :title="`Add candidate to ${stage.label}`"
            @click="openAddModal(stage.key)"
          >
            +
          </button>
        </header>

        <div class="kanban-cards">
          <article
            v-for="c in candidatesByStage[stage.key]"
            :key="c.id"
            class="kanban-card"
            draggable="true"
            @dragstart="onDragStart(c, $event)"
            @click="openProfileModal(c)"
          >
            <div class="kanban-card-top">
              <div class="avatar avatar-xs">{{ getInitials(c.firstName, c.lastName) }}</div>
              <div class="kanban-card-identity">
                <div class="member-name">{{ c.firstName }} {{ c.lastName }}</div>
                <div class="sub-text">{{ c.currentTitle || c.email }}</div>
              </div>
            </div>

            <div v-if="c.location || c.experienceYears != null" class="kanban-meta">
              <span v-if="c.experienceYears != null">{{ c.experienceYears }} yrs</span>
              <span v-if="c.location && c.experienceYears != null">·</span>
              <span v-if="c.location">{{ c.location }}</span>
            </div>

            <div v-if="formatSkills(c.skills, 3).length" class="skill-chips">
              <span v-for="skill in formatSkills(c.skills, 3)" :key="skill" class="skill-chip">
                {{ skill }}
              </span>
            </div>

            <div class="kanban-card-footer" @click.stop>
              <div class="social-links">
                <a v-if="c.linkedinUrl" :href="c.linkedinUrl" target="_blank" rel="noopener" class="link-pill" title="LinkedIn">in</a>
                <a v-if="c.githubUrl" :href="c.githubUrl" target="_blank" rel="noopener" class="link-pill" title="GitHub">gh</a>
                <a v-if="c.portfolioUrl" :href="c.portfolioUrl" target="_blank" rel="noopener" class="link-pill" title="Portfolio">web</a>
              </div>
              <select
                class="stage-select stage-select-xs"
                :value="c.status"
                aria-label="Move stage"
                @change="moveCandidateStage(c, $event.target.value)"
              >
                <option v-for="st in stageDefinitions" :key="st.key" :value="st.key">
                  {{ st.label }}
                </option>
              </select>
            </div>
          </article>

          <div v-if="candidatesByStage[stage.key].length === 0" class="kanban-empty">
            Drop candidate here
          </div>
        </div>
      </div>
    </section>

    <!-- ADD / PROFILE MODAL -->
    <div v-if="modalMode" class="modal-backdrop" @click.self="closeModal">
      <div class="modal-card">
        <div class="modal-header">
          <div>
            <h2>
              {{
                modalMode === 'add'
                  ? 'Add Candidate'
                  : isEditingProfile
                    ? `Edit ${selectedCandidate.firstName} ${selectedCandidate.lastName}`
                    : `${selectedCandidate.firstName} ${selectedCandidate.lastName}`
              }}
            </h2>
            <p class="muted">
              {{
                modalMode === 'add'
                  ? 'Enter core details, links, and compensation.'
                  : selectedCandidate.currentTitle || selectedCandidate.email
              }}
            </p>
          </div>
          <button type="button" class="close-btn" aria-label="Close" @click="closeModal">✕</button>
        </div>

        <div v-if="formError" class="alert alert-error" style="margin: 0 1.5rem 1rem">{{ formError }}</div>

        <!-- VIEW PROFILE MODE -->
        <div v-if="modalMode === 'profile' && !isEditingProfile" class="modal-body">
          <div class="profile-section">
            <div class="section-title">Contact &amp; Identity</div>
            <dl class="info-grid">
              <div><dt>Primary Email</dt><dd>{{ selectedCandidate.email }}</dd></div>
              <div><dt>Secondary Email</dt><dd>{{ selectedCandidate.secondaryEmail || '—' }}</dd></div>
              <div><dt>Primary Phone</dt><dd>{{ selectedCandidate.phone || '—' }}</dd></div>
              <div><dt>Secondary Phone</dt><dd>{{ selectedCandidate.secondaryPhone || '—' }}</dd></div>
              <div><dt>Location</dt><dd>{{ selectedCandidate.location || '—' }}</dd></div>
              <div><dt>Nationality</dt><dd>{{ selectedCandidate.nationality || '—' }}</dd></div>
            </dl>
          </div>

          <div class="profile-section">
            <div class="section-title">Professional Profile</div>
            <dl class="info-grid">
              <div><dt>Headline / Title</dt><dd>{{ selectedCandidate.currentTitle || '—' }}</dd></div>
              <div><dt>Experience</dt><dd>{{ selectedCandidate.experienceYears != null ? `${selectedCandidate.experienceYears} years` : '—' }}</dd></div>
              <div><dt>Stage</dt><dd><span class="badge badge-brand">{{ getStageMeta(selectedCandidate.status).label }}</span></dd></div>
              <div><dt>Skills</dt><dd>{{ selectedCandidate.skills || '—' }}</dd></div>
            </dl>
            <div v-if="selectedCandidate.notes" class="notes-box">{{ selectedCandidate.notes }}</div>
          </div>

          <div class="profile-section">
            <div class="section-title">Links</div>
            <div class="social-links">
              <a v-if="selectedCandidate.linkedinUrl" :href="selectedCandidate.linkedinUrl" target="_blank" rel="noopener" class="link-btn">LinkedIn ↗</a>
              <a v-if="selectedCandidate.githubUrl" :href="selectedCandidate.githubUrl" target="_blank" rel="noopener" class="link-btn">GitHub ↗</a>
              <a v-if="selectedCandidate.portfolioUrl" :href="selectedCandidate.portfolioUrl" target="_blank" rel="noopener" class="link-btn">Portfolio ↗</a>
              <span v-if="!selectedCandidate.linkedinUrl && !selectedCandidate.githubUrl && !selectedCandidate.portfolioUrl" class="muted">No links added</span>
            </div>
          </div>

          <div v-if="selectedCandidate.canViewSalary" class="profile-section">
            <div class="section-title">Compensation (Owner &amp; Admin Only)</div>
            <dl class="info-grid">
              <div>
                <dt>Current Salary</dt>
                <dd>{{ formatSalary(selectedCandidate.currentSalaryAmount, selectedCandidate.currentSalaryCurrency) }}</dd>
              </div>
            </dl>
          </div>

          <div v-if="isAdmin" class="profile-section compliance-box">
            <div class="section-title">Compliance Details (Admin Only)</div>
            <dl class="info-grid">
              <div><dt>Date of Birth</dt><dd>{{ selectedCandidate.dateOfBirth || '—' }}</dd></div>
              <div><dt>Gender</dt><dd>{{ selectedCandidate.gender || '—' }}</dd></div>
            </dl>
          </div>

          <div class="modal-footer">
            <button type="button" class="btn btn-danger" :disabled="deleting" @click="handleDelete(selectedCandidate)">
              {{ deleting ? 'Deleting...' : 'Delete' }}
            </button>
            <button type="button" class="btn btn-primary" @click="isEditingProfile = true">Edit Profile</button>
          </div>
        </div>

        <!-- ADD OR EDIT FORM -->
        <form v-else class="modal-body" novalidate @submit.prevent="handleSave">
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
              <label>Email <span class="req">*</span></label>
              <input v-model="form.email" class="input" type="email" placeholder="alex@example.com" @input="clearFieldError('email')" />
              <span v-if="fieldErrors.email" class="field-error">{{ fieldErrors.email }}</span>
            </div>
            <div class="field">
              <label>Phone (E.164)</label>
              <input v-model="form.phone" class="input" type="text" placeholder="+14155552671" @input="clearFieldError('phone')" />
              <span v-if="fieldErrors.phone" class="field-error">{{ fieldErrors.phone }}</span>
            </div>
          </div>

          <!-- Profile-only contact fields (hidden in Add form) -->
          <template v-if="modalMode === 'profile'">
            <div class="form-grid-2">
              <div class="field">
                <label>Secondary Email</label>
                <input v-model="form.secondaryEmail" class="input" type="email" placeholder="alt@example.com" @input="clearFieldError('secondaryEmail')" />
                <span v-if="fieldErrors.secondaryEmail" class="field-error">{{ fieldErrors.secondaryEmail }}</span>
              </div>
              <div class="field">
                <label>Secondary Phone (E.164)</label>
                <input v-model="form.secondaryPhone" class="input" type="text" placeholder="+919876543210" @input="clearFieldError('secondaryPhone')" />
                <span v-if="fieldErrors.secondaryPhone" class="field-error">{{ fieldErrors.secondaryPhone }}</span>
              </div>
            </div>
          </template>

          <div class="form-grid-2">
            <div class="field">
              <label>Current Title</label>
              <input v-model="form.currentTitle" class="input" type="text" placeholder="Senior Java Engineer" />
            </div>
            <div class="field">
              <label>Location</label>
              <input v-model="form.location" class="input" type="text" placeholder="Bengaluru, India" />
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
                <option v-for="st in stageDefinitions" :key="st.key" :value="st.key">{{ st.label }}</option>
              </select>
            </div>
          </div>

          <div class="field">
            <label>Skills (comma-separated)</label>
            <input v-model="form.skills" class="input" type="text" placeholder="Java, Spring Boot, MySQL, Vue.js" />
          </div>

          <div class="form-grid-2">
            <div class="field">
              <label>LinkedIn URL</label>
              <input v-model="form.linkedinUrl" class="input" type="url" placeholder="https://linkedin.com/in/username" @input="clearFieldError('linkedinUrl')" />
              <span v-if="fieldErrors.linkedinUrl" class="field-error">{{ fieldErrors.linkedinUrl }}</span>
            </div>
            <div class="field">
              <label>GitHub URL</label>
              <input v-model="form.githubUrl" class="input" type="url" placeholder="https://github.com/username" @input="clearFieldError('githubUrl')" />
              <span v-if="fieldErrors.githubUrl" class="field-error">{{ fieldErrors.githubUrl }}</span>
            </div>
          </div>

          <div class="field">
            <label>Portfolio URL</label>
            <input v-model="form.portfolioUrl" class="input" type="url" placeholder="https://portfolio.dev" @input="clearFieldError('portfolioUrl')" />
            <span v-if="fieldErrors.portfolioUrl" class="field-error">{{ fieldErrors.portfolioUrl }}</span>
          </div>

          <!-- Current Salary (visible on Add, or on Profile if owner/admin) -->
          <div v-if="modalMode === 'add' || selectedCandidate?.canViewSalary" class="form-grid-2">
            <div class="field">
              <label>Current Salary Amount</label>
              <input v-model="form.currentSalaryAmount" class="input" type="number" min="0" step="0.01" placeholder="120000" @input="clearFieldError('currentSalaryAmount')" />
              <span v-if="fieldErrors.currentSalaryAmount" class="field-error">{{ fieldErrors.currentSalaryAmount }}</span>
            </div>
            <div class="field">
              <label>Currency</label>
              <select v-model="form.currentSalaryCurrency" class="select">
                <option v-for="cur in currencies" :key="cur" :value="cur">{{ cur }}</option>
              </select>
            </div>
          </div>

          <!-- Profile-only Nationality & Admin-only Compliance fields -->
          <template v-if="modalMode === 'profile'">
            <div class="field">
              <label>Nationality</label>
              <select v-model="form.nationality" class="select">
                <option value="">Select country</option>
                <option v-for="country in countries" :key="country" :value="country">{{ country }}</option>
              </select>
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
          </template>

          <div class="field">
            <label>Notes</label>
            <textarea v-model="form.notes" class="textarea" rows="2" placeholder="Interview notes or recruiter summary" />
          </div>

          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" @click="modalMode === 'profile' ? (isEditingProfile = false) : closeModal()">
              Cancel
            </button>
            <button type="submit" class="btn btn-primary" :disabled="saving">
              {{ saving ? 'Saving...' : modalMode === 'add' ? 'Create Candidate' : 'Save Changes' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.candidates-wrap {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
  width: 100%;
  min-width: 0;
}

.canvas-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  flex-wrap: wrap;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 0.6rem;
}

.canvas-header h1 {
  margin: 0 0 0.2rem;
  font-size: 1.45rem;
  letter-spacing: -0.02em;
}

.count-pill {
  font-size: 0.78rem;
  font-weight: 700;
  padding: 0.15rem 0.55rem;
  border-radius: 999px;
  background: var(--brand-50);
  color: var(--brand-700);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}

.view-switcher {
  display: inline-flex;
  background: var(--slate-200);
  padding: 0.2rem;
  border-radius: 8px;
  gap: 0.2rem;
}

.view-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 32px;
  padding: 0;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--slate-600);
  cursor: pointer;
}

.view-btn.active {
  background: #ffffff;
  color: var(--slate-900);
  box-shadow: var(--shadow-sm);
}

.muted {
  color: var(--slate-500);
  margin: 0;
}

.active-criteria {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.chip {
  background: var(--brand-50);
  color: var(--brand-700);
  border: 1px solid var(--brand-100);
  border-radius: 999px;
  padding: 0.25rem 0.7rem;
  font-size: 0.8rem;
  font-weight: 600;
}

.panel {
  background: #ffffff;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-lg);
  padding: 1.25rem 1.5rem;
  box-shadow: var(--shadow-sm);
}

.table-panel {
  padding: 0.5rem 0;
}

.loading-panel {
  text-align: center;
  padding: 3rem;
  color: var(--slate-500);
}

/* Rich Empty State */
.empty-hero {
  background: #ffffff;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-lg);
  padding: 3rem 2rem;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.85rem;
  box-shadow: var(--shadow-sm);
}

.empty-art {
  width: 100%;
  max-width: 420px;
  height: auto;
  margin-bottom: 0.25rem;
}

.empty-hero h2 {
  margin: 0;
  font-size: 1.45rem;
  letter-spacing: -0.02em;
}

.empty-desc {
  margin: 0;
  color: var(--slate-500);
  max-width: 520px;
  font-size: 0.94rem;
}

.empty-actions {
  display: flex;
  gap: 0.75rem;
  margin-top: 0.5rem;
}

.btn-lg {
  padding: 0.75rem 1.4rem;
  font-size: 0.95rem;
  margin-top: 0.25rem;
}

.empty-highlights {
  margin-top: 1.75rem;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 1rem;
  width: 100%;
  max-width: 860px;
  text-align: left;
}

.highlight-card {
  background: var(--slate-50);
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-md);
  padding: 1rem 1.15rem;
}

.highlight-title {
  font-size: 0.86rem;
  font-weight: 700;
  color: var(--slate-900);
  margin-bottom: 0.3rem;
}

.highlight-card p {
  margin: 0;
  font-size: 0.82rem;
  color: var(--slate-500);
  line-height: 1.45;
}

/* Listing Table */
.table-wrap {
  overflow-x: auto;
}

.data-table {
  width: 100%;
  border-collapse: collapse;
}

.data-table th {
  text-align: left;
  font-size: 0.74rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: var(--slate-500);
  padding: 0.85rem 1rem;
  border-bottom: 1px solid var(--slate-200);
}

.data-table td {
  padding: 0.9rem 1rem;
  border-bottom: 1px solid var(--slate-100);
  font-size: 0.88rem;
  vertical-align: middle;
}

.clickable-row {
  cursor: pointer;
}

.clickable-row:hover {
  background: var(--slate-50);
}

.member-cell {
  display: flex;
  align-items: center;
  gap: 0.7rem;
}

.avatar {
  border-radius: 999px;
  background: var(--brand-600);
  color: #ffffff;
  font-weight: 700;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.avatar-sm {
  width: 34px;
  height: 34px;
  font-size: 0.74rem;
}

.avatar-xs {
  width: 28px;
  height: 28px;
  font-size: 0.68rem;
}

.member-name {
  font-weight: 600;
  color: var(--slate-900);
}

.role-text {
  font-weight: 500;
  color: var(--slate-800);
}

.sub-text {
  font-size: 0.78rem;
  color: var(--slate-500);
}

.stage-select {
  padding: 0.3rem 0.55rem;
  border-radius: 6px;
  border: 1px solid var(--slate-200);
  background: var(--slate-50);
  color: var(--slate-800);
  font: inherit;
  font-size: 0.8rem;
  font-weight: 600;
  cursor: pointer;
}

.stage-select-xs {
  padding: 0.18rem 0.4rem;
  font-size: 0.72rem;
}

/* Kanban Board */
.kanban-board {
  display: grid;
  grid-auto-flow: column;
  grid-auto-columns: minmax(240px, 1fr);
  gap: 0.9rem;
  overflow-x: auto;
  padding-bottom: 0.75rem;
  align-items: start;
}

.kanban-column {
  background: var(--slate-100);
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-md);
  padding: 0.75rem;
  min-height: 460px;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  transition: border-color 0.15s ease, background-color 0.15s ease;
}

.kanban-column.drag-over {
  background: var(--brand-50);
  border-color: var(--brand-500);
}

.kanban-col-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.15rem 0.25rem;
}

.kanban-col-title {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  font-size: 0.82rem;
  font-weight: 700;
  color: var(--slate-800);
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.stage-dot {
  width: 9px;
  height: 9px;
  border-radius: 999px;
  flex-shrink: 0;
}

.stage-count {
  font-size: 0.72rem;
  font-weight: 700;
  background: #ffffff;
  color: var(--slate-600);
  border: 1px solid var(--slate-200);
  padding: 0.05rem 0.42rem;
  border-radius: 999px;
}

.col-add-btn {
  width: 24px;
  height: 24px;
  border-radius: 6px;
  border: 1px solid var(--slate-300);
  background: #ffffff;
  color: var(--slate-600);
  font-weight: 700;
  cursor: pointer;
  display: grid;
  place-items: center;
}

.col-add-btn:hover {
  border-color: var(--brand-600);
  color: var(--brand-600);
}

.kanban-cards {
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
  flex: 1;
}

.kanban-card {
  background: #ffffff;
  border: 1px solid var(--slate-200);
  border-radius: 10px;
  padding: 0.85rem;
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
  cursor: grab;
  box-shadow: var(--shadow-sm);
  transition: transform 0.12s ease, box-shadow 0.12s ease, border-color 0.12s ease;
}

.kanban-card:hover {
  border-color: var(--brand-500);
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.08);
}

.kanban-card:active {
  cursor: grabbing;
}

.kanban-card-top {
  display: flex;
  align-items: center;
  gap: 0.6rem;
}

.kanban-card-identity {
  min-width: 0;
}

.kanban-card-identity .member-name,
.kanban-card-identity .sub-text {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.kanban-meta {
  display: flex;
  gap: 0.35rem;
  font-size: 0.76rem;
  color: var(--slate-500);
}

.kanban-card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.4rem;
  padding-top: 0.45rem;
  border-top: 1px solid var(--slate-100);
}

.kanban-empty {
  border: 1.5px dashed var(--slate-300);
  border-radius: 8px;
  padding: 1.25rem 0.75rem;
  text-align: center;
  font-size: 0.78rem;
  color: var(--slate-400);
}

/* Skills & Links */
.skill-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.3rem;
}

.skill-chip {
  font-size: 0.72rem;
  font-weight: 600;
  background: var(--slate-100);
  color: var(--slate-700);
  padding: 0.14rem 0.48rem;
  border-radius: 999px;
}

.social-links {
  display: flex;
  gap: 0.35rem;
  flex-wrap: wrap;
}

.link-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0.14rem 0.45rem;
  border-radius: 6px;
  background: var(--brand-50);
  color: var(--brand-700);
  font-size: 0.7rem;
  font-weight: 700;
  text-decoration: none;
}

.link-pill:hover {
  background: var(--brand-100);
  text-decoration: none;
}

.link-btn {
  padding: 0.35rem 0.7rem;
  border-radius: 6px;
  border: 1px solid var(--slate-200);
  background: var(--slate-50);
  font-size: 0.82rem;
  font-weight: 600;
}

.text-btn {
  background: transparent;
  border: none;
  color: var(--brand-600);
  font: inherit;
  font-size: 0.82rem;
  font-weight: 600;
  cursor: pointer;
}

/* Modal */
.modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 50;
  background: rgba(15, 23, 42, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1.25rem;
}

.modal-card {
  background: #ffffff;
  border-radius: var(--radius-lg);
  width: 100%;
  max-width: 680px;
  max-height: 90vh;
  display: flex;
  flex-direction: column;
  box-shadow: var(--shadow-md);
}

.modal-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 1.25rem 1.5rem;
  border-bottom: 1px solid var(--slate-200);
}

.modal-header h2 {
  margin: 0 0 0.2rem;
  font-size: 1.2rem;
}

.close-btn {
  background: transparent;
  border: none;
  font-size: 1.1rem;
  color: var(--slate-500);
  cursor: pointer;
  padding: 0.25rem 0.45rem;
}

.modal-body {
  padding: 1.25rem 1.5rem;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.profile-section {
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
  padding-bottom: 0.9rem;
  border-bottom: 1px solid var(--slate-100);
}

.section-title {
  font-size: 0.74rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: var(--brand-600);
}

.info-grid {
  margin: 0;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0.75rem 1rem;
}

.info-grid dt {
  font-size: 0.74rem;
  color: var(--slate-500);
}

.info-grid dd {
  margin: 0.15rem 0 0;
  font-size: 0.88rem;
  font-weight: 500;
  color: var(--slate-900);
}

.notes-box {
  background: var(--slate-50);
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-sm);
  padding: 0.75rem;
  font-size: 0.86rem;
  color: var(--slate-700);
}

.compliance-box {
  background: #fffbeb;
  border: 1px solid #fde68a;
  border-radius: var(--radius-sm);
  padding: 0.9rem 1rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 0.75rem;
  padding-top: 0.75rem;
  border-top: 1px solid var(--slate-200);
}

.btn-danger {
  background: var(--rose-600);
  color: #ffffff;
  margin-right: auto;
}

.btn-danger:hover:not(:disabled) {
  background: var(--rose-700);
}

@media (max-width: 900px) {
  .empty-highlights {
    grid-template-columns: 1fr;
  }
}
</style>

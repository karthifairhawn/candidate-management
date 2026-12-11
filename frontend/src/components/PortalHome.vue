<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuth } from '../composables/useAuth'
import { apiRequest } from '../services/api'
import CandidatesWorkspace from './CandidatesWorkspace.vue'
import CandidateDetailPage from './CandidateDetailPage.vue'
import OverviewDashboard from './OverviewDashboard.vue'

const route = useRoute()
const router = useRouter()
const { state, logout, updateUserState, updateOrganisationState } = useAuth()

// Route-driven view and tab state
const activeView = computed(() => route.meta.view || 'home')
const homeTab = computed(() => route.meta.homeTab || 'overview')
const settingsTab = computed(() => route.meta.settingsTab || 'users')

// Top-pane candidate search & filter state
const searchQuery = ref('')
const showFilters = ref(false)
const filters = reactive({
  skills: '',
  minExperience: '',
  status: '',
})

const activeFilterCount = computed(() => {
  let count = 0
  if (filters.skills.trim()) count++
  if (filters.minExperience !== '') count++
  if (filters.status) count++
  return count
})

function clearFilters() {
  filters.skills = ''
  filters.minExperience = ''
  filters.status = ''
}

// Users / Team management state
const teamMembers = ref([])
const candidateCount = ref(0)
const loadingTeam = ref(false)
const teamError = ref('')

// Custom Pipeline Stages state
const stages = ref([])
const loadingStages = ref(false)
const stageFeedback = ref({ type: '', text: '' })
const showAddStage = ref(false)
const savingStage = ref(false)
const editingStageId = ref(null)
const draggingStageId = ref(null)
const dragOverStageId = ref(null)
const newStageForm = reactive({
  name: '',
  color: '#6366F1',
  isDefault: false,
})
const editStageForm = reactive({
  name: '',
  color: '#6366F1',
  sortOrder: 0,
  isDefault: false,
})

const isAdmin = computed(() => state.user?.role === 'ADMIN')
const userInitials = computed(() => {
  const f = state.user?.firstName?.[0] || ''
  const l = state.user?.lastName?.[0] || ''
  return (f + l).toUpperCase() || 'U'
})

// Invite user form (no password - invited user sets password on first login)
const showAddUser = ref(false)
const newUserForm = reactive({
  firstName: '',
  lastName: '',
  email: '',
  role: 'MEMBER',
})
const creatingUser = ref(false)
const userFeedback = ref({ type: '', text: '' })

// Organisation edit form
const orgForm = reactive({
  name: state.organisation?.name || '',
  industry: state.organisation?.industry || '',
  domain: state.organisation?.domain || '',
  description: state.organisation?.description || '',
})
const savingOrg = ref(false)
const orgFeedback = ref({ type: '', text: '' })

// Profile edit form
const profileForm = reactive({
  firstName: state.user?.firstName || '',
  lastName: state.user?.lastName || '',
})
const savingProfile = ref(false)
const profileFeedback = ref({ type: '', text: '' })

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})
const savingPassword = ref(false)
const passwordFeedback = ref({ type: '', text: '' })
const showPasswordModal = ref(false)
const showProfileMenu = ref(false)

function openPasswordModal() {
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  passwordFeedback.value = { type: '', text: '' }
  showPasswordModal.value = true
}

function closePasswordModal() {
  showPasswordModal.value = false
  passwordFeedback.value = { type: '', text: '' }
}

async function fetchTeam() {
  loadingTeam.value = true
  teamError.value = ''
  try {
    teamMembers.value = await apiRequest('/users')
  } catch (err) {
    teamError.value = err.message || 'Unable to load users'
  } finally {
    loadingTeam.value = false
  }
}

async function handleCreateUser() {
  userFeedback.value = { type: '', text: '' }
  creatingUser.value = true
  try {
    const created = await apiRequest('/users', {
      method: 'POST',
      body: JSON.stringify({
        firstName: newUserForm.firstName.trim(),
        lastName: newUserForm.lastName.trim(),
        email: newUserForm.email.trim(),
        role: newUserForm.role,
      }),
    })
    teamMembers.value.push(created)
    newUserForm.firstName = ''
    newUserForm.lastName = ''
    newUserForm.email = ''
    newUserForm.role = 'MEMBER'
    showAddUser.value = false
    userFeedback.value = {
      type: 'success',
      text: `${created.firstName} ${created.lastName} invited. They will set their password on first login.`,
    }
  } catch (err) {
    userFeedback.value = { type: 'error', text: err.message || 'Could not invite user.' }
  } finally {
    creatingUser.value = false
  }
}

async function handleSaveOrg() {
  orgFeedback.value = { type: '', text: '' }
  savingOrg.value = true
  try {
    const updated = await apiRequest('/organisations/me', {
      method: 'PUT',
      body: JSON.stringify({
        name: orgForm.name.trim(),
        industry: orgForm.industry.trim() || null,
        domain: orgForm.domain.trim() || null,
        description: orgForm.description.trim() || null,
      }),
    })
    updateOrganisationState(updated)
    orgFeedback.value = { type: 'success', text: 'Organisation details saved.' }
  } catch (err) {
    orgFeedback.value = { type: 'error', text: err.message || 'Failed to update organisation.' }
  } finally {
    savingOrg.value = false
  }
}

async function handleSaveProfile() {
  profileFeedback.value = { type: '', text: '' }
  savingProfile.value = true
  try {
    const updated = await apiRequest('/users/me', {
      method: 'PUT',
      body: JSON.stringify({
        firstName: profileForm.firstName.trim(),
        lastName: profileForm.lastName.trim(),
      }),
    })
    updateUserState(updated)
    profileFeedback.value = { type: 'success', text: 'Profile updated successfully.' }
  } catch (err) {
    profileFeedback.value = { type: 'error', text: err.message || 'Failed to update profile.' }
  } finally {
    savingProfile.value = false
  }
}

async function handleChangePassword() {
  passwordFeedback.value = { type: '', text: '' }

  if (!passwordForm.oldPassword) {
    passwordFeedback.value = { type: 'error', text: 'Please enter your current password.' }
    return
  }
  if (passwordForm.newPassword.length < 8) {
    passwordFeedback.value = { type: 'error', text: 'New password must be at least 8 characters.' }
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    passwordFeedback.value = { type: 'error', text: 'New password and confirmation do not match.' }
    return
  }

  savingPassword.value = true
  try {
    await apiRequest('/users/me/password', {
      method: 'PUT',
      body: JSON.stringify({
        oldPassword: passwordForm.oldPassword,
        newPassword: passwordForm.newPassword,
      }),
    })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    showPasswordModal.value = false
    profileFeedback.value = { type: 'success', text: 'Password updated successfully.' }
  } catch (err) {
    passwordFeedback.value = { type: 'error', text: err.message || 'Failed to update password.' }
  } finally {
    savingPassword.value = false
  }
}

async function fetchStages() {
  loadingStages.value = true
  try {
    stages.value = await apiRequest('/candidate-stages')
  } catch {
    stages.value = []
  } finally {
    loadingStages.value = false
  }
}

async function handleCreateStage() {
  stageFeedback.value = { type: '', text: '' }
  savingStage.value = true
  try {
    await apiRequest('/candidate-stages', {
      method: 'POST',
      body: JSON.stringify({
        name: newStageForm.name.trim(),
        color: newStageForm.color,
        isDefault: newStageForm.isDefault,
      }),
    })
    newStageForm.name = ''
    newStageForm.color = '#6366F1'
    newStageForm.isDefault = false
    showAddStage.value = false
    await fetchStages()
    stageFeedback.value = { type: 'success', text: 'Pipeline stage created.' }
  } catch (err) {
    stageFeedback.value = { type: 'error', text: err.message || 'Could not create stage.' }
  } finally {
    savingStage.value = false
  }
}

function startEditStage(stage) {
  editingStageId.value = stage.id
  editStageForm.name = stage.name
  editStageForm.color = stage.color || '#6366F1'
  editStageForm.sortOrder = stage.sortOrder
  editStageForm.isDefault = Boolean(stage.isDefault)
  stageFeedback.value = { type: '', text: '' }
}

async function handleUpdateStage(stageId) {
  stageFeedback.value = { type: '', text: '' }
  savingStage.value = true
  try {
    await apiRequest(`/candidate-stages/${stageId}`, {
      method: 'PUT',
      body: JSON.stringify({
        name: editStageForm.name.trim(),
        color: editStageForm.color,
        sortOrder: editStageForm.sortOrder,
        isDefault: editStageForm.isDefault,
      }),
    })
    editingStageId.value = null
    await fetchStages()
    stageFeedback.value = { type: 'success', text: 'Pipeline stage updated.' }
  } catch (err) {
    stageFeedback.value = { type: 'error', text: err.message || 'Could not update stage.' }
  } finally {
    savingStage.value = false
  }
}

async function handleDeleteStage(stage) {
  if (!confirm(`Delete stage "${stage.name}"? Candidates in this stage will move to the default stage.`)) return
  stageFeedback.value = { type: '', text: '' }
  try {
    await apiRequest(`/candidate-stages/${stage.id}`, { method: 'DELETE' })
    await fetchStages()
    stageFeedback.value = { type: 'success', text: `Stage "${stage.name}" deleted.` }
  } catch (err) {
    stageFeedback.value = { type: 'error', text: err.message || 'Could not delete stage.' }
  }
}

function onStageDragStart(stage, event) {
  if (!isAdmin.value || editingStageId.value === stage.id) return
  draggingStageId.value = stage.id
  event.dataTransfer.effectAllowed = 'move'
  event.dataTransfer.setData('text/plain', String(stage.id))
}

function onStageDragOver(stageId) {
  if (draggingStageId.value && draggingStageId.value !== stageId) {
    dragOverStageId.value = stageId
  }
}

function onStageDragEnd() {
  draggingStageId.value = null
  dragOverStageId.value = null
}

async function onStageDrop(targetStageId) {
  const sourceId = draggingStageId.value
  draggingStageId.value = null
  dragOverStageId.value = null
  if (!sourceId || sourceId === targetStageId) return

  const previous = [...stages.value]
  const fromIndex = stages.value.findIndex((s) => s.id === sourceId)
  const toIndex = stages.value.findIndex((s) => s.id === targetStageId)
  if (fromIndex === -1 || toIndex === -1) return

  const reordered = [...stages.value]
  const [moved] = reordered.splice(fromIndex, 1)
  reordered.splice(toIndex, 0, moved)

  stages.value = reordered.map((st, idx) => ({ ...st, sortOrder: idx }))
  stageFeedback.value = { type: '', text: '' }

  try {
    await Promise.all(
      stages.value.map((st) =>
        apiRequest(`/candidate-stages/${st.id}`, {
          method: 'PUT',
          body: JSON.stringify({
            name: st.name,
            color: st.color,
            sortOrder: st.sortOrder,
            isDefault: st.isDefault,
          }),
        })
      )
    )
    stageFeedback.value = { type: 'success', text: 'Stage order updated.' }
  } catch (err) {
    stages.value = previous
    stageFeedback.value = { type: 'error', text: err.message || 'Failed to save stage order.' }
  }
}

function openHome(tab = 'overview') {
  router.push({ name: tab })
}

function openSettings(tab = 'users') {
  showFilters.value = false
  const routeName =
    tab === 'organisation'
      ? 'settings-organisation'
      : tab === 'stages'
        ? 'settings-stages'
        : 'settings-users'
  router.push({ name: routeName })
  if (tab === 'users') fetchTeam()
  if (tab === 'stages') fetchStages()
}

function openProfile() {
  showFilters.value = false
  showProfileMenu.value = false
  profileForm.firstName = state.user?.firstName || ''
  profileForm.lastName = state.user?.lastName || ''
  profileFeedback.value = { type: '', text: '' }
  router.push({ name: 'profile' })
}

function getInitials(firstName, lastName) {
  return `${firstName?.[0] || ''}${lastName?.[0] || ''}`.toUpperCase() || 'U'
}

onMounted(() => {
  fetchTeam()
  fetchStages()
})
</script>

<template>
  <div class="portal-shell">
    <!-- Top Pane -->
    <header class="top-pane">
      <div class="top-left">
        <button class="brand-btn" @click="openHome('overview')">
          <div class="brand-mark">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2">
              <path d="M12 2L2 7l10 5 10-5-10-5z" />
              <path d="M2 17l10 5 10-5" />
              <path d="M2 12l10 5 10-5" />
            </svg>
          </div>
          <div class="brand-text">
            <span class="brand-name">Recruit CRM</span>
            <span class="brand-org">{{ state.organisation.name }}</span>
          </div>
        </button>
      </div>

      <!-- Candidate Search & Filter -->
      <div class="top-center">
        <div class="search-bar">
          <svg class="search-icon" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="8" />
            <line x1="21" y1="21" x2="16.65" y2="16.65" />
          </svg>
          <input
            v-model="searchQuery"
            type="text"
            class="search-input"
            placeholder="Search candidates by name, email, or skills..."
            @focus="openHome('candidates')"
          />
          <button
            type="button"
            class="filter-trigger"
            :class="{ active: showFilters || activeFilterCount > 0 }"
            @click="showFilters = !showFilters; openHome('candidates')"
          >
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2">
              <polygon points="22 3 2 3 10 12.46 10 19 14 21 14 12.46 22 3" />
            </svg>
            <span>Filter</span>
            <span v-if="activeFilterCount > 0" class="filter-count">{{ activeFilterCount }}</span>
          </button>
        </div>

        <!-- Filter Dropdown -->
        <div v-if="showFilters" class="filter-popover">
          <div class="filter-popover-header">
            <span>Filter Candidates</span>
            <button type="button" class="text-btn" @click="clearFilters">Clear all</button>
          </div>
          <div class="filter-fields">
            <div class="field">
              <label>Skills</label>
              <input v-model="filters.skills" class="input" type="text" placeholder="e.g. Java, Spring, Vue" />
            </div>
            <div class="form-grid-2">
              <div class="field">
                <label>Min Experience (yrs)</label>
                <input v-model="filters.minExperience" class="input" type="number" min="0" placeholder="0" />
              </div>
              <div class="field">
                <label>Stage</label>
                <select v-model="filters.status" class="select">
                  <option value="">Any stage</option>
                  <option v-for="st in stages" :key="st.stageKey" :value="st.stageKey">
                    {{ st.name }}
                  </option>
                </select>
              </div>
            </div>
          </div>
          <div class="filter-popover-footer">
            <button type="button" class="btn btn-primary btn-sm" @click="showFilters = false">
              Apply Filters
            </button>
          </div>
        </div>
      </div>

      <!-- Right Actions: Settings & Profile -->
      <div class="top-right">
        <button
          type="button"
          class="top-icon-btn"
          :class="{ active: activeView === 'settings' }"
          title="Settings"
          aria-label="Settings"
          @click="openSettings"
        >
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="3" />
            <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.6.85 1 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z" />
          </svg>
        </button>

        <div class="profile-menu-wrap">
          <button
            type="button"
            class="profile-btn"
            :class="{ active: activeView === 'profile' || showProfileMenu }"
            title="Account"
            aria-label="Account menu"
            @click="showProfileMenu = !showProfileMenu"
          >
            <span class="avatar avatar-sm">{{ userInitials }}</span>
          </button>

          <div
            v-if="showProfileMenu"
            class="profile-dropdown-backdrop"
            @click="showProfileMenu = false"
          />
          <div v-if="showProfileMenu" class="profile-dropdown">
            <div class="profile-dropdown-head">
              <strong>{{ state.user.firstName }} {{ state.user.lastName }}</strong>
              <span>{{ state.user.email }}</span>
            </div>
            <button type="button" class="profile-dropdown-item" @click="openProfile">
              My Profile
            </button>
            <button
              type="button"
              class="profile-dropdown-item danger"
              @click="showProfileMenu = false; logout()"
            >
              Logout
            </button>
          </div>
        </div>
      </div>
    </header>

    <!-- MAIN BODY -->
    <div class="portal-body">
      <!-- 1. HOME WORKSPACE (Left Pane: Overview, Candidates, Automation, Analytics) -->
      <div v-if="activeView === 'home'" class="settings-layout">
        <aside class="settings-sidebar">
          <div class="settings-sidebar-title">Workspace</div>
          <nav class="settings-nav">
            <button
              type="button"
              class="settings-nav-item"
              :class="{ active: homeTab === 'overview' }"
              @click="openHome('overview')"
            >
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2">
                <rect x="3" y="3" width="7" height="7" rx="1.5" />
                <rect x="14" y="3" width="7" height="7" rx="1.5" />
                <rect x="3" y="14" width="7" height="7" rx="1.5" />
                <rect x="14" y="14" width="7" height="7" rx="1.5" />
              </svg>
              <span>Overview</span>
            </button>

            <button
              type="button"
              class="settings-nav-item"
              :class="{ active: homeTab === 'candidates' || homeTab === 'candidate-detail' }"
              @click="openHome('candidates')"
            >
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
                <circle cx="9" cy="7" r="4" />
                <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
                <path d="M16 3.13a4 4 0 0 1 0 7.75" />
              </svg>
              <span>Candidates</span>
            </button>

            <button
              type="button"
              class="settings-nav-item"
              :class="{ active: homeTab === 'automation' }"
              @click="openHome('automation')"
            >
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2">
                <polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2" />
              </svg>
              <span>Automation</span>
            </button>

            <button
              type="button"
              class="settings-nav-item"
              :class="{ active: homeTab === 'analytics' }"
              @click="openHome('analytics')"
            >
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2">
                <line x1="18" y1="20" x2="18" y2="10" />
                <line x1="12" y1="20" x2="12" y2="4" />
                <line x1="6" y1="20" x2="6" y2="14" />
              </svg>
              <span>Analytics</span>
            </button>
          </nav>
        </aside>

        <main class="settings-content" :class="{ 'full-width': homeTab === 'overview' || homeTab === 'candidates' || homeTab === 'candidate-detail' }">
          <!-- OVERVIEW -->
          <OverviewDashboard
            v-if="homeTab === 'overview'"
            :user="state.user"
            :organisation="state.organisation"
            :is-admin="isAdmin"
            @navigate-home="openHome"
            @navigate-settings="openSettings"
          />

          <!-- CANDIDATES -->
          <CandidatesWorkspace
            v-else-if="homeTab === 'candidates'"
            :search-query="searchQuery"
            :filters="filters"
            :stages="stages"
            :is-admin="isAdmin"
            :organisation-name="state.organisation.name"
            @count-updated="candidateCount = $event"
            @reset-filters="searchQuery = ''; clearFilters()"
          />

          <!-- CANDIDATE FULL DETAIL PAGE -->
          <CandidateDetailPage
            v-else-if="homeTab === 'candidate-detail'"
            :stages="stages"
            :is-admin="isAdmin"
          />

          <!-- AUTOMATION -->
          <template v-else-if="homeTab === 'automation'">
            <div class="canvas-header">
              <div>
                <h1>Automation</h1>
                <p class="muted">Automate candidate stage transitions, reminders, and email follow-ups.</p>
              </div>
              <span class="badge badge-slate">Coming Soon</span>
            </div>

            <section class="panel empty-module">
              <svg viewBox="0 0 220 140" width="220" height="140" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
                <rect x="18" y="42" width="54" height="54" rx="12" fill="#EEF2FF" stroke="#6366F1" stroke-width="1.5" />
                <path d="M47 58l-8 12h7l-2 12 9-14h-7l1-10z" fill="#4F46E5" />
                <line x1="72" y1="69" x2="96" y2="69" stroke="#94A3B8" stroke-width="2" stroke-dasharray="4 4" />
                <rect x="96" y="42" width="54" height="54" rx="12" fill="#FFFFFF" stroke="#CBD5E1" stroke-width="1.5" />
                <circle cx="123" cy="69" r="10" fill="#10B981" />
                <path d="M119 69l3 3 5-6" stroke="#FFFFFF" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
                <line x1="150" y1="69" x2="174" y2="69" stroke="#94A3B8" stroke-width="2" stroke-dasharray="4 4" />
                <rect x="174" y="48" width="30" height="42" rx="8" fill="#EEF2FF" stroke="#C7D2FE" />
              </svg>
              <h3>Workflow Automation</h3>
              <p>
                Set up trigger-based rules to automatically tag candidates, notify recruiters, and
                keep your hiring pipeline moving.
              </p>
            </section>
          </template>

          <!-- ANALYTICS -->
          <template v-else-if="homeTab === 'analytics'">
            <div class="canvas-header">
              <div>
                <h1>Analytics</h1>
                <p class="muted">Track pipeline conversion, time-to-hire, and recruiter performance.</p>
              </div>
              <span class="badge badge-slate">Coming Soon</span>
            </div>

            <section class="panel empty-module">
              <svg viewBox="0 0 220 140" width="220" height="140" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
                <rect x="20" y="18" width="180" height="104" rx="12" fill="#F8FAFC" stroke="#E2E8F0" />
                <rect x="44" y="76" width="20" height="30" rx="4" fill="#C7D2FE" />
                <rect x="76" y="60" width="20" height="46" rx="4" fill="#818CF8" />
                <rect x="108" y="44" width="20" height="62" rx="4" fill="#4F46E5" />
                <rect x="140" y="54" width="20" height="52" rx="4" fill="#6366F1" />
                <rect x="172" y="34" width="16" height="72" rx="4" fill="#10B981" />
              </svg>
              <h3>Hiring Analytics</h3>
              <p>
                Once candidates are added, funnel conversion metrics, skill breakdowns, and team
                activity charts will appear here.
              </p>
            </section>
          </template>
        </main>
      </div>

      <!-- 2. SETTINGS VIEW (with Left Pane -> Users & Organisation) -->
      <div v-else-if="activeView === 'settings'" class="settings-layout">
        <aside class="settings-sidebar">
          <div class="settings-sidebar-title">Settings</div>
          <nav class="settings-nav">
            <button
              type="button"
              class="settings-nav-item"
              :class="{ active: settingsTab === 'users' }"
              @click="openSettings('users')"
            >
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2" />
                <circle cx="9" cy="7" r="4" />
                <path d="M23 21v-2a4 4 0 0 0-3-3.87" />
                <path d="M16 3.13a4 4 0 0 1 0 7.75" />
              </svg>
              <span>Users</span>
              <span class="nav-count">{{ teamMembers.length }}</span>
            </button>

            <button
              type="button"
              class="settings-nav-item"
              :class="{ active: settingsTab === 'organisation' }"
              @click="openSettings('organisation')"
            >
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M3 21h18" />
                <path d="M5 21V7l8-4v18" />
                <path d="M19 21V11l-6-4" />
              </svg>
              <span>Organisation</span>
            </button>

            <button
              type="button"
              class="settings-nav-item"
              :class="{ active: settingsTab === 'stages' }"
              @click="openSettings('stages')"
            >
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2">
                <rect x="3" y="3" width="5" height="18" rx="1" />
                <rect x="10" y="3" width="5" height="12" rx="1" />
                <rect x="17" y="3" width="4" height="15" rx="1" />
              </svg>
              <span>Pipeline Stages</span>
              <span class="nav-count">{{ stages.length }}</span>
            </button>
          </nav>
        </aside>

        <main class="settings-content">
          <!-- USERS MANAGEMENT -->
          <template v-if="settingsTab === 'users'">
            <div
              v-if="userFeedback.text"
              class="alert"
              :class="userFeedback.type === 'success' ? 'alert-success' : 'alert-error'"
            >
              {{ userFeedback.text }}
            </div>

            <section class="panel">
              <div class="panel-header">
                <div>
                  <h3>User Management</h3>
                  <p>
                    Manage users in {{ state.organisation.name }}. Invited users set their own
                    password on their first login.
                  </p>
                </div>
                <button
                  v-if="isAdmin"
                  class="btn btn-primary"
                  @click="showAddUser = !showAddUser"
                >
                  {{ showAddUser ? 'Cancel' : '+ Invite User' }}
                </button>
              </div>

              <form v-if="showAddUser && isAdmin" class="add-member-box" @submit.prevent="handleCreateUser">
                <div class="invite-note">
                  No password is set here — the invited user will create their password on first login.
                </div>
                <div class="form-grid-2">
                  <div class="field">
                    <label>First Name <span class="req">*</span></label>
                    <input v-model="newUserForm.firstName" class="input" type="text" required placeholder="Alex" />
                  </div>
                  <div class="field">
                    <label>Last Name <span class="req">*</span></label>
                    <input v-model="newUserForm.lastName" class="input" type="text" required placeholder="Morgan" />
                  </div>
                </div>
                <div class="form-grid-2" style="align-items: end">
                  <div class="field">
                    <label>Work Email <span class="req">*</span></label>
                    <input v-model="newUserForm.email" class="input" type="email" required placeholder="alex@acme.com" />
                  </div>
                  <div class="field">
                    <label>Role</label>
                    <select v-model="newUserForm.role" class="select">
                      <option value="MEMBER">Member</option>
                      <option value="ADMIN">Admin</option>
                    </select>
                  </div>
                </div>
                <div>
                  <button type="submit" class="btn btn-primary" :disabled="creatingUser">
                    {{ creatingUser ? 'Inviting...' : 'Send Invite & Add User' }}
                  </button>
                </div>
              </form>

              <div v-if="teamError" class="alert alert-error">{{ teamError }}</div>
              <div v-else-if="loadingTeam" class="empty-note">Loading users...</div>
              <div v-else class="table-wrap">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>User</th>
                      <th>Email</th>
                      <th>Role</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="member in teamMembers" :key="member.id">
                      <td>
                        <div class="member-cell">
                          <div class="avatar avatar-sm">{{ getInitials(member.firstName, member.lastName) }}</div>
                          <span class="member-name">{{ member.firstName }} {{ member.lastName }}</span>
                        </div>
                      </td>
                      <td class="muted">{{ member.email }}</td>
                      <td>
                        <span class="badge" :class="member.role === 'ADMIN' ? 'badge-brand' : 'badge-slate'">
                          {{ member.role }}
                        </span>
                      </td>
                      <td>
                        <span class="badge" :class="member.passwordSet ? 'badge-emerald' : 'badge-slate'">
                          {{ member.passwordSet ? 'Active' : 'Invited' }}
                        </span>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </section>
          </template>

          <!-- PIPELINE STAGES SETTINGS -->
          <template v-else-if="settingsTab === 'stages'">
            <div
              v-if="stageFeedback.text"
              class="alert"
              :class="stageFeedback.type === 'success' ? 'alert-success' : 'alert-error'"
            >
              {{ stageFeedback.text }}
            </div>

            <section class="panel">
              <div class="panel-header">
                <div>
                  <h3>Candidate Pipeline Stages</h3>
                  <p>
                    Customize the hiring stages shown in List &amp; Kanban views. New candidates are
                    assigned to the default stage automatically.
                  </p>
                </div>
                <button
                  v-if="isAdmin"
                  class="btn btn-primary"
                  @click="showAddStage = !showAddStage"
                >
                  {{ showAddStage ? 'Cancel' : '+ Add Stage' }}
                </button>
              </div>

              <form v-if="showAddStage && isAdmin" class="add-member-box" @submit.prevent="handleCreateStage">
                <div class="form-grid-2">
                  <div class="field">
                    <label>Stage Name <span class="req">*</span></label>
                    <input v-model="newStageForm.name" class="input" type="text" required placeholder="e.g. Technical Round" />
                  </div>
                  <div class="field">
                    <label>Color</label>
                    <input v-model="newStageForm.color" class="input" type="color" style="height: 42px; padding: 0.25rem" />
                  </div>
                </div>
                <label style="display: flex; align-items: center; gap: 0.5rem; font-size: 0.86rem; font-weight: 500">
                  <input v-model="newStageForm.isDefault" type="checkbox" />
                  Set as default stage for new candidates
                </label>
                <div>
                  <button type="submit" class="btn btn-primary" :disabled="savingStage">
                    {{ savingStage ? 'Creating...' : 'Create Stage' }}
                  </button>
                </div>
              </form>

              <div v-if="loadingStages" class="empty-note">Loading pipeline stages...</div>
              <div v-else class="table-wrap">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th v-if="isAdmin" style="width: 36px" />
                      <th>Stage</th>
                      <th>Key</th>
                      <th>Default</th>
                      <th v-if="isAdmin" style="text-align: right">Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr
                      v-for="st in stages"
                      :key="st.id"
                      :draggable="isAdmin && editingStageId !== st.id"
                      class="stage-row"
                      :class="{
                        'stage-dragging': draggingStageId === st.id,
                        'stage-drag-over': dragOverStageId === st.id,
                      }"
                      @dragstart="onStageDragStart(st, $event)"
                      @dragover.prevent="onStageDragOver(st.id)"
                      @drop.prevent="onStageDrop(st.id)"
                      @dragend="onStageDragEnd"
                    >
                      <template v-if="editingStageId === st.id">
                        <td v-if="isAdmin" />
                        <td>
                          <div style="display: flex; align-items: center; gap: 0.5rem">
                            <input v-model="editStageForm.color" type="color" style="width: 34px; height: 34px; border: none; background: transparent" />
                            <input v-model="editStageForm.name" class="input" type="text" required />
                          </div>
                        </td>
                        <td class="muted">{{ st.stageKey }}</td>
                        <td>
                          <input v-model="editStageForm.isDefault" type="checkbox" />
                        </td>
                        <td style="text-align: right; white-space: nowrap">
                          <button type="button" class="text-btn" :disabled="savingStage" @click="handleUpdateStage(st.id)">Save</button>
                          <button type="button" class="text-btn" style="color: var(--slate-500); margin-left: 0.5rem" @click="editingStageId = null">Cancel</button>
                        </td>
                      </template>
                      <template v-else>
                        <td v-if="isAdmin" class="drag-handle" title="Drag to reorder">⋮⋮</td>
                        <td>
                          <div style="display: flex; align-items: center; gap: 0.6rem">
                            <span style="width: 10px; height: 10px; border-radius: 999px; display: inline-block" :style="{ backgroundColor: st.color }" />
                            <span class="member-name">{{ st.name }}</span>
                          </div>
                        </td>
                        <td class="muted">{{ st.stageKey }}</td>
                        <td>
                          <span v-if="st.isDefault" class="badge badge-emerald">Default</span>
                          <span v-else class="muted">—</span>
                        </td>
                        <td v-if="isAdmin" style="text-align: right; white-space: nowrap">
                          <button type="button" class="text-btn" @click="startEditStage(st)">Edit</button>
                          <button
                            v-if="stages.length > 1"
                            type="button"
                            class="text-btn"
                            style="color: var(--rose-600); margin-left: 0.65rem"
                            @click="handleDeleteStage(st)"
                          >
                            Delete
                          </button>
                        </td>
                      </template>
                    </tr>
                  </tbody>
                </table>
              </div>
            </section>
          </template>

          <!-- ORGANISATION SETTINGS -->
          <template v-else>
            <section class="panel">
              <div class="panel-header">
                <div>
                  <h3>Organisation Profile</h3>
                  <p>
                    {{
                      isAdmin
                        ? 'Update your organisation details visible across Recruit CRM.'
                        : 'Only organisation administrators can modify these settings.'
                    }}
                  </p>
                </div>
              </div>

              <div
                v-if="orgFeedback.text"
                class="alert"
                :class="orgFeedback.type === 'success' ? 'alert-success' : 'alert-error'"
                style="margin-bottom: 1rem"
              >
                {{ orgFeedback.text }}
              </div>

              <form class="settings-form" @submit.prevent="handleSaveOrg">
                <div class="field">
                  <label for="edit-org-name">Organisation Name <span class="req">*</span></label>
                  <input
                    id="edit-org-name"
                    v-model="orgForm.name"
                    class="input"
                    type="text"
                    required
                    :disabled="!isAdmin"
                  />
                </div>

                <div class="form-grid-2">
                  <div class="field">
                    <label for="edit-org-industry">Industry</label>
                    <input
                      id="edit-org-industry"
                      v-model="orgForm.industry"
                      class="input"
                      type="text"
                      :disabled="!isAdmin"
                      placeholder="e.g. Software & SaaS"
                    />
                  </div>
                  <div class="field">
                    <label for="edit-org-domain">Domain</label>
                    <input
                      id="edit-org-domain"
                      v-model="orgForm.domain"
                      class="input"
                      type="text"
                      :disabled="!isAdmin"
                      placeholder="e.g. acme.com"
                    />
                  </div>
                </div>

                <div class="field">
                  <label for="edit-org-desc">Description</label>
                  <textarea
                    id="edit-org-desc"
                    v-model="orgForm.description"
                    class="textarea"
                    rows="3"
                    :disabled="!isAdmin"
                    placeholder="Describe your organisation"
                  />
                </div>

                <div v-if="isAdmin">
                  <button type="submit" class="btn btn-primary" :disabled="savingOrg">
                    {{ savingOrg ? 'Saving...' : 'Save Changes' }}
                  </button>
                </div>
              </form>
            </section>
          </template>
        </main>
      </div>

      <!-- 3. PROFILE MANAGEMENT VIEW -->
      <main v-else-if="activeView === 'profile'" class="main-canvas profile-canvas">
        <div class="canvas-header">
          <div>
            <button type="button" class="back-link-btn" @click="openHome('overview')">
              ← Back to Workspace
            </button>
            <h1>Account &amp; Profile</h1>
            <p class="muted">Manage your personal information and account security.</p>
          </div>
        </div>

        <div class="profile-layout">
          <!-- Left Identity Card -->
          <aside class="panel profile-identity-card">
            <div class="profile-avatar-xl">{{ userInitials }}</div>
            <h2 class="profile-identity-name">{{ state.user.firstName }} {{ state.user.lastName }}</h2>
            <p class="profile-identity-email">{{ state.user.email }}</p>
            <span class="badge badge-brand">{{ state.user.role }}</span>

            <div class="profile-meta-list">
              <div class="profile-meta-row">
                <span class="meta-label">Organisation</span>
                <strong>{{ state.organisation.name }}</strong>
              </div>
              <div v-if="state.organisation.industry" class="profile-meta-row">
                <span class="meta-label">Industry</span>
                <strong>{{ state.organisation.industry }}</strong>
              </div>
            </div>
          </aside>

          <!-- Right Settings Column -->
          <div class="profile-forms-col">
            <section class="panel">
              <div class="panel-header">
                <div>
                  <h3>Personal Information</h3>
                  <p>Update how your name appears to your recruiting team.</p>
                </div>
              </div>

              <div
                v-if="profileFeedback.text"
                class="alert"
                :class="profileFeedback.type === 'success' ? 'alert-success' : 'alert-error'"
                style="margin-bottom: 1rem"
              >
                {{ profileFeedback.text }}
              </div>

              <form class="settings-form" @submit.prevent="handleSaveProfile">
                <div class="form-grid-2">
                  <div class="field">
                    <label for="profile-first">First Name <span class="req">*</span></label>
                    <input id="profile-first" v-model="profileForm.firstName" class="input" type="text" required />
                  </div>
                  <div class="field">
                    <label for="profile-last">Last Name <span class="req">*</span></label>
                    <input id="profile-last" v-model="profileForm.lastName" class="input" type="text" required />
                  </div>
                </div>

                <div class="field">
                  <label>Work Email</label>
                  <input :value="state.user.email" class="input" type="email" disabled />
                  <small class="field-hint">Your work email is managed by your organisation and cannot be changed here.</small>
                </div>

                <div class="form-action-row">
                  <button type="submit" class="btn btn-primary" :disabled="savingProfile">
                    {{ savingProfile ? 'Saving...' : 'Save Changes' }}
                  </button>
                </div>
              </form>
            </section>

            <section class="panel security-row-panel">
              <div>
                <h3 style="margin: 0; font-size: 0.96rem">Password &amp; Security</h3>
                <p class="muted" style="margin: 0.2rem 0 0">Keep your account secure by updating your password periodically.</p>
              </div>
              <button type="button" class="btn btn-secondary" @click="openPasswordModal">
                Update Password
              </button>
            </section>
          </div>
        </div>

        <!-- Update Password Modal -->
        <div v-if="showPasswordModal" class="modal-backdrop" @click.self="closePasswordModal">
          <div class="modal-card">
            <div class="modal-header">
              <div>
                <h3>Update Password</h3>
                <p class="muted">Enter your current password to set a new one.</p>
              </div>
              <button type="button" class="modal-close" aria-label="Close" @click="closePasswordModal">
                ✕
              </button>
            </div>

            <div
              v-if="passwordFeedback.text"
              class="alert"
              :class="passwordFeedback.type === 'success' ? 'alert-success' : 'alert-error'"
              style="margin-bottom: 1rem"
            >
              {{ passwordFeedback.text }}
            </div>

            <form class="settings-form" @submit.prevent="handleChangePassword">
              <div class="field">
                <label for="old-password">Current Password <span class="req">*</span></label>
                <input
                  id="old-password"
                  v-model="passwordForm.oldPassword"
                  class="input"
                  type="password"
                  autocomplete="current-password"
                  placeholder="Enter your current password"
                  required
                />
              </div>

              <div class="field">
                <label for="new-password">New Password <span class="req">*</span></label>
                <input
                  id="new-password"
                  v-model="passwordForm.newPassword"
                  class="input"
                  type="password"
                  autocomplete="new-password"
                  placeholder="At least 8 characters"
                  required
                />
              </div>

              <div class="field">
                <label for="confirm-new-password">Confirm New Password <span class="req">*</span></label>
                <input
                  id="confirm-new-password"
                  v-model="passwordForm.confirmPassword"
                  class="input"
                  type="password"
                  autocomplete="new-password"
                  placeholder="Re-enter new password"
                  required
                />
              </div>

              <div class="modal-footer">
                <button type="button" class="btn btn-secondary" @click="closePasswordModal">
                  Cancel
                </button>
                <button type="submit" class="btn btn-primary" :disabled="savingPassword">
                  {{ savingPassword ? 'Updating...' : 'Update Password' }}
                </button>
              </div>
            </form>
          </div>
        </div>
      </main>
    </div>
  </div>
</template>

<style scoped>
.portal-shell {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: var(--slate-50);
}

/* Top Pane */
.top-pane {
  position: sticky;
  top: 0;
  z-index: 30;
  height: 64px;
  background: var(--slate-900);
  color: #ffffff;
  padding: 0 1.5rem;
  display: grid;
  grid-template-columns: 240px minmax(280px, 1fr) auto;
  align-items: center;
  gap: 1.5rem;
  border-bottom: 1px solid var(--slate-800);
}

.brand-btn {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  background: transparent;
  border: none;
  color: #ffffff;
  cursor: pointer;
  padding: 0.25rem 0;
  text-align: left;
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: linear-gradient(135deg, var(--brand-500), var(--brand-700));
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.brand-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.brand-name {
  font-weight: 700;
  font-size: 0.98rem;
  line-height: 1.15;
}

.brand-org {
  font-size: 0.72rem;
  color: var(--slate-400);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 170px;
}

/* Search & Filter */
.top-center {
  position: relative;
  max-width: 620px;
  width: 100%;
  justify-self: center;
}

.search-bar {
  display: flex;
  align-items: center;
  background: var(--slate-800);
  border: 1px solid var(--slate-700);
  border-radius: 9px;
  padding: 0.25rem 0.35rem 0.25rem 0.75rem;
  gap: 0.5rem;
}

.search-bar:focus-within {
  border-color: var(--brand-500);
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.25);
}

.search-icon {
  color: var(--slate-400);
  flex-shrink: 0;
}

.search-input {
  flex: 1;
  background: transparent;
  border: none;
  color: #ffffff;
  font: inherit;
  font-size: 0.875rem;
  outline: none;
}

.search-input::placeholder {
  color: var(--slate-400);
}

.filter-trigger {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
  padding: 0.38rem 0.7rem;
  border-radius: 7px;
  border: 1px solid var(--slate-700);
  background: var(--slate-900);
  color: var(--slate-200);
  font: inherit;
  font-size: 0.8rem;
  font-weight: 600;
  cursor: pointer;
}

.filter-trigger:hover,
.filter-trigger.active {
  background: var(--brand-600);
  border-color: var(--brand-500);
  color: #ffffff;
}

.filter-count {
  background: rgba(255, 255, 255, 0.22);
  padding: 0.05rem 0.4rem;
  border-radius: 999px;
  font-size: 0.72rem;
}

.filter-popover {
  position: absolute;
  top: calc(100% + 0.5rem);
  right: 0;
  width: 380px;
  max-width: 92vw;
  background: #ffffff;
  color: var(--slate-900);
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-md);
  padding: 1rem 1.15rem;
  z-index: 40;
}

.filter-popover-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.85rem;
  font-weight: 700;
  font-size: 0.9rem;
}

.filter-fields {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
}

.filter-popover-footer {
  margin-top: 1rem;
  display: flex;
  justify-content: flex-end;
}

.btn-sm {
  padding: 0.45rem 0.9rem;
  font-size: 0.82rem;
}

.text-btn {
  background: transparent;
  border: none;
  color: var(--brand-600);
  font: inherit;
  font-size: 0.8rem;
  font-weight: 600;
  cursor: pointer;
}

/* Top Right Actions */
.top-right {
  display: flex;
  align-items: center;
  gap: 0.6rem;
}

.top-icon-btn,
.profile-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  padding: 0;
  border-radius: 999px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--slate-200);
  cursor: pointer;
  transition: background-color 0.15s ease, color 0.15s ease;
}

.top-icon-btn:hover,
.profile-btn:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #ffffff;
}

.top-icon-btn.active,
.profile-btn.active {
  background: var(--brand-600);
  color: #ffffff;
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
  width: 28px;
  height: 28px;
  font-size: 0.72rem;
}

.avatar-lg {
  width: 52px;
  height: 52px;
  font-size: 1.05rem;
}

/* Body & Layouts */
.portal-body {
  flex: 1;
  display: flex;
}

.main-canvas {
  flex: 1;
  max-width: 1200px;
  width: 100%;
  margin: 0 auto;
  padding: 1.75rem 2rem;
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.profile-canvas {
  max-width: 1080px;
}

.back-link-btn {
  background: transparent;
  border: none;
  color: var(--slate-500);
  font: inherit;
  font-size: 0.82rem;
  font-weight: 600;
  padding: 0;
  margin-bottom: 0.35rem;
  cursor: pointer;
}

.back-link-btn:hover {
  color: var(--brand-600);
}

.profile-layout {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: 1.5rem;
  align-items: start;
}

.profile-identity-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  padding: 1.75rem 1.35rem;
}

.profile-avatar-xl {
  width: 72px;
  height: 72px;
  border-radius: 999px;
  background: var(--brand-600);
  color: #ffffff;
  font-size: 1.45rem;
  font-weight: 700;
  display: grid;
  place-items: center;
  margin-bottom: 0.85rem;
}

.profile-identity-name {
  margin: 0;
  font-size: 1.15rem;
  color: var(--slate-900);
}

.profile-identity-email {
  margin: 0.25rem 0 0.75rem;
  font-size: 0.84rem;
  color: var(--slate-500);
  word-break: break-word;
}

.profile-meta-list {
  width: 100%;
  margin-top: 1.25rem;
  padding-top: 1rem;
  border-top: 1px solid var(--slate-100);
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
  text-align: left;
}

.profile-meta-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.83rem;
}

.meta-label {
  color: var(--slate-500);
}

.profile-forms-col {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.field-hint {
  font-size: 0.76rem;
  color: var(--slate-500);
}

.form-action-row {
  display: flex;
  justify-content: flex-end;
  padding-top: 0.25rem;
}

.security-row-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  flex-wrap: wrap;
}

.modal-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.45);
  display: grid;
  place-items: center;
  padding: 1rem;
  z-index: 80;
}

.modal-card {
  width: 100%;
  max-width: 440px;
  background: #ffffff;
  border-radius: var(--radius-lg);
  border: 1px solid var(--slate-200);
  padding: 1.4rem 1.5rem;
  box-shadow: 0 24px 48px rgba(15, 23, 42, 0.2);
}

.modal-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 0.75rem;
  margin-bottom: 1rem;
}

.modal-header h3 {
  margin: 0;
  font-size: 1.05rem;
}

.modal-close {
  background: transparent;
  border: none;
  color: var(--slate-400);
  font-size: 1rem;
  cursor: pointer;
  padding: 0.15rem 0.35rem;
  border-radius: 6px;
}

.modal-close:hover {
  background: var(--slate-100);
  color: var(--slate-700);
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 0.65rem;
  padding-top: 0.35rem;
}

.profile-menu-wrap {
  position: relative;
}

.profile-dropdown-backdrop {
  position: fixed;
  inset: 0;
  z-index: 59;
}

.profile-dropdown {
  position: absolute;
  top: calc(100% + 0.5rem);
  right: 0;
  width: 220px;
  background: #ffffff;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-md);
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.14);
  padding: 0.4rem;
  z-index: 60;
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
}

.profile-dropdown-head {
  padding: 0.5rem 0.65rem 0.6rem;
  border-bottom: 1px solid var(--slate-100);
  margin-bottom: 0.25rem;
  display: flex;
  flex-direction: column;
  gap: 0.1rem;
}

.profile-dropdown-head strong {
  font-size: 0.85rem;
  color: var(--slate-900);
}

.profile-dropdown-head span {
  font-size: 0.74rem;
  color: var(--slate-500);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-dropdown-item {
  width: 100%;
  text-align: left;
  background: transparent;
  border: none;
  border-radius: 7px;
  padding: 0.5rem 0.65rem;
  font: inherit;
  font-size: 0.84rem;
  font-weight: 500;
  color: var(--slate-700);
  cursor: pointer;
}

.profile-dropdown-item:hover {
  background: var(--slate-100);
  color: var(--slate-900);
}

.profile-dropdown-item.danger {
  color: var(--rose-600);
}

.profile-dropdown-item.danger:hover {
  background: #fef2f2;
  color: var(--rose-700);
}

@media (max-width: 900px) {
  .profile-layout {
    grid-template-columns: 1fr;
  }
}

.canvas-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
}

.canvas-header h1 {
  margin: 0 0 0.2rem;
  font-size: 1.45rem;
  letter-spacing: -0.02em;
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

/* Settings Layout with Left Pane */
.settings-layout {
  flex: 1;
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  width: 100%;
}

.settings-sidebar {
  background: #ffffff;
  border-right: 1px solid var(--slate-200);
  padding: 1.5rem 1rem;
}

.settings-sidebar-title {
  font-size: 0.75rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.06em;
  color: var(--slate-500);
  padding: 0 0.75rem 0.75rem;
}

.settings-nav {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}

.settings-nav-item {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  width: 100%;
  padding: 0.62rem 0.75rem;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--slate-700);
  font: inherit;
  font-size: 0.9rem;
  font-weight: 500;
  cursor: pointer;
  text-align: left;
}

.settings-nav-item:hover {
  background: var(--slate-100);
}

.settings-nav-item.active {
  background: var(--brand-50);
  color: var(--brand-700);
  font-weight: 600;
}

.nav-count {
  margin-left: auto;
  font-size: 0.72rem;
  font-weight: 600;
  padding: 0.1rem 0.45rem;
  border-radius: 999px;
  background: var(--slate-100);
  color: var(--slate-600);
}

.settings-content {
  padding: 1.75rem 2rem;
  max-width: 1080px;
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
  min-width: 0;
}

.settings-content.full-width {
  max-width: none;
  padding: 1.5rem 1.75rem;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 1rem;
}

.stat-card {
  background: #ffffff;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-md);
  padding: 1.15rem 1.25rem;
  box-shadow: var(--shadow-sm);
}

.stat-label {
  font-size: 0.75rem;
  font-weight: 700;
  color: var(--slate-500);
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.stat-value {
  margin-top: 0.35rem;
  font-size: 1.55rem;
  font-weight: 700;
  color: var(--slate-900);
  letter-spacing: -0.02em;
}

.stat-text {
  font-size: 1.2rem;
}

.stat-hint {
  margin-top: 0.2rem;
  font-size: 0.8rem;
  color: var(--slate-500);
}

.quick-actions {
  display: flex;
  gap: 0.75rem;
  flex-wrap: wrap;
}

/* Panels & Tables */
.panel {
  background: #ffffff;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-lg);
  padding: 1.5rem 1.75rem;
  box-shadow: var(--shadow-sm);
}

.panel-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1.25rem;
}

.panel-header h3 {
  margin: 0 0 0.2rem;
  font-size: 1.05rem;
  font-weight: 700;
}

.panel-header p {
  margin: 0;
  font-size: 0.86rem;
  color: var(--slate-500);
}

.add-member-box {
  background: var(--slate-50);
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-md);
  padding: 1.25rem;
  margin-bottom: 1.25rem;
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
}

.invite-note {
  font-size: 0.82rem;
  color: var(--brand-700);
  background: var(--brand-50);
  border: 1px solid var(--brand-100);
  padding: 0.55rem 0.8rem;
  border-radius: var(--radius-sm);
  font-weight: 500;
}

.table-wrap {
  overflow-x: auto;
}

.data-table {
  width: 100%;
  border-collapse: collapse;
}

.data-table th {
  text-align: left;
  font-size: 0.75rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: var(--slate-500);
  padding: 0.75rem;
  border-bottom: 1px solid var(--slate-200);
}

.data-table td {
  padding: 0.9rem 0.75rem;
  border-bottom: 1px solid var(--slate-100);
  font-size: 0.9rem;
}

.stage-row[draggable='true'] {
  cursor: grab;
}

.stage-row[draggable='true']:active {
  cursor: grabbing;
}

.stage-dragging {
  opacity: 0.45;
}

.stage-drag-over td {
  border-top: 2px solid var(--brand-600);
  background: var(--brand-50);
}

.drag-handle {
  color: var(--slate-400);
  font-weight: 700;
  letter-spacing: -1px;
  user-select: none;
  text-align: center;
}

.member-cell {
  display: flex;
  align-items: center;
  gap: 0.7rem;
}

.member-name {
  font-weight: 600;
  color: var(--slate-900);
}

.muted {
  color: var(--slate-500);
  margin: 0;
}

.settings-form {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  max-width: 640px;
}

.profile-summary {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding-bottom: 1.25rem;
  margin-bottom: 1.25rem;
  border-bottom: 1px solid var(--slate-200);
}

.profile-summary h3 {
  margin: 0 0 0.15rem;
  font-size: 1.1rem;
}

.empty-note {
  color: var(--slate-500);
  font-size: 0.9rem;
}

.empty-module {
  text-align: center;
  padding: 3.5rem 2rem;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.75rem;
}

.empty-module h3 {
  margin: 0.5rem 0 0;
  font-size: 1.2rem;
}

.empty-module p {
  margin: 0;
  color: var(--slate-500);
  max-width: 460px;
}

@media (max-width: 900px) {
  .top-pane {
    grid-template-columns: auto 1fr auto;
    padding: 0 1rem;
    gap: 0.75rem;
  }
  .brand-org,
  .profile-btn-name,
  .top-icon-btn span {
    display: none;
  }
  .settings-layout {
    grid-template-columns: 1fr;
  }
  .settings-sidebar {
    border-right: none;
    border-bottom: 1px solid var(--slate-200);
    padding: 0.75rem 1rem;
  }
  .settings-nav {
    flex-direction: row;
  }
}
</style>

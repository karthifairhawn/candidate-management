<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { apiRequest } from '../services/api'

const props = defineProps({
  user: { type: Object, required: true },
  organisation: { type: Object, required: true },
  isAdmin: { type: Boolean, default: false },
})

const emit = defineEmits(['navigate-home', 'navigate-settings'])

const router = useRouter()
const loading = ref(true)
const error = ref('')
const overview = ref(null)

async function fetchOverview() {
  loading.value = true
  error.value = ''
  try {
    overview.value = await apiRequest('/candidates/overview')
  } catch (err) {
    error.value = err.message || 'Could not load overview metrics'
  } finally {
    loading.value = false
  }
}

const resumeCoveragePercent = computed(() => {
  if (!overview.value || !overview.value.totalCandidates) return 0
  return Math.round((overview.value.candidatesWithResume / overview.value.totalCandidates) * 100)
})

const hireRatePercent = computed(() => {
  if (!overview.value || !overview.value.totalCandidates) return 0
  return Math.round((overview.value.hiredCount / overview.value.totalCandidates) * 100)
})

const maxStageCount = computed(() => {
  if (!overview.value?.stageBreakdown?.length) return 1
  return Math.max(1, ...overview.value.stageBreakdown.map((s) => s.count))
})

const maxRecruiterCount = computed(() => {
  if (!overview.value?.recruiterWorkload?.length) return 1
  return Math.max(1, ...overview.value.recruiterWorkload.map((r) => r.candidateCount))
})

function stageColor(statusKey) {
  const match = overview.value?.stageBreakdown?.find(
    (s) => s.stageKey.toUpperCase() === (statusKey || '').toUpperCase()
  )
  return match?.color || '#6366F1'
}

function stageName(statusKey) {
  const match = overview.value?.stageBreakdown?.find(
    (s) => s.stageKey.toUpperCase() === (statusKey || '').toUpperCase()
  )
  return match?.name || statusKey || 'New'
}

function initials(first, last) {
  return `${first?.[0] || ''}${last?.[0] || ''}`.toUpperCase() || 'C'
}

function nameInitials(fullName) {
  if (!fullName) return 'R'
  return fullName
    .split(' ')
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase()
}

function timeAgo(iso) {
  if (!iso) return ''
  const diffMs = Date.now() - new Date(iso).getTime()
  const mins = Math.floor(diffMs / 60000)
  if (mins < 1) return 'Just now'
  if (mins < 60) return `${mins}m ago`
  const hrs = Math.floor(mins / 60)
  if (hrs < 24) return `${hrs}h ago`
  const days = Math.floor(hrs / 24)
  if (days < 7) return `${days}d ago`
  return new Date(iso).toLocaleDateString(undefined, { month: 'short', day: 'numeric' })
}

function openCandidate(id) {
  router.push({ name: 'candidate-detail', params: { id } })
}

onMounted(fetchOverview)
</script>

<template>
  <div class="overview-wrap">
    <div class="overview-header">
      <div>
        <h1>Welcome back, {{ user.firstName }}</h1>
        <p class="muted">
          Live hiring pulse for <strong>{{ organisation.name }}</strong>
          <span v-if="organisation.industry"> · {{ organisation.industry }}</span>
        </p>
      </div>
      <div class="header-actions">
        <button type="button" class="btn btn-secondary" @click="fetchOverview">
          Refresh
        </button>
        <button type="button" class="btn btn-primary" @click="emit('navigate-home', 'candidates')">
          Open Candidates
        </button>
      </div>
    </div>

    <div v-if="loading" class="panel state-box">Loading workspace metrics...</div>
    <div v-else-if="error" class="alert alert-error">{{ error }}</div>

    <template v-else-if="overview">
      <!-- KPI Row -->
      <section class="kpi-grid">
        <article class="kpi-card clickable" @click="emit('navigate-home', 'candidates')">
          <div class="kpi-top">
            <span class="kpi-label">Total Candidates</span>
            <span class="kpi-pill pill-indigo">+{{ overview.addedThisWeek }} this week</span>
          </div>
          <div class="kpi-value">{{ overview.totalCandidates }}</div>
          <div class="kpi-foot">{{ overview.totalNotes }} recruiter notes logged</div>
        </article>

        <article class="kpi-card clickable" @click="emit('navigate-home', 'candidates')">
          <div class="kpi-top">
            <span class="kpi-label">Active Pipeline</span>
            <span class="kpi-pill pill-sky">In Progress</span>
          </div>
          <div class="kpi-value">{{ overview.activePipelineCount }}</div>
          <div class="kpi-foot">
            Across {{ overview.stageBreakdown.length }} configured stages
          </div>
        </article>

        <article class="kpi-card">
          <div class="kpi-top">
            <span class="kpi-label">Hired</span>
            <span class="kpi-pill pill-emerald">{{ hireRatePercent }}% rate</span>
          </div>
          <div class="kpi-value">{{ overview.hiredCount }}</div>
          <div class="kpi-foot">{{ overview.rejectedCount }} archived / rejected</div>
        </article>

        <article class="kpi-card">
          <div class="kpi-top">
            <span class="kpi-label">Resume Coverage</span>
            <span class="kpi-pill pill-slate">
              {{ overview.candidatesWithResume }}/{{ overview.totalCandidates }}
            </span>
          </div>
          <div class="kpi-value">{{ resumeCoveragePercent }}%</div>
          <div class="mini-progress">
            <div class="mini-progress-fill" :style="{ width: `${resumeCoveragePercent}%` }" />
          </div>
        </article>
      </section>

      <!-- Main Analytics Row: Pipeline Funnel + Team Workload -->
      <section class="dash-grid-main">
        <div class="panel">
          <div class="panel-head">
            <div>
              <h3>Pipeline Distribution</h3>
              <p class="muted">Candidates across your hiring stages</p>
            </div>
            <button
              v-if="isAdmin"
              type="button"
              class="text-link"
              @click="emit('navigate-settings', 'stages')"
            >
              Configure stages →
            </button>
          </div>

          <div v-if="overview.stageBreakdown.length" class="stage-bars">
            <div
              v-for="stage in overview.stageBreakdown"
              :key="stage.stageKey"
              class="stage-bar-row"
              @click="emit('navigate-home', 'candidates')"
            >
              <div class="stage-bar-meta">
                <span class="stage-dot" :style="{ backgroundColor: stage.color }" />
                <span class="stage-bar-name">{{ stage.name }}</span>
                <span class="stage-bar-count">{{ stage.count }}</span>
              </div>
              <div class="bar-track">
                <div
                  class="bar-fill"
                  :style="{
                    width: `${stage.count ? Math.max(4, (stage.count / maxStageCount) * 100) : 0}%`,
                    backgroundColor: stage.color,
                  }"
                />
              </div>
            </div>
          </div>
          <p v-else class="muted">No stages configured yet.</p>
        </div>

        <div class="panel">
          <div class="panel-head">
            <div>
              <h3>Team Workload</h3>
              <p class="muted">{{ overview.teamMemberCount }} active recruiters</p>
            </div>
            <button
              type="button"
              class="text-link"
              @click="emit('navigate-settings', 'users')"
            >
              Manage team →
            </button>
          </div>

          <div class="workload-list">
            <div v-for="member in overview.recruiterWorkload" :key="member.userId" class="workload-row">
              <div class="member-avatar">{{ nameInitials(member.name) }}</div>
              <div class="workload-info">
                <div class="workload-top">
                  <span class="workload-name">{{ member.name }}</span>
                  <span class="workload-count">{{ member.candidateCount }} candidates</span>
                </div>
                <div class="bar-track slim">
                  <div
                    class="bar-fill indigo"
                    :style="{
                      width: `${member.candidateCount ? Math.max(6, (member.candidateCount / maxRecruiterCount) * 100) : 0}%`,
                    }"
                  />
                </div>
              </div>
            </div>
          </div>

          <div class="skills-block">
            <h4 class="sub-heading">Top Skills in Talent Pool</h4>
            <div v-if="overview.topSkills.length" class="skill-tags">
              <span v-for="item in overview.topSkills" :key="item.skill" class="skill-tag">
                <span>{{ item.skill }}</span>
                <strong>{{ item.count }}</strong>
              </span>
            </div>
            <p v-else class="muted">Add skills to candidates to see talent pool insights.</p>
          </div>
        </div>
      </section>

      <!-- Bottom Activity Row: Recent Candidates + Recent Recruiter Notes -->
      <section class="dash-grid-bottom">
        <div class="panel">
          <div class="panel-head">
            <div>
              <h3>Recent Candidates</h3>
              <p class="muted">Latest profiles added to your pipeline</p>
            </div>
            <button type="button" class="text-link" @click="emit('navigate-home', 'candidates')">
              View all →
            </button>
          </div>

          <div v-if="overview.recentCandidates.length" class="recent-list">
            <button
              v-for="cand in overview.recentCandidates"
              :key="cand.id"
              type="button"
              class="recent-cand-row"
              @click="openCandidate(cand.id)"
            >
              <div class="cand-avatar">{{ initials(cand.firstName, cand.lastName) }}</div>
              <div class="cand-main">
                <div class="cand-name">
                  {{ cand.firstName }} {{ cand.lastName }}
                  <span v-if="cand.hasResume" class="resume-tag">Resume</span>
                </div>
                <div class="cand-sub">
                  {{ cand.currentTitle || 'No title' }}
                  <span v-if="cand.location"> · {{ cand.location }}</span>
                </div>
              </div>
              <div class="cand-right">
                <span class="stage-chip">
                  <span class="stage-dot" :style="{ backgroundColor: stageColor(cand.status) }" />
                  {{ stageName(cand.status) }}
                </span>
                <span class="time-text">{{ timeAgo(cand.createdAt) }}</span>
              </div>
            </button>
          </div>
          <p v-else class="muted">No candidates yet. Add your first candidate to get started.</p>
        </div>

        <div class="panel">
          <div class="panel-head">
            <div>
              <h3>Recent Recruiter Activity</h3>
              <p class="muted">Latest screening &amp; interview activity</p>
            </div>
          </div>

          <div v-if="overview.recentNotes.length" class="activity-list">
            <button
              v-for="note in overview.recentNotes"
              :key="note.id"
              type="button"
              class="activity-row"
              @click="openCandidate(note.candidateId)"
            >
              <div class="activity-top">
                <strong>{{ note.authorName }}</strong>
                <span class="activity-on">on</span>
                <span class="activity-cand">{{ note.candidateName }}</span>
                <span class="time-text">{{ timeAgo(note.createdAt) }}</span>
              </div>
              <p class="activity-excerpt">{{ note.content }}</p>
            </button>
          </div>
          <p v-else class="muted">No recruiter notes logged yet. Open any candidate to add a note.</p>
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.overview-wrap {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.overview-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  flex-wrap: wrap;
}

.overview-header h1 {
  margin: 0;
  font-size: 1.55rem;
  letter-spacing: -0.02em;
}

.header-actions {
  display: flex;
  gap: 0.65rem;
}

.state-box {
  text-align: center;
  padding: 2.5rem;
  color: var(--slate-500);
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 1rem;
}

.kpi-card {
  background: #ffffff;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-lg);
  padding: 1.15rem 1.25rem;
  box-shadow: var(--shadow-sm);
  display: flex;
  flex-direction: column;
  gap: 0.45rem;
  transition: border-color 0.15s ease, transform 0.15s ease;
}

.kpi-card.clickable {
  cursor: pointer;
}

.kpi-card.clickable:hover {
  border-color: var(--brand-400);
  transform: translateY(-1px);
}

.kpi-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
}

.kpi-label {
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--slate-500);
}

.kpi-pill {
  padding: 0.15rem 0.5rem;
  border-radius: 999px;
  font-size: 0.7rem;
  font-weight: 700;
}

.pill-indigo {
  background: #eef2ff;
  color: #4338ca;
}

.pill-sky {
  background: #e0f2fe;
  color: #0369a1;
}

.pill-emerald {
  background: #dcfce7;
  color: #15803d;
}

.pill-slate {
  background: var(--slate-100);
  color: var(--slate-700);
}

.kpi-value {
  font-size: 1.85rem;
  font-weight: 800;
  letter-spacing: -0.03em;
  color: var(--slate-900);
  line-height: 1.1;
}

.kpi-foot {
  font-size: 0.78rem;
  color: var(--slate-500);
}

.mini-progress {
  height: 6px;
  border-radius: 999px;
  background: var(--slate-100);
  overflow: hidden;
  margin-top: 0.25rem;
}

.mini-progress-fill {
  height: 100%;
  border-radius: 999px;
  background: var(--brand-600);
  transition: width 0.25s ease;
}

.dash-grid-main {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr);
  gap: 1.25rem;
  align-items: start;
}

.dash-grid-bottom {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 1.25rem;
  align-items: start;
}

.panel {
  background: #ffffff;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-lg);
  padding: 1.25rem 1.4rem;
  box-shadow: var(--shadow-sm);
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 0.75rem;
  margin-bottom: 1rem;
}

.panel-head h3 {
  margin: 0;
  font-size: 0.98rem;
}

.text-link {
  background: transparent;
  border: none;
  color: var(--brand-600);
  font: inherit;
  font-size: 0.8rem;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
}

.text-link:hover {
  text-decoration: underline;
}

.stage-bars {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
}

.stage-bar-row {
  cursor: pointer;
}

.stage-bar-meta {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  font-size: 0.84rem;
  margin-bottom: 0.3rem;
}

.stage-dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  flex-shrink: 0;
}

.stage-bar-name {
  font-weight: 600;
  color: var(--slate-800);
}

.stage-bar-count {
  margin-left: auto;
  font-weight: 700;
  color: var(--slate-700);
}

.bar-track {
  height: 9px;
  border-radius: 999px;
  background: var(--slate-100);
  overflow: hidden;
}

.bar-track.slim {
  height: 6px;
}

.bar-fill {
  height: 100%;
  border-radius: 999px;
  transition: width 0.25s ease;
}

.bar-fill.indigo {
  background: var(--brand-600);
}

.workload-list {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
}

.workload-row {
  display: flex;
  align-items: center;
  gap: 0.7rem;
}

.member-avatar {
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

.workload-info {
  flex: 1;
  min-width: 0;
}

.workload-top {
  display: flex;
  justify-content: space-between;
  font-size: 0.82rem;
  margin-bottom: 0.28rem;
}

.workload-name {
  font-weight: 600;
  color: var(--slate-800);
}

.workload-count {
  color: var(--slate-500);
  font-size: 0.76rem;
}

.skills-block {
  margin-top: 1.25rem;
  padding-top: 1rem;
  border-top: 1px solid var(--slate-100);
}

.sub-heading {
  margin: 0 0 0.65rem;
  font-size: 0.84rem;
  color: var(--slate-700);
}

.skill-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.45rem;
}

.skill-tag {
  display: inline-flex;
  align-items: center;
  gap: 0.35rem;
  padding: 0.25rem 0.6rem;
  border-radius: 999px;
  background: var(--slate-100);
  color: var(--slate-800);
  font-size: 0.78rem;
  font-weight: 500;
}

.skill-tag strong {
  color: var(--brand-700);
  font-size: 0.74rem;
}

.recent-list,
.activity-list {
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
}

.recent-cand-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 0.65rem 0.75rem;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-md);
  background: #ffffff;
  text-align: left;
  font: inherit;
  cursor: pointer;
  transition: border-color 0.15s ease, background-color 0.15s ease;
}

.recent-cand-row:hover {
  border-color: var(--brand-400);
  background: var(--slate-50);
}

.cand-avatar {
  width: 36px;
  height: 36px;
  border-radius: 999px;
  background: var(--brand-600);
  color: #ffffff;
  font-size: 0.78rem;
  font-weight: 700;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.cand-main {
  flex: 1;
  min-width: 0;
}

.cand-name {
  font-size: 0.88rem;
  font-weight: 600;
  color: var(--slate-900);
  display: flex;
  align-items: center;
  gap: 0.4rem;
}

.resume-tag {
  padding: 0.08rem 0.4rem;
  border-radius: 999px;
  background: #eef2ff;
  color: #4338ca;
  font-size: 0.66rem;
  font-weight: 700;
}

.cand-sub {
  font-size: 0.78rem;
  color: var(--slate-500);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cand-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 0.25rem;
  flex-shrink: 0;
}

.stage-chip {
  display: inline-flex;
  align-items: center;
  gap: 0.35rem;
  padding: 0.16rem 0.5rem;
  border-radius: 999px;
  background: var(--slate-100);
  color: var(--slate-800);
  font-size: 0.72rem;
  font-weight: 600;
}

.time-text {
  font-size: 0.72rem;
  color: var(--slate-400);
}

.activity-row {
  width: 100%;
  text-align: left;
  font: inherit;
  padding: 0.75rem 0.85rem;
  border: 1px solid var(--slate-200);
  border-radius: var(--radius-md);
  background: var(--slate-50);
  cursor: pointer;
  transition: border-color 0.15s ease;
}

.activity-row:hover {
  border-color: var(--brand-400);
}

.activity-top {
  display: flex;
  align-items: center;
  gap: 0.35rem;
  font-size: 0.78rem;
  margin-bottom: 0.3rem;
  flex-wrap: wrap;
}

.activity-on {
  color: var(--slate-500);
}

.activity-cand {
  font-weight: 600;
  color: var(--brand-700);
}

.activity-top .time-text {
  margin-left: auto;
}

.activity-excerpt {
  margin: 0;
  font-size: 0.83rem;
  color: var(--slate-700);
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.muted {
  color: var(--slate-500);
  margin: 0.15rem 0 0;
  font-size: 0.84rem;
}

@media (max-width: 1120px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dash-grid-main,
  .dash-grid-bottom {
    grid-template-columns: 1fr;
  }
}
</style>

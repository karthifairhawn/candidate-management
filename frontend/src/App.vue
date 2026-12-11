<script setup>
import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuth } from './composables/useAuth'
import AuthIllustration from './components/AuthIllustration.vue'
import LoginForm from './components/LoginForm.vue'
import SignupForm from './components/SignupForm.vue'
import PortalHome from './components/PortalHome.vue'

const route = useRoute()
const router = useRouter()
const { isAuthenticated } = useAuth()

const mode = computed(() => (route.name === 'signup' ? 'signup' : 'login'))

watch(isAuthenticated, (authed) => {
  if (authed && route.meta.guestOnly) {
    router.replace({ name: 'overview' })
  } else if (!authed && route.meta.requiresAuth) {
    router.replace({ name: 'login' })
  }
})
</script>

<template>
  <PortalHome v-if="isAuthenticated" />

  <div v-else class="auth-layout">
    <!-- Left Brand & Illustration Showcase -->
    <section class="auth-showcase">
      <div class="showcase-inner">
        <div class="showcase-brand">
          <div class="brand-mark">
            <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2.2">
              <path d="M12 2L2 7l10 5 10-5-10-5z" />
              <path d="M2 17l10 5 10-5" />
              <path d="M2 12l10 5 10-5" />
            </svg>
          </div>
          <span class="brand-title">Recruit CRM</span>
        </div>

        <div class="showcase-copy">
          <h1>Hire top talent from one unified organisation portal.</h1>
          <p>
            Organise candidate pipelines, collaborate with your hiring team, and find the right
            match in seconds with multi-criteria search.
          </p>
        </div>

        <AuthIllustration />

        <ul class="feature-list">
          <li>
            <span class="check">✓</span>
            <span>Dedicated multi-tenant portal per organisation</span>
          </li>
          <li>
            <span class="check">✓</span>
            <span>Role-based access for Admins &amp; Recruiting Members</span>
          </li>
          <li>
            <span class="check">✓</span>
            <span>Built on Spring Boot, JPA &amp; Vue 3 for speed</span>
          </li>
        </ul>
      </div>
    </section>

    <!-- Right Form Panel -->
    <section class="auth-panel">
      <div class="auth-panel-inner">
        <div class="mode-tabs">
          <button
            type="button"
            class="mode-tab"
            :class="{ active: mode === 'signup' }"
            @click="router.push({ name: 'signup' })"
          >
            Create Organisation
          </button>
          <button
            type="button"
            class="mode-tab"
            :class="{ active: mode === 'login' }"
            @click="router.push({ name: 'login' })"
          >
            Sign In
          </button>
        </div>

        <SignupForm v-if="mode === 'signup'" @switch-to-login="router.push({ name: 'login' })" />
        <LoginForm v-else @switch-to-signup="router.push({ name: 'signup' })" />
      </div>
    </section>
  </div>
</template>

<style scoped>
.auth-layout {
  display: grid;
  grid-template-columns: minmax(420px, 1.1fr) minmax(420px, 1fr);
  min-height: 100vh;
}

.auth-showcase {
  background: radial-gradient(circle at top left, #1e1b4b 0%, var(--slate-900) 55%, var(--slate-950) 100%);
  color: #ffffff;
  padding: 2.5rem 3.5rem;
  display: flex;
  align-items: center;
  justify-content: center;
}

.showcase-inner {
  max-width: 540px;
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 1.75rem;
}

.showcase-brand {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}

.brand-mark {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: linear-gradient(135deg, var(--brand-500), var(--brand-700));
  display: grid;
  place-items: center;
  color: #ffffff;
}

.brand-title {
  font-size: 1.25rem;
  font-weight: 700;
  letter-spacing: -0.02em;
}

.showcase-copy h1 {
  margin: 0 0 0.75rem;
  font-size: 2rem;
  line-height: 1.2;
  font-weight: 700;
  letter-spacing: -0.03em;
}

.showcase-copy p {
  margin: 0;
  color: var(--slate-300);
  font-size: 0.98rem;
  line-height: 1.6;
}

.feature-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
}

.feature-list li {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  font-size: 0.9rem;
  color: var(--slate-200);
}

.check {
  width: 20px;
  height: 20px;
  border-radius: 999px;
  background: rgba(16, 185, 129, 0.2);
  color: #34d399;
  display: grid;
  place-items: center;
  font-size: 0.75rem;
  font-weight: 700;
  flex-shrink: 0;
}

.auth-panel {
  background: #ffffff;
  padding: 2.5rem 3rem;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow-y: auto;
}

.auth-panel-inner {
  width: 100%;
  max-width: 480px;
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.mode-tabs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  padding: 0.25rem;
  background: var(--slate-100);
  border-radius: 10px;
  gap: 0.25rem;
}

.mode-tab {
  padding: 0.55rem 0.75rem;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--slate-600);
  font: inherit;
  font-size: 0.875rem;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 0.15s ease, color 0.15s ease, box-shadow 0.15s ease;
}

.mode-tab.active {
  background: #ffffff;
  color: var(--slate-900);
  box-shadow: var(--shadow-sm);
}

@media (max-width: 960px) {
  .auth-layout {
    grid-template-columns: 1fr;
  }
  .auth-showcase {
    padding: 2rem 1.5rem;
  }
  .auth-panel {
    padding: 2rem 1.5rem;
  }
}
</style>

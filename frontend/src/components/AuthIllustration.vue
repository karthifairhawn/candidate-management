<template>
  <svg
    class="hero-illustration"
    viewBox="0 0 520 340"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    aria-hidden="true"
  >
    <defs>
      <linearGradient id="bgGlow" x1="0" y1="0" x2="520" y2="340" gradientUnits="userSpaceOnUse">
        <stop offset="0%" stop-color="#6366F1" stop-opacity="0.28" />
        <stop offset="100%" stop-color="#10B981" stop-opacity="0.12" />
      </linearGradient>
      <linearGradient id="cardGrad" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#1E293B" stop-opacity="0.96" />
        <stop offset="100%" stop-color="#0F172A" stop-opacity="0.96" />
      </linearGradient>
      <linearGradient id="accentBar" x1="0" y1="0" x2="1" y2="0">
        <stop offset="0%" stop-color="#818CF8" />
        <stop offset="100%" stop-color="#34D399" />
      </linearGradient>
    </defs>

    <!-- Ambient backdrop -->
    <rect x="16" y="16" width="488" height="308" rx="20" fill="url(#bgGlow)" stroke="#334155" stroke-opacity="0.6" />

    <!-- Window chrome -->
    <circle cx="42" cy="40" r="5" fill="#475569" />
    <circle cx="58" cy="40" r="5" fill="#475569" />
    <circle cx="74" cy="40" r="5" fill="#475569" />
    <rect x="104" y="34" width="160" height="12" rx="6" fill="#334155" fill-opacity="0.8" />
    <rect x="406" y="32" width="76" height="16" rx="8" fill="#4F46E5" />

    <!-- Column 1: Screening -->
    <rect x="34" y="68" width="144" height="236" rx="12" fill="url(#cardGrad)" stroke="#334155" />
    <text x="48" y="92" fill="#94A3B8" font-size="11" font-weight="600" font-family="Inter, sans-serif">SOURCED</text>
    <rect x="142" y="80" width="22" height="16" rx="8" fill="#312E81" />
    <text x="150" y="92" fill="#C7D2FE" font-size="10" font-weight="600" font-family="Inter, sans-serif">12</text>

    <!-- Candidate Card 1A -->
    <rect x="46" y="106" width="120" height="82" rx="10" fill="#1E293B" stroke="#334155" />
    <circle cx="66" cy="126" r="11" fill="#4F46E5" />
    <text x="61" y="130" fill="#FFFFFF" font-size="9" font-weight="700" font-family="Inter, sans-serif">AR</text>
    <rect x="84" y="119" width="68" height="7" rx="3.5" fill="#E2E8F0" />
    <rect x="84" y="131" width="46" height="6" rx="3" fill="#64748B" />
    <rect x="56" y="152" width="44" height="16" rx="8" fill="#312E81" />
    <text x="64" y="163" fill="#C7D2FE" font-size="9" font-weight="600" font-family="Inter, sans-serif">Java 21</text>
    <rect x="106" y="152" width="48" height="16" rx="8" fill="#064E3B" />
    <text x="114" y="163" fill="#6EE7B7" font-size="9" font-weight="600" font-family="Inter, sans-serif">Spring</text>

    <!-- Candidate Card 1B -->
    <rect x="46" y="200" width="120" height="82" rx="10" fill="#1E293B" stroke="#334155" />
    <circle cx="66" cy="220" r="11" fill="#0EA5E9" />
    <text x="60" y="224" fill="#FFFFFF" font-size="9" font-weight="700" font-family="Inter, sans-serif">MK</text>
    <rect x="84" y="213" width="64" height="7" rx="3.5" fill="#E2E8F0" />
    <rect x="84" y="225" width="52" height="6" rx="3" fill="#64748B" />
    <rect x="56" y="246" width="52" height="16" rx="8" fill="#312E81" />
    <text x="65" y="257" fill="#C7D2FE" font-size="9" font-weight="600" font-family="Inter, sans-serif">Vue.js</text>

    <!-- Column 2: Interviewing -->
    <rect x="190" y="68" width="144" height="236" rx="12" fill="url(#cardGrad)" stroke="#4F46E5" stroke-opacity="0.7" />
    <text x="204" y="92" fill="#C7D2FE" font-size="11" font-weight="600" font-family="Inter, sans-serif">INTERVIEW</text>
    <rect x="298" y="80" width="22" height="16" rx="8" fill="#4F46E5" />
    <text x="306" y="92" fill="#FFFFFF" font-size="10" font-weight="600" font-family="Inter, sans-serif">5</text>

    <!-- Candidate Card 2A (Highlighted) -->
    <rect x="202" y="106" width="120" height="98" rx="10" fill="#1E293B" stroke="#6366F1" stroke-width="1.5" />
    <circle cx="222" cy="126" r="11" fill="#10B981" />
    <text x="216" y="130" fill="#FFFFFF" font-size="9" font-weight="700" font-family="Inter, sans-serif">SP</text>
    <rect x="240" y="119" width="66" height="7" rx="3.5" fill="#F8FAFC" />
    <rect x="240" y="131" width="48" height="6" rx="3" fill="#94A3B8" />
    <rect x="212" y="150" width="98" height="6" rx="3" fill="#334155" />
    <rect x="212" y="150" width="82" height="6" rx="3" fill="url(#accentBar)" />
    <text x="212" y="174" fill="#6EE7B7" font-size="9" font-weight="600" font-family="Inter, sans-serif">94% Skill Match</text>
    <text x="212" y="190" fill="#94A3B8" font-size="8.5" font-family="Inter, sans-serif">6 yrs · Backend Eng</text>

    <!-- Candidate Card 2B -->
    <rect x="202" y="216" width="120" height="66" rx="10" fill="#1E293B" stroke="#334155" />
    <circle cx="222" cy="238" r="11" fill="#F59E0B" />
    <text x="216" y="242" fill="#FFFFFF" font-size="9" font-weight="700" font-family="Inter, sans-serif">DL</text>
    <rect x="240" y="231" width="64" height="7" rx="3.5" fill="#E2E8F0" />
    <rect x="240" y="243" width="44" height="6" rx="3" fill="#64748B" />
    <rect x="212" y="262" width="60" height="8" rx="4" fill="#334155" />

    <!-- Column 3: Analytics & Offer -->
    <rect x="346" y="68" width="140" height="114" rx="12" fill="url(#cardGrad)" stroke="#334155" />
    <text x="360" y="92" fill="#94A3B8" font-size="11" font-weight="600" font-family="Inter, sans-serif">PIPELINE VELOCITY</text>
    <rect x="362" y="138" width="14" height="28" rx="4" fill="#312E81" />
    <rect x="384" y="126" width="14" height="40" rx="4" fill="#4338CA" />
    <rect x="406" y="114" width="14" height="52" rx="4" fill="#4F46E5" />
    <rect x="428" y="120" width="14" height="46" rx="4" fill="#6366F1" />
    <rect x="450" y="102" width="14" height="64" rx="4" fill="#10B981" />

    <rect x="346" y="194" width="140" height="110" rx="12" fill="url(#cardGrad)" stroke="#334155" />
    <text x="360" y="218" fill="#94A3B8" font-size="11" font-weight="600" font-family="Inter, sans-serif">OFFER ACCEPTED</text>
    <circle cx="376" cy="252" r="14" fill="#064E3B" stroke="#10B981" stroke-width="1.5" />
    <path d="M370 252L374.5 256.5L383 248" stroke="#34D399" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" />
    <text x="400" y="249" fill="#F8FAFC" font-size="18" font-weight="700" font-family="Inter, sans-serif">92%</text>
    <text x="400" y="265" fill="#94A3B8" font-size="9.5" font-family="Inter, sans-serif">Offer rate</text>
    <rect x="360" y="280" width="112" height="10" rx="5" fill="#1E293B" />
    <rect x="360" y="280" width="96" height="10" rx="5" fill="#10B981" />
  </svg>
</template>

<style scoped>
.hero-illustration {
  width: 100%;
  max-width: 520px;
  height: auto;
  display: block;
}
</style>

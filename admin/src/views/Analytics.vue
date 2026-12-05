<template>
  <div class="analytics-page slide-up">
    <div class="page-header">
      <div>
        <h1>📊 {{ $t('analytics.title') }}</h1>
        <p class="page-desc">{{ $t('analytics.subtitle') }}</p>
      </div>
    </div>

    <!-- Scope Switcher -->
    <div class="scope-bar">
      <button v-for="s in scopes" :key="s.value"
        :class="['scope-btn', { active: scope === s.value }]"
        @click="switchScope(s.value)">
        {{ $t(s.label) }}
      </button>
    </div>

    <!-- Summary Cards -->
    <div class="summary-row" v-if="summary">
      <div class="summary-card pro">
        <div class="summary-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#60a5fa" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
        </div>
        <div class="summary-info">
          <span class="summary-value">{{ summary.pro_total }}</span>
          <span class="summary-label">{{ $t('dashboard.pro_users') }}</span>
        </div>
      </div>
      <div class="summary-card ultra">
        <div class="summary-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#fbbf24" stroke-width="2"><path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/></svg>
        </div>
        <div class="summary-info">
          <span class="summary-value">{{ summary.ultra_total }}</span>
          <span class="summary-label">{{ $t('dashboard.ultra_users') }}</span>
        </div>
      </div>
      <div class="summary-card apps">
        <div class="summary-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#f472b6" stroke-width="2"><path d="M6 2L3 6v14a2 2 0 002 2h14a2 2 0 002-2V6l-3-4z"/><line x1="3" y1="6" x2="21" y2="6"/><path d="M16 10a4 4 0 01-8 0"/></svg>
        </div>
        <div class="summary-info">
          <span class="summary-value">{{ summary.store_apps_total }}</span>
          <span class="summary-label">{{ $t('analytics.market_apps') }}</span>
        </div>
      </div>
      <div class="summary-card modules">
        <div class="summary-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#34d399" stroke-width="2"><path d="M16.5 9.4l-9-5.19"/><path d="M21 16V8a2 2 0 00-1-1.73l-7-4a2 2 0 00-2 0l-7 4A2 2 0 003 8v8a2 2 0 001 1.73l7 4a2 2 0 002 0l7-4A2 2 0 0021 16z"/><polyline points="3.27 6.96 12 12.01 20.73 6.96"/><line x1="12" y1="22.08" x2="12" y2="12"/></svg>
        </div>
        <div class="summary-info">
          <span class="summary-value">{{ summary.store_modules_total }}</span>
          <span class="summary-label">{{ $t('analytics.market_modules') }}</span>
        </div>
      </div>
    </div>

    <div v-if="loading" class="loading-state">
      <div class="spinner"></div>
      <span>{{ $t('analytics.loading_trends') }}</span>
    </div>

    <template v-else>
      <!-- Chart 1: Active Users -->
      <div class="chart-card slide-up" style="animation-delay:100ms">
        <div class="chart-header">
          <div>
            <h3>{{ $t('analytics.active_trends') }}</h3>
            <span class="chart-sub">{{ scopeLabel }} · {{ $t('analytics.unique_users') }}</span>
          </div>
          <div class="chart-legend">
            <span class="legend-dot" style="background:#818cf8"></span> {{ $t('dashboard.active') }}
          </div>
        </div>
        <div class="chart-body">
          <Line :data="activeChartData" :options="chartOpts($t('dashboard.active'))" />
        </div>
      </div>

      <!-- Chart 2: Paid Subscribers -->
      <div class="chart-card slide-up" style="animation-delay:200ms">
        <div class="chart-header">
          <div>
            <h3>{{ $t('analytics.paid_trends') }}</h3>
            <span class="chart-sub">{{ scopeLabel }} · {{ $t('analytics.new_paid') }}</span>
          </div>
          <div class="chart-legend">
            <span class="legend-dot" style="background:#60a5fa"></span> Pro
            <span class="legend-dot" style="background:#fbbf24"></span> Ultra
          </div>
        </div>
        <div class="chart-body">
          <Line :data="paidChartData" :options="chartOpts(t('analytics.paid_trends'))" />
        </div>
      </div>

      <!-- Chart 3: Store Trends -->
      <div class="chart-card slide-up" style="animation-delay:300ms">
        <div class="chart-header">
          <div>
            <h3>{{ $t('analytics.store_trends') }}</h3>
            <span class="chart-sub">{{ scopeLabel }} · {{ $t('analytics.new_content') }}</span>
          </div>
          <div class="chart-legend">
            <span class="legend-dot" style="background:#f472b6"></span> {{ $t('analytics.market_apps') }}
            <span class="legend-dot" style="background:#34d399"></span> {{ $t('analytics.market_modules') }}
          </div>
        </div>
        <div class="chart-body">
          <Line :data="storeChartData" :options="chartOpts(t('analytics.store_trends'))" />
        </div>
      </div>

      <!-- Live Telemetry Section -->
      <div class="live-section slide-up" style="animation-delay:350ms" v-if="liveData">
        <div class="live-header">
          <div>
            <h2>🟢 {{ $t('analytics.live.section_title') }}</h2>
            <p class="page-desc">{{ $t('analytics.live.section_sub') }}</p>
          </div>
          <button class="scope-btn active" @click="loadLive">{{ $t('analytics.live.refresh') }}</button>
        </div>

        <div class="summary-row" v-if="liveData.summary">
          <div class="summary-card online">
            <div class="summary-info">
              <span class="summary-value" style="color:#34d399">{{ liveData.summary.online_now }}</span>
              <span class="summary-label">{{ $t('analytics.live.online_now') }}</span>
            </div>
          </div>
          <div class="summary-card installs">
            <div class="summary-info">
              <span class="summary-value" style="color:#60a5fa">{{ liveData.summary.total_installs }}</span>
              <span class="summary-label">{{ $t('analytics.live.total_installs') }}</span>
            </div>
          </div>
          <div class="summary-card opens">
            <div class="summary-info">
              <span class="summary-value" style="color:#c084fc">{{ liveData.summary.opens_today }}</span>
              <span class="summary-label">{{ $t('analytics.live.opens_today') }}</span>
            </div>
          </div>
          <div class="summary-card uninstalls">
            <div class="summary-info">
              <span class="summary-value" style="color:#f87171">{{ liveData.summary.suspected_uninstalls }}</span>
              <span class="summary-label">{{ $t('analytics.live.uninstalls') }}</span>
            </div>
          </div>
        </div>

        <div class="chart-card">
          <div class="chart-header">
            <div>
              <h3>{{ $t('analytics.live.installs_vs_opens') }}</h3>
            </div>
            <div class="chart-legend">
              <span class="legend-dot" style="background:#34d399"></span> {{ $t('analytics.live.installs_label') }}
              <span class="legend-dot" style="background:#a78bfa"></span> {{ $t('analytics.live.opens_label') }}
            </div>
          </div>
          <div class="chart-body">
            <Line :data="liveChartData" :options="chartOpts(t('analytics.live.installs_vs_opens'))" />
          </div>
        </div>

        <div class="live-grid">
          <div class="chart-card table-card">
            <div class="chart-header"><h3>{{ $t('analytics.live.devices_title') }}</h3></div>
            <div class="table-wrap">
              <table class="live-table">
                <thead>
                  <tr>
                    <th>{{ $t('analytics.live.col_status') }}</th>
                    <th>{{ $t('analytics.live.col_user') }}</th>
                    <th>{{ $t('analytics.live.col_device') }}</th>
                    <th>{{ $t('analytics.live.col_screen') }}</th>
                    <th>{{ $t('analytics.live.col_install') }}</th>
                    <th>{{ $t('analytics.live.col_last_seen') }}</th>
                    <th>{{ $t('analytics.live.col_opens') }}</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="d in liveData.live_devices" :key="d.device_id">
                    <td>
                      <span v-if="d.is_uninstalled" class="badge badge-red">UNINSTALLED</span>
                      <span v-else-if="d.is_online" class="badge badge-green">ONLINE</span>
                      <span v-else class="badge badge-gray">OFFLINE</span>
                    </td>
                    <td>{{ d.user_email }}</td>
                    <td>{{ d.device_model || '-' }} · {{ d.os_version || '-' }}</td>
                    <td>{{ d.current_screen || '-' }} / {{ d.last_action || '-' }}</td>
                    <td>{{ formatTime(d.first_install_at) }}</td>
                    <td>{{ formatTime(d.last_seen_at) }}</td>
                    <td>{{ d.open_count }}</td>
                  </tr>
                  <tr v-if="!liveData.live_devices?.length">
                    <td colspan="7" class="empty-cell">{{ $t('analytics.no_data') }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div class="chart-card events-card">
            <div class="chart-header"><h3>{{ $t('analytics.live.events_title') }}</h3></div>
            <div class="events-list">
              <div v-for="ev in liveData.recent_events" :key="ev.id" class="event-row">
                <div class="event-top">
                  <span class="event-name">{{ ev.event_name }}</span>
                  <span class="event-time">{{ formatTime(ev.created_at) }}</span>
                </div>
                <div class="event-meta">{{ ev.user_email }} · {{ ev.screen_name || '-' }} · v{{ ev.app_version || '?' }}</div>
              </div>
              <div v-if="!liveData.recent_events?.length" class="empty-cell">{{ $t('analytics.no_data') }}</div>
            </div>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { Line } from 'vue-chartjs'
import {
  Chart, CategoryScale, LinearScale, PointElement, LineElement,
  Filler, Tooltip, Legend
} from 'chart.js'
import { analyticsApi } from '../api'

Chart.register(CategoryScale, LinearScale, PointElement, LineElement, Filler, Tooltip, Legend)

const { t } = useI18n()
const scope = ref('daily')
const loading = ref(true)
const trendData = ref({})
const summary = ref(null)
const liveData = ref(null)
let liveTimer = null

const scopes = [
  { value: 'daily', label: 'analytics.scopes.daily' },
  { value: 'monthly', label: 'analytics.scopes.monthly' },
  { value: 'yearly', label: 'analytics.scopes.yearly' },
  { value: 'all', label: 'analytics.scopes.all' },
]

const scopeLabel = computed(() => {
  return t(`analytics.scopes.${scope.value}_label`)
})

async function loadLive() {
  try {
    const res = await analyticsApi.liveTracking(14)
    liveData.value = res.data || null
  } catch (e) {
    console.error('Failed to load live tracking', e)
  }
}

async function loadData() {
  loading.value = true
  try {
    const [res] = await Promise.all([
      analyticsApi.trends(scope.value),
      loadLive(),
    ])
    trendData.value = res.data || {}
    summary.value = res.data?.summary || null
  } catch (e) {
    console.error('Failed to load trends', e)
  } finally {
    loading.value = false
  }
}

function formatTime(iso) {
  if (!iso) return '-'
  return iso.replace('T', ' ').slice(0, 16)
}

function switchScope(s) {
  scope.value = s
  loadData()
}

// ── Chart Data ──

function makeDataset(label, data, color, fill = true) {
  return {
    label,
    data: (data || []).map(d => d.value),
    borderColor: color,
    backgroundColor: fill ? color.replace(')', ',0.08)').replace('rgb', 'rgba') : 'transparent',
    tension: 0.4,
    fill,
    pointRadius: data?.length > 60 ? 0 : 3,
    pointBackgroundColor: color,
    pointHoverRadius: 5,
    borderWidth: 2,
  }
}

const activeChartData = computed(() => ({
  labels: (trendData.value.active || []).map(d => d.label),
  datasets: [
    makeDataset(t('dashboard.active'), trendData.value.active, 'rgb(129,140,248)'),
  ],
}))

const paidChartData = computed(() => ({
  labels: (trendData.value.pro_subscribers || []).map(d => d.label),
  datasets: [
    makeDataset('Pro', trendData.value.pro_subscribers, 'rgb(96,165,250)'),
    makeDataset('Ultra', trendData.value.ultra_subscribers, 'rgb(251,191,36)'),
  ],
}))

const storeChartData = computed(() => ({
  labels: (trendData.value.store_apps || []).map(d => d.label),
  datasets: [
    makeDataset(t('analytics.market_apps'), trendData.value.store_apps, 'rgb(244,114,182)'),
    makeDataset(t('analytics.market_modules'), trendData.value.store_modules, 'rgb(52,211,153)'),
  ],
}))

const liveChartData = computed(() => {
  const series = liveData.value?.daily_series || []
  return {
    labels: series.map(d => d.label),
    datasets: [
      makeDataset(t('analytics.live.installs_label'), series.map(d => ({ value: d.installs })), 'rgb(52,211,153)'),
      makeDataset(t('analytics.live.opens_label'), series.map(d => ({ value: d.opens })), 'rgb(167,139,250)'),
    ],
  }
})

function chartOpts(title) {
  return {
    responsive: true,
    maintainAspectRatio: false,
    interaction: { mode: 'index', intersect: false },
    plugins: {
      legend: { display: false },
      tooltip: {
        backgroundColor: 'rgba(17,17,27,0.95)',
        titleFont: { family: 'Inter', size: 12, weight: '600' },
        bodyFont: { family: 'Inter', size: 12 },
        borderColor: 'rgba(255,255,255,0.08)',
        borderWidth: 1,
        cornerRadius: 10,
        padding: 12,
        displayColors: true,
        boxWidth: 8,
        boxHeight: 8,
        boxPadding: 4,
        usePointStyle: true,
      },
    },
    scales: {
      y: {
        beginAtZero: true,
        grid: { color: 'rgba(255,255,255,0.04)', drawBorder: false },
        ticks: { color: 'rgba(255,255,255,0.3)', font: { family: 'Inter', size: 11 }, padding: 8 },
      },
      x: {
        grid: { display: false },
        ticks: {
          color: 'rgba(255,255,255,0.3)',
          font: { family: 'Inter', size: 11 },
          maxRotation: 45,
          padding: 4,
          autoSkip: true,
          maxTicksLimit: 15,
        },
      },
    },
  }
}

onMounted(() => {
  loadData()
  liveTimer = setInterval(loadLive, 30000)
})
onUnmounted(() => {
  if (liveTimer) clearInterval(liveTimer)
})
</script>

<style scoped>
.analytics-page { max-width: 1100px; }

.page-header { margin-bottom: 24px; display: flex; justify-content: space-between; align-items: flex-end; }
.page-header h1 { font-size: 1.5rem; font-weight: 700; letter-spacing: -0.03em; }
.page-desc { color: var(--text-secondary); font-size: 0.87rem; margin-top: 4px; }

/* ── Scope Bar ── */
.scope-bar {
  display: flex; gap: 6px; margin-bottom: 24px;
  padding: 4px; background: var(--bg-card); border: 1px solid var(--border);
  border-radius: var(--r-md); width: fit-content;
}
.scope-btn {
  padding: 8px 18px; border: none; border-radius: var(--r-sm);
  font-family: var(--font); font-size: 0.82rem; font-weight: 500;
  background: transparent; color: var(--text-secondary); cursor: pointer;
  transition: all var(--t-fast);
}
.scope-btn:hover { color: var(--text-primary); background: rgba(255,255,255,0.04); }
.scope-btn.active {
  background: var(--accent); color: #fff;
  box-shadow: 0 2px 8px rgba(99,102,241,0.3);
}

/* ── Summary ── */
.summary-row {
  display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 24px;
}
.summary-card {
  display: flex; align-items: center; gap: 14px;
  padding: 18px 20px; border-radius: var(--r-md);
  background: var(--bg-card); border: 1px solid var(--border);
  transition: transform var(--t-fast), box-shadow var(--t-fast);
}
.summary-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-md); }
.summary-icon {
  width: 42px; height: 42px; min-width: 42px; border-radius: var(--r-sm);
  display: flex; align-items: center; justify-content: center;
}
.summary-card.pro .summary-icon { background: rgba(96,165,250,0.12); }
.summary-card.ultra .summary-icon { background: rgba(251,191,36,0.12); }
.summary-card.apps .summary-icon { background: rgba(244,114,182,0.12); }
.summary-card.modules .summary-icon { background: rgba(52,211,153,0.12); }
.summary-info { display: flex; flex-direction: column; }
.summary-value { font-size: 1.4rem; font-weight: 700; letter-spacing: -0.03em; }
.summary-label { font-size: 0.75rem; color: var(--text-muted); margin-top: 2px; }

/* ── Chart Cards ── */
.chart-card {
  background: var(--bg-card); border: 1px solid var(--border);
  border-radius: var(--r-lg); margin-bottom: 20px; overflow: hidden;
  transition: box-shadow var(--t-normal);
}
.chart-card:hover { box-shadow: var(--shadow-md); }
.chart-header {
  display: flex; justify-content: space-between; align-items: flex-start;
  padding: 22px 24px 0;
}
.chart-header h3 { font-size: 1.05rem; font-weight: 600; margin-bottom: 2px; }
.chart-sub { font-size: 0.75rem; color: var(--text-muted); }
.chart-legend {
  display: flex; align-items: center; gap: 12px;
  font-size: 0.78rem; color: var(--text-secondary);
}
.legend-dot {
  width: 8px; height: 8px; border-radius: 50%; display: inline-block; margin-right: 4px;
}
.chart-body { height: 260px; padding: 12px 24px 20px; }

/* ── States ── */
.loading-state {
  display: flex; flex-direction: column; align-items: center;
  gap: 12px; padding: 80px 20px; color: var(--text-secondary);
}

@media (max-width: 900px) {
  .summary-row { grid-template-columns: repeat(2, 1fr); }
  .scope-bar { flex-wrap: wrap; }
}
@media (max-width: 600px) {
  .summary-row { grid-template-columns: 1fr; }
}

.live-section { margin-top: 32px; }
.live-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 18px; }
.live-header h2 { font-size: 1.25rem; font-weight: 700; }
.live-grid { display: grid; grid-template-columns: 2fr 1fr; gap: 18px; }
.table-wrap { overflow-x: auto; padding: 14px 20px 20px; }
.live-table { width: 100%; border-collapse: collapse; font-size: 0.8rem; }
.live-table th { text-align: left; padding: 8px 10px; color: var(--text-muted); border-bottom: 1px solid var(--border); font-weight: 600; }
.live-table td { padding: 10px; border-bottom: 1px solid rgba(255,255,255,0.04); color: var(--text-secondary); }
.badge { display: inline-block; padding: 2px 8px; border-radius: 999px; font-size: 0.7rem; font-weight: 700; }
.badge-green { background: rgba(52,211,153,0.16); color: #34d399; }
.badge-gray { background: rgba(148,163,184,0.16); color: #94a3b8; }
.badge-red { background: rgba(248,113,113,0.16); color: #f87171; }
.events-list { padding: 14px 20px 20px; max-height: 380px; overflow-y: auto; display: flex; flex-direction: column; gap: 10px; }
.event-row { padding: 10px 12px; border-radius: var(--r-sm); background: rgba(255,255,255,0.03); border: 1px solid var(--border); }
.event-top { display: flex; justify-content: space-between; font-size: 0.8rem; font-weight: 600; }
.event-name { color: #a78bfa; }
.event-time { color: var(--text-muted); font-size: 0.72rem; }
.event-meta { font-size: 0.74rem; color: var(--text-secondary); margin-top: 4px; }
.empty-cell { text-align: center; padding: 24px; color: var(--text-muted); }
@media (max-width: 900px) {
  .live-grid { grid-template-columns: 1fr; }
}
</style>

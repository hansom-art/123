<template>
  <div class="status-bars">
    <div v-if="!items || !items.length" class="chart-empty">暂无数据</div>
    <div v-else class="bars">
      <div v-for="(item, index) in normalized" :key="index" class="bar-row">
        <div class="bar-label" :title="item.label">{{ item.label }}</div>
        <div class="bar-track">
          <div class="bar-fill" :style="{ width: item.percent + '%', background: item.color }" />
        </div>
        <div class="bar-count num">{{ item.count }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  items: { type: Array, default: () => [] }
})

const COLORS = [
  'var(--chart-a)',
  'var(--chart-b)',
  'var(--chart-c)',
  'var(--app-warning)',
  'var(--app-success)',
  'var(--app-danger)'
]

const normalized = computed(() => {
  const list = props.items || []
  const max = Math.max(1, ...list.map((item) => {
    const num = Number(item.count)
    return Number.isFinite(num) && num > 0 ? num : 0
  }))
  return list.map((item, index) => {
    const count = Number.isFinite(Number(item.count)) && Number(item.count) > 0 ? Number(item.count) : 0
    const raw = (count / max) * 100
    return {
      label: item.label || '—',
      count,
      percent: Math.min(100, Math.max(0, Number.isFinite(raw) ? raw : 0)),
      color: COLORS[index % COLORS.length]
    }
  })
})
</script>

<style scoped>
.status-bars {
  width: 100%;
}

.chart-empty {
  padding: 24px 0;
  text-align: center;
  font-size: 13px;
  color: var(--app-text-3);
}

.bars {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.bar-row {
  display: grid;
  grid-template-columns: minmax(80px, 110px) minmax(0, 1fr) 48px;
  align-items: center;
  gap: 12px;
}

.bar-label {
  font-size: 13px;
  color: var(--app-text-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bar-track {
  height: 12px;
  border-radius: 999px;
  background: var(--chart-track);
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 999px;
  transition: width 0.25s ease;
}

.bar-count {
  font-size: 13px;
  font-weight: 600;
  color: var(--app-text);
  text-align: right;
}
</style>

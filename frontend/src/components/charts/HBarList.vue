<template>
  <div class="hbar-list">
    <div v-if="!items || !items.length" class="chart-empty">暂无数据</div>
    <div v-else class="rows">
      <div v-for="(item, index) in normalized" :key="index" class="row">
        <div class="label-wrap">
          <div class="label" :title="item.label">{{ item.label }}</div>
          <div v-if="item.caption" class="caption num">{{ item.caption }}</div>
        </div>
        <div class="track">
          <div class="fill" :style="{ width: item.percent + '%' }" />
        </div>
        <div class="value num">{{ item.valueText }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  items: { type: Array, default: () => [] },
  suffix: { type: String, default: '' },
  emptyText: { type: String, default: '—' }
})

function toNumber(value) {
  const num = Number(value)
  return Number.isFinite(num) ? num : 0
}

const normalized = computed(() => {
  const list = props.items || []
  const globalMax = Math.max(0, ...list.map((item) => toNumber(item.max)))
  return list.map((item) => {
    const isNull = item.value === null || item.value === undefined || item.value === ''
    const value = isNull ? 0 : toNumber(item.value)
    const max = Math.max(toNumber(item.max) || globalMax || 100, 1)
    const rawPercent = (value / max) * 100
    const percent = Math.min(100, Math.max(0, Number.isFinite(rawPercent) ? rawPercent : 0))
    return {
      label: item.label || '—',
      caption: item.caption || '',
      percent,
      valueText: isNull ? props.emptyText : `${value}${props.suffix}`
    }
  })
})
</script>

<style scoped>
.hbar-list {
  width: 100%;
}

.chart-empty {
  padding: 28px 0;
  text-align: center;
  font-size: 13px;
  color: var(--app-text-3);
}

.rows {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.row {
  display: grid;
  grid-template-columns: minmax(110px, 150px) minmax(0, 1fr) 64px;
  align-items: center;
  gap: 12px;
}

.label-wrap {
  min-width: 0;
}

.label {
  font-size: 13px;
  color: var(--app-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.caption {
  margin-top: 2px;
  font-size: 11px;
  color: var(--app-text-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.track {
  height: 10px;
  border-radius: 999px;
  background: var(--chart-track);
  overflow: hidden;
}

.fill {
  height: 100%;
  border-radius: 999px;
  background: var(--chart-a);
  transition: width 0.25s ease;
}

.value {
  font-size: 13px;
  font-weight: 600;
  color: var(--app-text);
  text-align: right;
  white-space: nowrap;
}
</style>

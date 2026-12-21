<template>
  <div class="donut-wrap">
    <div v-if="!items || !items.length" class="chart-empty">暂无数据</div>
    <template v-else>
      <div class="donut-body">
        <svg class="donut-svg" viewBox="0 0 160 160" role="img" :aria-label="`${totalLabel} ${total}`">
          <circle
            class="donut-track"
            cx="80"
            cy="80"
            :r="radius"
            fill="none"
            stroke-width="18"
          />
          <circle
            v-for="(slice, index) in slices"
            :key="index"
            cx="80"
            cy="80"
            :r="radius"
            fill="none"
            stroke-width="18"
            :stroke-dasharray="`${slice.dash} ${circumference}`"
            :stroke-dashoffset="slice.offset"
            transform="rotate(-90 80 80)"
            :style="{ stroke: slice.color }"
          />
          <text x="80" y="77" text-anchor="middle" class="donut-total">{{ total }}</text>
          <text x="80" y="96" text-anchor="middle" class="donut-total-label">{{ totalLabel }}</text>
        </svg>

        <div class="legend">
          <div v-for="(item, index) in legendItems" :key="index" class="legend-row">
            <span class="legend-dot" :style="{ background: item.color }" />
            <span class="legend-label">{{ item.label }}</span>
            <span class="legend-count num">{{ item.value }}</span>
            <span class="legend-percent num">{{ item.percent }}%</span>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  items: { type: Array, default: () => [] },
  totalLabel: { type: String, default: '总数' }
})

const radius = 56
const circumference = 2 * Math.PI * radius

function toNumber(value) {
  const num = Number(value)
  return Number.isFinite(num) && num > 0 ? num : 0
}

const total = computed(() => (props.items || []).reduce((sum, item) => sum + toNumber(item.value), 0))

const slices = computed(() => {
  let offset = 0
  return (props.items || []).map((item, index) => {
    const value = toNumber(item.value)
    const dash = total.value > 0 ? (value / total.value) * circumference : 0
    // 圆环按顺时针累计偏移
    const slice = {
      dash,
      offset: -offset,
      color: item.color || 'var(--chart-a)'
    }
    offset += dash
    return { ...slice, index }
  }).filter((slice) => slice.dash > 0)
})

const legendItems = computed(() => {
  return (props.items || []).map((item) => {
    const value = toNumber(item.value)
    return {
      label: item.label || '—',
      color: item.color || 'var(--chart-a)',
      value,
      percent: total.value > 0 ? Math.round((value * 100) / total.value) : 0
    }
  })
})
</script>

<style scoped>
.donut-wrap {
  width: 100%;
}

.chart-empty {
  padding: 28px 0;
  text-align: center;
  font-size: 13px;
  color: var(--app-text-3);
}

.donut-body {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.donut-svg {
  width: 160px;
  height: 160px;
  flex-shrink: 0;
}

.donut-track {
  stroke: var(--chart-track);
}

.donut-total {
  font-size: 24px;
  font-weight: 600;
  fill: var(--app-text);
}

.donut-total-label {
  font-size: 11px;
  fill: var(--app-text-3);
}

.legend {
  flex: 1;
  min-width: 140px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.legend-row {
  display: grid;
  grid-template-columns: 10px minmax(0, 1fr) 44px 48px;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.legend-label {
  color: var(--app-text-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.legend-count {
  text-align: right;
  font-weight: 600;
  color: var(--app-text);
}

.legend-percent {
  text-align: right;
  color: var(--app-text-3);
}
</style>

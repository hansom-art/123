<template>
  <div class="stat-card" :class="`tone-${tone}`">
    <div class="stat-head">
      <span class="stat-label">{{ label }}</span>
      <span v-if="$slots.icon" class="stat-icon"><slot name="icon" /></span>
    </div>
    <div class="stat-value num">{{ value }}</div>
    <el-progress
      v-if="progress !== null && progress !== undefined"
      :percentage="progress"
      :stroke-width="8"
      :show-text="false"
      class="stat-progress"
    />
    <div v-if="hint" class="stat-hint">{{ hint }}</div>
    <div v-if="$slots.footer" class="stat-footer"><slot name="footer" /></div>
  </div>
</template>

<script setup>
defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], default: '—' },
  hint: { type: String, default: '' },
  tone: {
    type: String,
    default: 'primary',
    validator: (value) => ['primary', 'success', 'warning', 'danger', 'neutral'].includes(value)
  },
  progress: { type: Number, default: null }
})
</script>

<style scoped>
.stat-card {
  position: relative;
  height: 100%;
  padding: 16px 18px 16px 20px;
  background: var(--app-surface);
  border: 1px solid var(--app-border-light);
  border-radius: var(--app-radius-m);
  box-shadow: var(--app-shadow-1);
  overflow: hidden;
}

.stat-card::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: var(--tone-color, var(--app-primary));
}

.tone-primary {
  --tone-color: var(--app-primary);
}

.tone-success {
  --tone-color: var(--app-success);
}

.tone-warning {
  --tone-color: var(--app-warning);
}

.tone-danger {
  --tone-color: var(--app-danger);
}

.tone-neutral {
  --tone-color: var(--app-text-3);
}

.stat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.stat-label {
  font-size: 13px;
  color: var(--app-text-2);
}

.stat-icon {
  display: inline-flex;
  color: var(--tone-color, var(--app-primary));
  opacity: 0.85;
}

.stat-value {
  margin: 10px 0 8px;
  font-size: 28px;
  font-weight: 600;
  line-height: 1.2;
  color: var(--app-text);
}

.stat-progress {
  margin-bottom: 8px;
}

.stat-hint {
  font-size: 12px;
  line-height: 1.6;
  color: var(--app-text-3);
}

.stat-footer {
  margin-top: 8px;
}
</style>

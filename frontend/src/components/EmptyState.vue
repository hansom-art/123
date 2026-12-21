<template>
  <div class="empty-state">
    <svg class="empty-art" width="120" height="90" viewBox="0 0 120 90" fill="none" aria-hidden="true">
      <rect x="18" y="18" width="68" height="52" rx="8" stroke="currentColor" stroke-width="2" opacity="0.35" />
      <path d="M32 34h40M32 44h28M32 54h34" stroke="currentColor" stroke-width="2" stroke-linecap="round" opacity="0.5" />
      <circle cx="92" cy="62" r="16" fill="var(--app-surface)" stroke="currentColor" stroke-width="2" />
      <path d="m85 62 5 5 9-10" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
    </svg>
    <div class="empty-title">{{ title }}</div>
    <div v-if="description" class="empty-desc">{{ description }}</div>
    <el-button v-if="actionText" type="primary" class="empty-action" @click="$emit('action')">
      {{ actionText }}
    </el-button>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, default: '暂无数据' },
  description: { type: String, default: '' },
  actionText: { type: String, default: '' }
})
defineEmits(['action'])
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 36px 16px;
  text-align: center;
}

.empty-art {
  color: var(--app-primary);
  margin-bottom: 10px;
}

.empty-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--app-text);
}

.empty-desc {
  margin-top: 6px;
  font-size: 13px;
  color: var(--app-text-2);
  max-width: 420px;
}

.empty-action {
  margin-top: 14px;
}
</style>

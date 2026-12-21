<template>
  <div class="filter-bar">
    <slot />
  </div>
</template>

<script setup></script>

<style scoped>
.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.filter-bar :deep(.el-select),
.filter-bar :deep(.el-input) {
  flex-shrink: 0;
}
</style>

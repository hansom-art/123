<template>
  <div class="skeleton-table" role="status" aria-label="表格加载中">
    <div class="sk-head" :style="gridStyle">
      <el-skeleton-item v-for="col in columns" :key="`h-${col}`" variant="text" style="width: 70%" />
    </div>
    <div v-for="row in rows" :key="`r-${row}`" class="sk-row" :style="gridStyle">
      <el-skeleton-item
        v-for="col in columns"
        :key="`c-${row}-${col}`"
        variant="text"
        :style="{ width: col === 1 ? '85%' : '60%' }"
      />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  rows: { type: Number, default: 6 },
  columns: { type: Number, default: 5 }
})

const gridStyle = computed(() => ({
  gridTemplateColumns: `repeat(${props.columns}, minmax(0, 1fr))`
}))
</script>

<style scoped>
.skeleton-table {
  border: 1px solid var(--app-border-light);
  border-radius: var(--app-radius-s);
  overflow: hidden;
}

.sk-head,
.sk-row {
  display: grid;
  gap: 16px;
  align-items: center;
  padding: 0 16px;
}

.sk-head {
  height: 44px;
  background: var(--el-table-header-bg-color, #F7F9FC);
}

.sk-row {
  height: 44px;
  border-top: 1px solid var(--app-border-light);
}
</style>

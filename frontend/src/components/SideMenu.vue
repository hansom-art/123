<template>
  <nav class="side-menu" :class="{ collapsed }" aria-label="主导航">
    <div v-for="group in groups" :key="group.title" class="menu-group">
      <div v-if="!collapsed" class="group-title">{{ group.title }}</div>
      <el-tooltip
        v-for="item in group.items"
        :key="item.path"
        :content="item.label"
        placement="right"
        :disabled="!collapsed"
      >
        <button
          type="button"
          class="menu-item"
          :class="{ active: active === item.path }"
          :aria-label="item.label"
          :aria-current="active === item.path ? 'page' : undefined"
          @click="$emit('select', item.path)"
        >
          <MenuIcon :name="item.icon" />
          <span v-if="!collapsed" class="menu-label">{{ item.label }}</span>
        </button>
      </el-tooltip>
    </div>
  </nav>
</template>

<script setup>
import MenuIcon from '@/components/MenuIcon.vue'

defineProps({
  groups: { type: Array, default: () => [] },
  active: { type: String, default: '' },
  collapsed: { type: Boolean, default: false }
})
defineEmits(['select'])
</script>

<style scoped>
.side-menu {
  flex: 1;
  overflow-y: auto;
  padding: 12px 8px;
}

.menu-group + .menu-group {
  margin-top: 14px;
}

.group-title {
  padding: 4px 10px 6px;
  font-size: 11px;
  letter-spacing: 0.5px;
  color: var(--app-text-3);
  white-space: nowrap;
}

.menu-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  height: 40px;
  padding: 0 10px;
  margin: 2px 0;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--app-text-2);
  font-size: 14px;
  cursor: pointer;
  text-align: left;
  transition: background 0.15s ease, color 0.15s ease;
}

.menu-item:hover {
  background: var(--app-bg);
  color: var(--app-text);
}

.menu-item.active {
  background: var(--app-primary-weak);
  color: var(--app-primary);
  font-weight: 600;
}

.menu-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 8px;
  bottom: 8px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: var(--app-primary);
}

.menu-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.side-menu.collapsed .menu-item {
  justify-content: center;
  padding: 0;
}
</style>

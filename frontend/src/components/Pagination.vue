<script setup lang="ts">
defineProps<{ current: number; total: number; size: number }>();
defineEmits<{ change: [page: number] }>();
</script>
<template>
  <div class="pagination">
    <span>共 {{ total }} 条</span>
    <button
      :disabled="current <= 1"
      @click="$emit('change', current - 1)"
    >
      上一页
    </button>
    <span>{{ current }} / {{ Math.max(1, Math.ceil(total / size)) }}</span>
    <button
      :disabled="current * size >= total"
      @click="$emit('change', current + 1)"
    >
      下一页
    </button>
  </div>
</template>

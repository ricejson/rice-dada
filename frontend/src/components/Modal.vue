<script setup lang="ts">
import { ref, onMounted } from "vue";
const emit = defineEmits<{ close: [] }>();
const dialog = ref<HTMLDialogElement>();
onMounted(() => dialog.value?.showModal());
</script>
<template>
  <dialog
    ref="dialog"
    @cancel.prevent="emit('close')"
    @click="
      (e) => {
        if (e.target === dialog) emit('close');
      }
    "
  >
    <div class="modal-content">
      <button
        class="modal-close icon-button"
        aria-label="关闭弹窗"
        @click="emit('close')"
      >
        ×
      </button>
      <slot />
    </div>
  </dialog>
</template>

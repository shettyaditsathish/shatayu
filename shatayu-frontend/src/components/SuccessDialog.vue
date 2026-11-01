<template>
  <Dialog
    v-model:visible="visibleModel"
    :modal="true"
    :closable="false"
    :draggable="false"
    :style="{ width: '380px' }"
    class="success-dialog"
  >
    <div class="success-dialog-content">
      <i class="pi pi-check-circle success-icon"></i>
      <p class="success-message">{{ message }}</p>
    </div>
    <template #footer>
      <Button label="OK" icon="pi pi-check" class="btn-accent" autofocus @click="onOk" />
    </template>
  </Dialog>
</template>

<script setup>
import { Button, Dialog } from "primevue";

defineProps({
  message: {
    type: String,
    default: "Saved successfully",
  },
});

const emit = defineEmits(["confirm"]);

const visibleModel = defineModel("visible", {
  type: Boolean,
  required: true,
});

const onOk = () => {
  visibleModel.value = false;
  emit("confirm");
};
</script>

<style scoped>
.success-dialog-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  padding: 1rem 0 0.5rem;
  gap: 0.75rem;
}

.success-icon {
  font-size: 2.75rem;
  color: var(--emerald-600);
}

.success-message {
  font-size: 0.95rem;
  color: var(--slate-700);
  margin: 0;
}

.btn-accent {
  background: var(--emerald-600) !important;
  border-color: var(--emerald-600) !important;
  font-weight: 600 !important;
  border-radius: 8px !important;
}

.btn-accent:hover {
  background: var(--emerald-700) !important;
  border-color: var(--emerald-700) !important;
}
</style>

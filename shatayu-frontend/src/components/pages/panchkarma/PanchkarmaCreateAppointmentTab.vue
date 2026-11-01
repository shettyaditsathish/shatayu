<template>
  <div class="create-appointment-tab">
    <p class="tab-hint">
      Create a new Panchkarma appointment for any patient. To edit an existing one, use the
      Schedule or Calendar tab instead.
    </p>

    <PanchkarmaAppointmentForm ref="formRef" @saved="onSaved" />

    <div class="form-actions">
      <Button label="Reset" icon="pi pi-times" text @click="formRef?.resetForm()" />
      <Button
        label="Create Appointment"
        icon="pi pi-check"
        class="btn-accent"
        :loading="saving"
        @click="handleSave"
      />
    </div>

    <!-- Success Dialog -->
    <SuccessDialog v-model:visible="showSuccessDialog" message="Panchkarma appointment created successfully" />
  </div>
</template>

<script setup>
import { ref } from "vue";
import Button from "primevue/button";
import PanchkarmaAppointmentForm from "@/components/pages/saveviews/PanchkarmaAppointmentForm.vue";
import SuccessDialog from "@/components/SuccessDialog.vue";

const formRef = ref(null);
const saving = ref(false);
const showSuccessDialog = ref(false);

const handleSave = async () => {
  saving.value = true;
  try {
    await formRef.value?.submit();
  } finally {
    saving.value = false;
  }
};

const onSaved = () => {
  showSuccessDialog.value = true;
};
</script>

<style scoped>
.create-appointment-tab {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  max-width: 48rem;
}

.tab-hint {
  margin: 0;
  font-size: 0.8rem;
  color: var(--slate-400);
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.5rem;
  padding-top: 0.5rem;
  border-top: 1px solid var(--slate-100);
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

<template>
  <div>
    <Dialog
      :header="panchkarmaData ? 'Edit Panchkarma Treatment' : 'Add Panchkarma Treatment'"
      v-model:visible="visibleModel"
      :style="{ width: '60vw' }"
      :modal="true"
    >
      <PanchkarmaAppointmentForm
        ref="formRef"
        :panchkarmaData="panchkarmaData"
        :patientId="patientId"
        @saved="onSaved"
      />

      <template #footer>
        <Button label="Cancel" icon="pi pi-times" text @click="visibleModel = false" />
        <Button label="Save" icon="pi pi-check" class="btn-accent" :loading="saving" @click="handleSave" />
      </template>
    </Dialog>
  </div>
</template>

<script setup>
import { ref } from "vue";
import { Button, Dialog } from "primevue";
import PanchkarmaAppointmentForm from "@/components/pages/saveviews/PanchkarmaAppointmentForm.vue";

const props = defineProps({
  panchkarmaData: {
    type: Object,
    default: null,
  },
  patientId: {
    type: Number,
    default: null,
  },
});

const emit = defineEmits(["saved"]);

let visibleModel = defineModel("showModal", {
  type: Boolean,
  required: true,
});

const formRef = ref(null);
const saving = ref(false);

const handleSave = async () => {
  saving.value = true;
  try {
    const ok = await formRef.value?.submit();
    if (ok) {
      visibleModel.value = false;
    }
  } finally {
    saving.value = false;
  }
};

// The form already saved successfully by the time this fires; just bubble
// the event up so the page that opened this dialog (Schedule/Calendar tab,
// Patient Details) knows to refresh its list.
const onSaved = () => {
  emit("saved");
};
</script>

<style scoped>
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

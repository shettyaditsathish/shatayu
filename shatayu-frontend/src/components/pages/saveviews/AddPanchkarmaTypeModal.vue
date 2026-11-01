<template>
  <div>
    <Dialog
      :header="panchkarma ? 'Edit Panchkarma Type' : 'Add Panchkarma Type'"
      v-model:visible="visibleModel"
      :style="{ width: '50vw' }"
      :modal="true"
    >
      <div class="p-fluid">
        <div class="row mb-3">
          <div class="col-6">
            <label for="panchkarmaName" class="field-label">Panchkarma Name</label>
            <InputText
              id="panchkarmaName"
              v-model="formData.panchkarmaName"
              class="w-full"
              placeholder="e.g., Basti"
            />
          </div>
          <div class="col-3">
            <label for="cost" class="field-label">Cost</label>
            <InputNumber id="cost" v-model="formData.cost" class="w-full" />
          </div>
          <div class="col-3">
            <label for="noOfDays" class="field-label">No of Days</label>
            <InputNumber id="noOfDays" v-model="formData.noOfDays" class="w-full" :min="1" />
          </div>
        </div>

        <div class="row mb-3">
          <div class="col-12">
            <label for="procd" class="field-label">Procedure</label>
            <Textarea id="procd" v-model="formData.procd" rows="2" class="w-full" fluid />
          </div>
        </div>

        <div class="row mb-3">
          <div class="col-12">
            <label for="diseases" class="field-label">Diseases / Indications</label>
            <Textarea id="diseases" v-model="formData.diseases" rows="2" class="w-full" fluid />
          </div>
        </div>

        <div class="row mb-3">
          <div class="col-12">
            <label for="details" class="field-label">Details</label>
            <Textarea id="details" v-model="formData.details" rows="2" class="w-full" fluid />
          </div>
        </div>
      </div>

      <template #footer>
        <Button label="Cancel" icon="pi pi-times" text @click="visibleModel = false" />
        <Button
          label="Save"
          icon="pi pi-check"
          class="btn-accent"
          :loading="saving"
          @click="submitData"
        />
      </template>
    </Dialog>
  </div>
</template>

<script setup>
import { reactive, ref, watch } from "vue";
import {
  Button,
  Dialog,
  InputNumber,
  InputText,
  Textarea,
} from "primevue";
import apiService from "@/api/apiservice";

const props = defineProps({
  panchkarma: {
    type: Object,
    default: null,
  },
});

const emit = defineEmits(["saved"]);

let visibleModel = defineModel("showModal", {
  type: Boolean,
  required: true,
});

const saving = ref(false);

const formData = reactive({
  panchkarmaId: null,
  panchkarmaName: "",
  cost: 0,
  procd: "",
  diseases: "",
  details: "",
  noOfDays: 1,
});

const resetForm = () => {
  Object.assign(formData, {
    panchkarmaId: null,
    panchkarmaName: "",
    cost: 0,
    procd: "",
    diseases: "",
    details: "",
    noOfDays: 1,
  });
};

watch(
  () => props.panchkarma,
  (newPanchkarma) => {
    if (newPanchkarma) {
      formData.panchkarmaId = newPanchkarma.panchkarmaId ?? null;
      formData.panchkarmaName = newPanchkarma.panchkarmaName ?? "";
      formData.cost = newPanchkarma.cost ?? 0;
      formData.procd = newPanchkarma.procd ?? "";
      formData.diseases = newPanchkarma.diseases ?? "";
      formData.details = newPanchkarma.details ?? "";
      formData.noOfDays = newPanchkarma.noOfDays ?? 1;
    } else {
      resetForm();
    }
  },
  { immediate: true },
);

const submitData = async () => {
  if (!formData.panchkarmaName) {
    alert("Please enter a panchkarma name");
    return;
  }

  saving.value = true;
  try {
    await apiService.panchkarmaType.savePanchkarma({ ...formData });
    visibleModel.value = false;
    emit("saved");
    resetForm();
  } catch (error) {
    console.error("Error saving panchkarma type:", error.message);
    alert("Error saving panchkarma type");
  } finally {
    saving.value = false;
  }
};
</script>

<style scoped>
.field-label {
  display: block;
  margin-bottom: 0.375rem;
  font-size: 0.75rem;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.03em;
  color: var(--slate-500);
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

<template>
  <div class="p-fluid panchkarma-appointment-form">
    <!-- Patient (only shown when the caller hasn't already scoped this to one patient) -->
    <div v-if="!patientId" class="row mb-3">
      <div class="col-12">
        <label for="patientPicker" class="field-label">Patient</label>
        <AutoComplete
          id="patientPicker"
          v-model="selectedPatient"
          :suggestions="patientSuggestions"
          optionLabel="displayName"
          placeholder="Search patient by name..."
          class="w-full"
          fluid
          :loading="searchingPatients"
          @complete="searchPatients"
        />
      </div>
    </div>

    <!-- Panchkarma Type -->
    <div class="row mb-3">
      <div class="col-12">
        <label for="panchkarmaType" class="field-label">Panchkarma Type</label>
        <Select
          id="panchkarmaType"
          v-model="selectedPanchkarmaId"
          :options="panchkarmaTypes"
          optionLabel="panchkarmaName"
          optionValue="panchkarmaId"
          filter
          filterPlaceholder="Search panchkarma..."
          placeholder="Select panchkarma type"
          class="w-full"
          @change="onPanchkarmaTypeChange"
        />
        <p class="field-hint">
          To change a type's cost, procedure or diseases, edit it from the
          <strong>Panchkarma Types</strong> tab — it applies to every patient.
        </p>
      </div>
    </div>

    <!-- Dates -->
    <div class="row mb-3">
      <div class="col-6">
        <label for="startDate" class="field-label">Start Date</label>
        <DatePicker id="startDate" v-model="formData.startDate" dateFormat="dd/mm/yy" class="w-full" />
      </div>
      <div class="col-6">
        <label for="endDate" class="field-label">End Date</label>
        <DatePicker id="endDate" v-model="formData.endDate" dateFormat="dd/mm/yy" class="w-full" />
      </div>
    </div>

    <!-- Times -->
    <div class="row mb-3">
      <div class="col-6">
        <label for="startTime" class="field-label">Start Time</label>
        <DatePicker id="startTime" v-model="formData.startTime" timeOnly hourFormat="12" class="w-full" />
      </div>
      <div class="col-6">
        <label for="endTime" class="field-label">End Time</label>
        <DatePicker id="endTime" v-model="formData.endTime" timeOnly hourFormat="12" class="w-full" />
      </div>
    </div>
    <p class="field-hint time-hint">
      Shown daily on the Calendar tab, every day in this course's date range.
    </p>

    <!-- Results -->
    <div class="row mb-3">
      <div class="col-12">
        <label for="results" class="field-label">Results / Remarks</label>
        <Textarea id="results" v-model="formData.results" rows="2" class="w-full" fluid />
      </div>
    </div>

    <!-- Amount Section -->
    <div class="row mb-3">
      <div class="col-6">
        <label for="amount" class="field-label">Amount</label>
        <div class="d-flex gap-2">
          <InputNumber id="amount" v-model="formData.amount" class="w-full" />
          <Button label="Calculate" severity="secondary" outlined @click="calculateBalance" />
        </div>
      </div>
    </div>
    <div class="row mb-3">
      <div class="col-4">
        <label for="amountPaid" class="field-label">Amount Paid</label>
        <InputNumber id="amountPaid" v-model="formData.amountPaid" class="w-full" />
      </div>
      <div class="col-4">
        <label for="balance" class="field-label">Balance</label>
        <InputNumber id="balance" v-model="formData.balance" class="w-full" :disabled="true" />
      </div>
      <div class="col-4">
        <label for="paidStatus" class="field-label">Paid Status</label>
        <Select
          id="paidStatus"
          v-model="formData.paid"
          :options="paidStatusOptions"
          placeholder="Select Status"
          class="w-full"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, computed, watch, onMounted } from "vue";
import {
  AutoComplete,
  Button,
  DatePicker,
  InputNumber,
  Select,
  Textarea,
} from "primevue";
import apiService from "@/api/apiservice";

const props = defineProps({
  // Pass an existing PatientPanchkarma to edit; omit (null) to create a new one.
  panchkarmaData: {
    type: Object,
    default: null,
  },
  // When the caller already knows the patient (Patient Details page, or
  // editing a course from the Schedule/Calendar tabs), pass it here and the
  // patient picker is hidden. Leave null to let the user search for one
  // (used by the standalone "Create Appointment" tab).
  patientId: {
    type: Number,
    default: null,
  },
});

const emit = defineEmits(["saved"]);

const paidStatusOptions = ["Y", "N"];

const panchkarmaTypes = ref([]);
const selectedPanchkarmaId = ref(null);
const selectedPatient = ref(null);
const patientSuggestions = ref([]);
const searchingPatients = ref(false);

const selectedPanchkarmaInfo = computed(
  () =>
    panchkarmaTypes.value.find(
      (p) => p.panchkarmaId === selectedPanchkarmaId.value,
    ) || null,
);

const loadPanchkarmaTypes = async () => {
  try {
    const resp = await apiService.panchkarmas.getAllPanchkarma();
    panchkarmaTypes.value = resp.data || [];
  } catch (error) {
    console.error("Error loading panchkarma types:", error.message);
  }
};

const searchPatients = async (event) => {
  const query = event.query?.trim();
  if (!query) {
    patientSuggestions.value = [];
    return;
  }
  searchingPatients.value = true;
  try {
    const resp = await apiService.search.searchPatients({ name: query });
    const results = resp.data?.content || [];
    patientSuggestions.value = results.map((p) => ({
      ...p,
      displayName: [p.firstName, p.middleName, p.lastName].filter(Boolean).join(" "),
    }));
  } catch (error) {
    console.error("Error searching patients:", error.message);
    patientSuggestions.value = [];
  } finally {
    searchingPatients.value = false;
  }
};

const defaultTime = (hours, minutes = 0) => {
  const d = new Date();
  d.setHours(hours, minutes, 0, 0);
  return d;
};

const isUnset = (date) => !date || (date.getHours() === 0 && date.getMinutes() === 0);

const formData = reactive({
  patientPanchId: null,
  startDate: new Date(),
  endDate: null,
  startTime: defaultTime(9, 0),
  endTime: defaultTime(9, 45),
  results: "",
  amount: 0,
  amountPaid: 0,
  balance: 0,
  paid: null,
  paymentType: null,
});

const resetForm = () => {
  selectedPanchkarmaId.value = null;
  selectedPatient.value = null;
  patientSuggestions.value = [];
  Object.assign(formData, {
    patientPanchId: null,
    startDate: new Date(),
    endDate: null,
    startTime: defaultTime(9, 0),
    endTime: defaultTime(9, 45),
    results: "",
    amount: 0,
    amountPaid: 0,
    balance: 0,
    paid: null,
    paymentType: null,
  });
};

watch(
  () => props.panchkarmaData,
  (newData) => {
    if (newData) {
      formData.patientPanchId = newData.patientPanchId || null;
      formData.startDate = newData.startDate ? new Date(newData.startDate) : new Date();
      formData.endDate = newData.endDate ? new Date(newData.endDate) : null;

      const startFromData = newData.startDate ? new Date(newData.startDate) : null;
      formData.startTime = !isUnset(startFromData) ? startFromData : defaultTime(9, 0);

      const endFromData = newData.endDate ? new Date(newData.endDate) : null;
      formData.endTime = !isUnset(endFromData)
        ? endFromData
        : new Date(formData.startTime.getTime() + 45 * 60 * 1000);

      formData.results = newData.results || "";
      formData.amount = (newData.amountPaid || 0) + (newData.balance || 0);
      formData.amountPaid = newData.amountPaid || 0;
      formData.balance = newData.balance || 0;
      formData.paid = newData.paid || null;
      formData.paymentType = newData.paymentType || null;
      selectedPanchkarmaId.value = newData.panchkarma?.panchkarmaId || null;
    } else {
      resetForm();
    }
  },
  { immediate: true },
);

// Pre-fill Amount from the type's listed cost the first time a type is picked
// on a brand-new entry — still fully editable afterwards.
const onPanchkarmaTypeChange = () => {
  if (!props.panchkarmaData && !formData.amount && selectedPanchkarmaInfo.value?.cost) {
    formData.amount = selectedPanchkarmaInfo.value.cost;
    calculateBalance();
  }
};

// Merge the chosen time-of-day onto a date, keeping that date's own year/month/day
const combineDateAndTime = (date, time) => {
  if (!date) return null;
  const combined = new Date(date);
  if (time) {
    combined.setHours(time.getHours(), time.getMinutes(), 0, 0);
  }
  return combined;
};

const calculateBalance = () => {
  formData.balance = (formData.amount || 0) - (formData.amountPaid || 0);
};

const resolvedPatientId = computed(() => props.patientId || selectedPatient.value?.patientId || null);

// Exposed so the Dialog wrapper (or the standalone Create Appointment tab)
// can trigger a save from its own footer/button and know whether it worked.
const submit = async () => {
  if (!selectedPanchkarmaId.value) {
    alert("Please select a panchkarma type");
    return false;
  }
  if (!resolvedPatientId.value) {
    alert("Please select a patient");
    return false;
  }

  const payload = {
    patientPanchId: formData.patientPanchId,
    patientId: resolvedPatientId.value,
    panchkarma: {
      panchkarmaId: selectedPanchkarmaId.value,
    },
    startDate: combineDateAndTime(formData.startDate, formData.startTime),
    endDate: combineDateAndTime(formData.endDate, formData.endTime),
    results: formData.results,
    amountPaid: formData.amountPaid,
    paid: formData.paid,
    paymentType: formData.paymentType,
    balance: formData.balance,
  };

  try {
    await apiService.patientPanchkarma.savePatientPanchkarma(payload);
    emit("saved");
    resetForm();
    return true;
  } catch (error) {
    console.error("Error saving panchkarma:", error.message);
    alert("Error saving panchkarma treatment");
    return false;
  }
};

defineExpose({ submit, resetForm });

onMounted(() => {
  loadPanchkarmaTypes();
});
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

.field-hint {
  margin: 0.375rem 0 0;
  font-size: 0.75rem;
  color: var(--slate-400);
}

.time-hint {
  margin: -0.5rem 0 1rem;
}
</style>

<template>
  <Dialog
    header="Calculate Treatment Cost"
    v-model:visible="visibleModel"
    :style="{ width: '26rem' }"
    :modal="true"
  >
    <div class="p-fluid">
      <div class="row mb-3">
        <div class="col-12">
          <label class="field-label">Medicine Cost</label>
          <InputNumber :modelValue="medicineCost" class="w-full" mode="decimal" :minFractionDigits="2" :maxFractionDigits="2" disabled />
        </div>
      </div>
      <div class="row mb-3">
        <div class="col-12">
          <label class="field-label">Fixed Costs</label>
          <InputNumber :modelValue="fixedCost" class="w-full" mode="decimal" :minFractionDigits="2" :maxFractionDigits="2" disabled />
        </div>
      </div>
      <div class="row mb-3">
        <div class="col-12">
          <label class="field-label">Total Calculated Cost</label>
          <InputNumber :modelValue="totalCost" class="w-full" mode="decimal" :minFractionDigits="2" :maxFractionDigits="2" disabled />
        </div>
      </div>
    </div>

    <template #footer>
      <Button label="Cancel" icon="pi pi-times" text @click="visibleModel = false" />
      <Button label="Save Cost" icon="pi pi-check" class="btn-accent" @click="saveCost" />
    </template>
  </Dialog>
</template>

<script setup>
import { ref, computed, watch } from "vue";
import { Button, Dialog, InputNumber } from "primevue";
import apiService from "@/api/apiservice";

const props = defineProps({
  medicineCost: {
    type: Number,
    default: 0,
  },
});

const emit = defineEmits(["save-cost"]);

const visibleModel = defineModel("visible", {
  type: Boolean,
  required: true,
});

const fixedCost = ref(0);

const loadFixedCost = async () => {
  try {
    const resp = await apiService.instance.get("/expense-settings");
    fixedCost.value = resp.data?.fixedCost ?? 0;
  } catch (error) {
    console.error("Error loading fixed cost:", error.message);
  }
};

watch(visibleModel, (visible) => {
  if (visible) {
    loadFixedCost();
  }
});

const totalCost = computed(() => (props.medicineCost || 0) + (fixedCost.value || 0));

const saveCost = () => {
  emit("save-cost", totalCost.value);
  visibleModel.value = false;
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

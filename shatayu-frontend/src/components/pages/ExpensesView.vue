<template>
  <div class="expenses-page">
    <div class="page-card">
      <div class="page-card-header">
        <div>
          <h3>Clinic Expenses</h3>
          <p>Track monthly expenses and the resulting per-patient cost</p>
        </div>
        <div class="header-actions">
          <Button label="Create Entry" icon="pi pi-plus" class="btn-accent" @click="createEntry" :loading="creating" />
          <Button
            label="Delete Entry"
            icon="pi pi-trash"
            severity="danger"
            outlined
            :disabled="selectedExpenses.length === 0"
            @click="deleteSelected"
          />
        </div>
      </div>

      <div v-if="errorMessage" class="msg-area">
        <Message severity="error" :closable="false">{{ errorMessage }}</Message>
      </div>

      <div v-if="loading" class="loading-container">
        <ProgressSpinner style="width: 50px; height: 50px" />
      </div>

      <DataTable v-else :value="expenses" v-model:selection="selectedExpenses" dataKey="expenseId" class="expenses-table">
        <Column selectionMode="multiple" style="width: 3rem" />
        <Column header="Category" style="width: 45%">
          <template #body="slotProps">
            <InputText v-model="slotProps.data.category" class="w-full" placeholder="Category name" />
          </template>
        </Column>
        <Column header="Amount" style="width: 45%">
          <template #body="slotProps">
            <InputNumber v-model="slotProps.data.amount" class="w-full" mode="decimal" :minFractionDigits="2" />
          </template>
        </Column>
      </DataTable>

      <div v-if="!loading && expenses.length === 0" class="msg-area">
        <Message severity="info" :closable="false">No expense entries yet. Click "Create Entry" to add one.</Message>
      </div>

      <div class="summary-section">
        <div class="row mb-3">
          <div class="col-md-4">
            <label class="field-label">Average No. of Patients per Day</label>
            <InputNumber v-model="settings.avgPatientsPerDay" class="w-full" :minFractionDigits="0" />
          </div>
          <div class="col-md-4">
            <label class="field-label">Number of Working Days per Month</label>
            <InputNumber v-model="settings.workingDaysPerMonth" class="w-full" :minFractionDigits="0" />
          </div>
          <div class="col-md-4">
            <label class="field-label">Total (Cost per Patient)</label>
            <InputNumber :modelValue="total" class="w-full" mode="decimal" :minFractionDigits="2" readonly disabled />
          </div>
        </div>

        <Button label="Save" icon="pi pi-check" class="btn-accent" @click="saveAll" :loading="saving" />
      </div>
    </div>

    <SuccessDialog v-model:visible="showSuccess" message="Expenses saved successfully" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from "vue";
import Button from "primevue/button";
import DataTable from "primevue/datatable";
import Column from "primevue/column";
import InputText from "primevue/inputtext";
import InputNumber from "primevue/inputnumber";
import Message from "primevue/message";
import ProgressSpinner from "primevue/progressspinner";
import apiService from "@/api/apiservice";
import SuccessDialog from "@/components/SuccessDialog.vue";

const expenses = ref([]);
const selectedExpenses = ref([]);
const settings = reactive({ avgPatientsPerDay: 0, workingDaysPerMonth: 0 });
const loading = ref(false);
const creating = ref(false);
const saving = ref(false);
const errorMessage = ref("");
const showSuccess = ref(false);

const total = computed(() => {
  const sum = expenses.value.reduce((acc, e) => acc + (Number(e.amount) || 0), 0);
  const denominator = (Number(settings.avgPatientsPerDay) || 0) * (Number(settings.workingDaysPerMonth) || 0);
  return denominator > 0 ? sum / denominator : 0;
});

const loadExpenses = async () => {
  loading.value = true;
  errorMessage.value = "";
  try {
    const [expensesResp, settingsResp] = await Promise.all([
      apiService.instance.get("/expenses"),
      apiService.instance.get("/expense-settings"),
    ]);
    expenses.value = expensesResp.data || [];
    settings.avgPatientsPerDay = settingsResp.data?.avgPatientsPerDay ?? 0;
    settings.workingDaysPerMonth = settingsResp.data?.workingDaysPerMonth ?? 0;
  } catch (error) {
    errorMessage.value = `Error loading expenses: ${error.message}`;
  } finally {
    loading.value = false;
  }
};

const createEntry = async () => {
  creating.value = true;
  errorMessage.value = "";
  try {
    const resp = await apiService.instance.post("/expense", { category: "", amount: 0 });
    expenses.value.push(resp.data);
  } catch (error) {
    errorMessage.value = `Error creating entry: ${error.message}`;
  } finally {
    creating.value = false;
  }
};

const deleteSelected = async () => {
  if (selectedExpenses.value.length === 0) return;
  errorMessage.value = "";
  try {
    await Promise.all(
      selectedExpenses.value.map((e) => apiService.instance.delete(`/expense/${e.expenseId}`))
    );
    const deletedIds = new Set(selectedExpenses.value.map((e) => e.expenseId));
    expenses.value = expenses.value.filter((e) => !deletedIds.has(e.expenseId));
    selectedExpenses.value = [];
  } catch (error) {
    errorMessage.value = `Error deleting entries: ${error.message}`;
  }
};

const saveAll = async () => {
  saving.value = true;
  errorMessage.value = "";
  try {
    await Promise.all([
      apiService.instance.post("/expenses/bulk", expenses.value),
      apiService.instance.post("/expense-settings", { ...settings }),
    ]);
    showSuccess.value = true;
  } catch (error) {
    errorMessage.value = `Error saving: ${error.message}`;
  } finally {
    saving.value = false;
  }
};

onMounted(() => {
  loadExpenses();
});
</script>

<style scoped>
.expenses-page {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.page-card {
  background: white;
  border-radius: var(--radius-2xl);
  border: 1px solid var(--slate-100);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
}

.page-card-header {
  padding: 1.5rem;
  border-bottom: 1px solid var(--slate-100);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.page-card-header h3 {
  font-size: 1.25rem;
  font-weight: 700;
  color: var(--slate-900);
  margin: 0;
}

.page-card-header p {
  font-size: 0.8rem;
  color: var(--slate-400);
  margin: 0.25rem 0 0;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}

.btn-accent {
  background: var(--emerald-600) !important;
  border-color: var(--emerald-600) !important;
  font-weight: 600 !important;
  font-size: 0.8rem !important;
  border-radius: 8px !important;
}

.btn-accent:hover {
  background: var(--emerald-700) !important;
  border-color: var(--emerald-700) !important;
}

.msg-area {
  padding: 0 1.5rem 1rem;
}

.loading-container {
  display: flex;
  justify-content: center;
  padding: 2rem;
}

.expenses-table {
  padding: 0 1.5rem;
}

.summary-section {
  padding: 1.5rem;
  border-top: 1px solid var(--slate-100);
  background: var(--slate-50);
}

.field-label {
  display: block;
  margin-bottom: 0.375rem;
  font-size: 0.75rem;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.03em;
  color: var(--slate-500);
}
</style>

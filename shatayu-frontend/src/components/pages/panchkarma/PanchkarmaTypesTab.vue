<template>
  <div class="types-tab">
    <div class="search-bar">
      <div class="search-input-wrapper">
        <i class="pi pi-search"></i>
        <input
          v-model="searchQuery"
          type="text"
          placeholder="Filter by panchkarma name..."
        />
      </div>
      <Button
        label="Add Panchkarma Type"
        icon="pi pi-plus"
        class="btn-accent"
        @click="openNew"
      />
      <Button
        v-if="selectedPanchkarma"
        label="Delete"
        icon="pi pi-trash"
        severity="danger"
        outlined
        @click="confirmDelete"
      />
    </div>

    <!-- Loading -->
    <div v-if="loading" class="loading-container">
      <ProgressSpinner style="width: 50px; height: 50px" />
    </div>

    <!-- No Results -->
    <div v-else-if="filteredTypes.length === 0" class="msg-area">
      <Message severity="info" :closable="false">
        No panchkarma types found.
      </Message>
    </div>

    <!-- Table -->
    <DataTable
      v-else
      :value="filteredTypes"
      v-model:selection="selectedPanchkarma"
      selectionMode="single"
      dataKey="panchkarmaId"
      :rowHover="true"
      scrollHeight="60vh"
      class="types-table"
      @row-click="onRowClick"
    >
      <Column field="panchkarmaName" header="Name" sortable style="width: 20%">
        <template #body="slotProps">
          <span class="type-name">{{ slotProps.data.panchkarmaName }}</span>
        </template>
      </Column>
      <Column field="cost" header="Cost" sortable style="width: 10%">
        <template #body="slotProps">
          <span class="cell-mono">{{ slotProps.data.cost ?? "-" }}</span>
        </template>
      </Column>
      <Column field="noOfDays" header="Days" sortable style="width: 8%">
        <template #body="slotProps">
          <span class="cell-mono">{{ slotProps.data.noOfDays ?? "-" }}</span>
        </template>
      </Column>
      <Column field="diseases" header="Diseases / Indications" style="width: 25%" />
      <Column field="procd" header="Procedure" style="width: 18%" />
      <Column field="details" header="Details" style="width: 19%" />
    </DataTable>

    <AddPanchkarmaTypeModal
      v-model:showModal="showModal"
      :panchkarma="panchkarmaForEdit"
      @saved="onSaved"
    />

    <Dialog
      v-model:visible="showDeleteConfirm"
      header="Confirm Delete"
      :style="{ width: '25rem' }"
      :modal="true"
    >
      <div class="d-flex align-items-center gap-2 mb-3">
        <i class="pi pi-exclamation-triangle" style="font-size: 1.5rem; color: #d97706" />
        <span>
          Are you sure you want to delete
          <strong>{{ selectedPanchkarma?.panchkarmaName }}</strong>?
        </span>
      </div>
      <template #footer>
        <Button label="No" icon="pi pi-times" text @click="showDeleteConfirm = false" />
        <Button label="Yes" icon="pi pi-check" severity="danger" @click="deletePanchkarma" />
      </template>
    </Dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from "vue";
import Button from "primevue/button";
import DataTable from "primevue/datatable";
import Column from "primevue/column";
import Dialog from "primevue/dialog";
import Message from "primevue/message";
import ProgressSpinner from "primevue/progressspinner";
import apiService from "@/api/apiservice";
import AddPanchkarmaTypeModal from "@/components/pages/saveviews/AddPanchkarmaTypeModal.vue";

const allTypes = ref([]);
const loading = ref(false);
const searchQuery = ref("");
const selectedPanchkarma = ref(null);
const showModal = ref(false);
const panchkarmaForEdit = ref(null);
const showDeleteConfirm = ref(false);

const filteredTypes = computed(() => {
  if (!searchQuery.value.trim()) return allTypes.value;
  const q = searchQuery.value.trim().toLowerCase();
  return allTypes.value.filter((p) =>
    (p.panchkarmaName || "").toLowerCase().includes(q),
  );
});

const loadTypes = async () => {
  loading.value = true;
  try {
    const resp = await apiService.panchkarmas.getAllPanchkarma();
    allTypes.value = resp.data || [];
  } catch (error) {
    console.error("Error loading panchkarma types:", error.message);
  } finally {
    loading.value = false;
  }
};

const openNew = () => {
  panchkarmaForEdit.value = null;
  showModal.value = true;
};

const onRowClick = (event) => {
  panchkarmaForEdit.value = event.data;
  showModal.value = true;
};

const confirmDelete = () => {
  if (!selectedPanchkarma.value) return;
  showDeleteConfirm.value = true;
};

const deletePanchkarma = async () => {
  if (!selectedPanchkarma.value) return;
  try {
    await apiService.panchkarmaType.deletePanchkarma(
      selectedPanchkarma.value.panchkarmaId,
    );
    selectedPanchkarma.value = null;
    showDeleteConfirm.value = false;
    loadTypes();
  } catch (error) {
    console.error("Error deleting panchkarma type:", error.message);
    alert("Error deleting panchkarma type");
  }
};

const onSaved = () => {
  loadTypes();
};

defineExpose({ loadTypes });

onMounted(() => {
  loadTypes();
});
</script>

<style scoped>
.types-tab {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.search-bar {
  display: flex;
  gap: 0.5rem;
  align-items: center;
}

.search-input-wrapper {
  flex: 1;
  position: relative;
}

.search-input-wrapper i {
  position: absolute;
  left: 0.75rem;
  top: 50%;
  transform: translateY(-50%);
  color: var(--slate-400);
  font-size: 0.875rem;
}

.search-input-wrapper input {
  width: 100%;
  padding: 0.5rem 1rem 0.5rem 2.25rem;
  background: var(--slate-50);
  border: 1px solid var(--slate-200);
  border-radius: 8px;
  font-size: 0.85rem;
  color: var(--slate-700);
  outline: none;
  transition: all 0.2s;
}

.search-input-wrapper input:focus {
  border-color: var(--emerald-500);
  background: white;
  box-shadow: 0 0 0 3px rgba(5, 150, 105, 0.1);
}

.search-input-wrapper input::placeholder {
  color: var(--slate-400);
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

.loading-container {
  display: flex;
  justify-content: center;
  padding: 2rem;
}

.msg-area {
  padding: 0.5rem 0;
}

.type-name {
  font-weight: 600;
  color: var(--slate-900);
}

.cell-mono {
  font-family: monospace;
  font-size: 0.8rem;
  color: var(--slate-600);
}

.types-table {
  cursor: pointer;
  font-size: 0.85rem;
}
</style>

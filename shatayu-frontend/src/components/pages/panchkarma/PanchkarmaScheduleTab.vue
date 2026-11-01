<template>
  <div class="schedule-tab">
    <!-- Filter Bar -->
    <div class="filter-bar">
      <div class="filter-field grow">
        <label>Patient</label>
        <div class="search-input-wrapper">
          <i class="pi pi-search"></i>
          <input
            v-model="patientFilter"
            type="text"
            placeholder="Filter by patient name..."
            @keydown.enter="applyFilters"
          />
        </div>
      </div>
      <div class="filter-field">
        <label>Panchkarma</label>
        <Select
          v-model="panchkarmaFilter"
          :options="panchkarmaOptions"
          optionLabel="label"
          optionValue="value"
          placeholder="All Panchkarma"
          class="w-full"
          showClear
        />
      </div>
      <div class="filter-field">
        <label>Start Date</label>
        <Calendar v-model="startDate" dateFormat="dd/mm/yy" showIcon />
      </div>
      <div class="filter-field">
        <label>End Date</label>
        <Calendar v-model="endDate" dateFormat="dd/mm/yy" showIcon />
      </div>
      <div class="filter-actions">
        <Button
          label="Search"
          icon="pi pi-search"
          class="btn-accent"
          :loading="loading"
          @click="applyFilters"
        />
        <Button
          label="Clear"
          icon="pi pi-times"
          severity="secondary"
          outlined
          @click="clearFilters"
        />
      </div>
    </div>

    <!-- View Toggle -->
    <div class="view-toggle-bar">
      <SelectButton
        v-model="activeView"
        :options="viewOptions"
        optionLabel="label"
        optionValue="value"
        :allowEmpty="false"
      />
      <span v-if="!loading && searched" class="result-count">
        {{ activeView === "courses" ? filteredCourses.length : patientGroups.length }}
        {{ activeView === "courses" ? "course(s)" : "patient(s)" }} found
      </span>
      <span v-if="selectedCourse" class="row-actions">
        <Button
          label="Delete"
          icon="pi pi-trash"
          severity="danger"
          outlined
          size="small"
          @click="confirmDelete"
        />
      </span>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="loading-container">
      <ProgressSpinner style="width: 50px; height: 50px" />
    </div>

    <!-- Error -->
    <Message v-else-if="errorMessage" severity="error" :closable="false" class="msg">
      {{ errorMessage }}
    </Message>

    <!-- No Results -->
    <Message
      v-else-if="searched && filteredCourses.length === 0"
      severity="info"
      :closable="false"
      class="msg"
    >
      No panchkarma courses found for the selected filters.
    </Message>

    <!-- Courses Table (default view) -->
    <DataTable
      v-else-if="activeView === 'courses'"
      :value="filteredCourses"
      v-model:selection="selectedCourse"
      selectionMode="single"
      dataKey="patientPanchId"
      :rowHover="true"
      scrollHeight="55vh"
      class="schedule-table"
      @row-click="onCourseRowClick"
    >
      <Column field="panchkarmaName" header="Panchkarma" style="width: 16%">
        <template #body="slotProps">
          <span class="type-name">{{ slotProps.data.panchkarma?.panchkarmaName || "" }}</span>
        </template>
      </Column>
      <Column header="Patient" style="width: 16%">
        <template #body="slotProps">
          {{ patientName(slotProps.data.patient) }}
        </template>
      </Column>
      <Column header="Mobile" style="width: 12%">
        <template #body="slotProps">
          {{ slotProps.data.patient?.mobile1 || "" }}
        </template>
      </Column>
      <Column header="Start Date" style="width: 10%">
        <template #body="slotProps">
          {{ formatDate(slotProps.data.startDate) }}
        </template>
      </Column>
      <Column header="End Date" style="width: 10%">
        <template #body="slotProps">
          {{ formatDate(slotProps.data.endDate) }}
        </template>
      </Column>
      <Column header="Paid" style="width: 8%">
        <template #body="slotProps">
          <span :class="['status-badge', slotProps.data.paid === 'Y' ? 'badge-success' : 'badge-warning']">
            {{ slotProps.data.paid || "N" }}
          </span>
        </template>
      </Column>
      <Column header="Amount Paid" style="width: 11%">
        <template #body="slotProps">
          {{ slotProps.data.amountPaid != null ? formatCurrency(slotProps.data.amountPaid) : "" }}
        </template>
      </Column>
      <Column header="Balance" style="width: 11%">
        <template #body="slotProps">
          {{ slotProps.data.balance != null ? formatCurrency(slotProps.data.balance) : "" }}
        </template>
      </Column>
    </DataTable>

    <!-- Patients Table (aggregated view) -->
    <DataTable
      v-else
      :value="patientGroups"
      :rowHover="true"
      scrollHeight="55vh"
      class="schedule-table"
      style="cursor: pointer"
      @row-click="onPatientRowClick"
    >
      <Column header="Patient" style="width: 20%">
        <template #body="slotProps">
          <span class="type-name">{{ patientName(slotProps.data.patient) }}</span>
        </template>
      </Column>
      <Column header="Mobile" style="width: 13%">
        <template #body="slotProps">
          {{ slotProps.data.patient?.mobile1 || "" }}
        </template>
      </Column>
      <Column header="Panchkarmas" style="width: 27%">
        <template #body="slotProps">
          <span class="pill-list">
            <span v-for="(name, idx) in slotProps.data.panchkarmaNames" :key="idx" class="pill">
              {{ name }}
            </span>
          </span>
        </template>
      </Column>
      <Column header="Courses" style="width: 10%">
        <template #body="slotProps">
          {{ slotProps.data.courses.length }}
        </template>
      </Column>
      <Column header="Earliest Start" style="width: 12%">
        <template #body="slotProps">
          {{ formatDate(slotProps.data.earliestStart) }}
        </template>
      </Column>
      <Column header="Latest End" style="width: 12%">
        <template #body="slotProps">
          {{ formatDate(slotProps.data.latestEnd) }}
        </template>
      </Column>
      <Column header="Paid" style="width: 6%">
        <template #body="slotProps">
          <span
            :class="['status-badge', slotProps.data.allPaid ? 'badge-success' : 'badge-warning']"
          >
            {{ slotProps.data.allPaid ? "Y" : "N" }}
          </span>
        </template>
      </Column>
    </DataTable>

    <!-- Edit Course Modal -->
    <AddPanchkarmaModal
      v-model:showModal="showEditModal"
      :panchkarmaData="courseForEdit"
      :patientId="courseForEdit?.patientId"
      @saved="onCourseSaved"
    />

    <!-- Delete Confirm -->
    <Dialog
      v-model:visible="showDeleteConfirm"
      header="Confirm Delete"
      :style="{ width: '25rem' }"
      :modal="true"
    >
      <div class="d-flex align-items-center gap-2 mb-3">
        <i class="pi pi-exclamation-triangle" style="font-size: 1.5rem; color: #d97706" />
        <span>
          Delete the
          <strong>{{ selectedCourse?.panchkarma?.panchkarmaName }}</strong>
          course for
          <strong>{{ patientName(selectedCourse?.patient) }}</strong>?
        </span>
      </div>
      <template #footer>
        <Button label="No" icon="pi pi-times" text @click="showDeleteConfirm = false" />
        <Button label="Yes" icon="pi pi-check" severity="danger" @click="deleteCourse" />
      </template>
    </Dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from "vue";
import { useRouter } from "vue-router";
import Button from "primevue/button";
import Calendar from "primevue/calendar";
import Select from "primevue/select";
import SelectButton from "primevue/selectbutton";
import DataTable from "primevue/datatable";
import Column from "primevue/column";
import Dialog from "primevue/dialog";
import Message from "primevue/message";
import ProgressSpinner from "primevue/progressspinner";
import apiService from "@/api/apiservice";
import AddPanchkarmaModal from "@/components/pages/saveviews/AddPanchkarmaModal.vue";

const router = useRouter();

const now = new Date();
const startDate = ref(new Date(now.getFullYear(), now.getMonth(), 1));
const endDate = ref(new Date(now.getFullYear(), now.getMonth() + 1, 0));
const patientFilter = ref("");
const panchkarmaFilter = ref(null);
const panchkarmaTypes = ref([]);

const viewOptions = [
  { label: "All Panchkarma Courses", value: "courses" },
  { label: "Patients", value: "patients" },
];
const activeView = ref("courses");

const allCourses = ref([]);
const loading = ref(false);
const searched = ref(false);
const errorMessage = ref("");

const selectedCourse = ref(null);
const showEditModal = ref(false);
const courseForEdit = ref(null);
const showDeleteConfirm = ref(false);

const panchkarmaOptions = computed(() => [
  { label: "All Panchkarma", value: null },
  ...panchkarmaTypes.value.map((p) => ({
    label: p.panchkarmaName,
    value: p.panchkarmaId,
  })),
]);

const patientName = (patient) => {
  if (!patient) return "";
  return [patient.firstName, patient.middleName, patient.lastName]
    .filter(Boolean)
    .join(" ");
};

const formatDate = (dateStr) => {
  if (!dateStr) return "";
  return new Date(dateStr).toLocaleDateString("en-IN");
};

const formatCurrency = (value) => {
  if (value == null) return "";
  return Number(value).toLocaleString("en-IN");
};

const toApiDate = (date) => {
  const d = new Date(date);
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
};

const loadPanchkarmaTypes = async () => {
  try {
    const resp = await apiService.panchkarmas.getAllPanchkarma();
    panchkarmaTypes.value = resp.data || [];
  } catch (error) {
    console.error("Error loading panchkarma types:", error.message);
  }
};

const applyFilters = async () => {
  if (!startDate.value || !endDate.value) {
    errorMessage.value = "Please select both start and end dates";
    return;
  }

  loading.value = true;
  errorMessage.value = "";
  searched.value = true;
  selectedCourse.value = null;

  try {
    const resp = await apiService.panchkarmaByDate.getPanchkarmaByDateRange({
      startDate: toApiDate(startDate.value),
      endDate: toApiDate(endDate.value),
      limit: 1000,
    });
    allCourses.value = resp.data.content || [];
  } catch (error) {
    errorMessage.value = `Error fetching panchkarma schedule: ${error.message}`;
    allCourses.value = [];
  } finally {
    loading.value = false;
  }
};

const clearFilters = () => {
  patientFilter.value = "";
  panchkarmaFilter.value = null;
  startDate.value = new Date(now.getFullYear(), now.getMonth(), 1);
  endDate.value = new Date(now.getFullYear(), now.getMonth() + 1, 0);
  allCourses.value = [];
  searched.value = false;
  errorMessage.value = "";
  selectedCourse.value = null;
};

const filteredCourses = computed(() => {
  let rows = allCourses.value;

  if (panchkarmaFilter.value != null) {
    rows = rows.filter((r) => r.panchkarma?.panchkarmaId === panchkarmaFilter.value);
  }

  if (patientFilter.value.trim()) {
    const q = patientFilter.value.trim().toLowerCase();
    rows = rows.filter((r) => patientName(r.patient).toLowerCase().includes(q));
  }

  return rows;
});

const patientGroups = computed(() => {
  const groups = new Map();

  filteredCourses.value.forEach((course) => {
    const patientId = course.patientId ?? course.patient?.patientId;
    if (!patientId) return;

    if (!groups.has(patientId)) {
      groups.set(patientId, {
        patientId,
        patient: course.patient,
        courses: [],
        panchkarmaNames: [],
        earliestStart: null,
        latestEnd: null,
        allPaid: true,
      });
    }

    const group = groups.get(patientId);
    group.courses.push(course);

    const name = course.panchkarma?.panchkarmaName;
    if (name && !group.panchkarmaNames.includes(name)) {
      group.panchkarmaNames.push(name);
    }

    const start = course.startDate ? new Date(course.startDate) : null;
    const end = course.endDate ? new Date(course.endDate) : null;
    if (start && (!group.earliestStart || start < group.earliestStart)) {
      group.earliestStart = start;
    }
    if (end && (!group.latestEnd || end > group.latestEnd)) {
      group.latestEnd = end;
    }
    if (course.paid !== "Y") {
      group.allPaid = false;
    }
  });

  return Array.from(groups.values()).sort((a, b) =>
    patientName(a.patient).localeCompare(patientName(b.patient)),
  );
});

const onCourseRowClick = (event) => {
  courseForEdit.value = event.data;
  showEditModal.value = true;
};

const onCourseSaved = () => {
  applyFilters();
};

const onPatientRowClick = (event) => {
  const patient = event.data.patient;
  if (!patient) return;
  router.push({
    path: "/patientDetails",
    query: {
      patientId: patient.patientId,
      firstName: patient.firstName,
      middleName: patient.middleName,
      lastName: patient.lastName,
      age: patient.age,
      sex: patient.sex,
      initialDate: patient.initialDate,
      landline: patient.landline,
      knownCases: patient.knownCases,
      history: patient.history,
      address: patient.address,
      mobile1: patient.mobile1,
      mobile2: patient.mobile2,
    },
  });
};

const confirmDelete = () => {
  if (!selectedCourse.value) return;
  showDeleteConfirm.value = true;
};

const deleteCourse = async () => {
  if (!selectedCourse.value) return;
  try {
    await apiService.patientPanchkarma.deletePatientPanchkarma(
      selectedCourse.value.patientPanchId,
    );
    showDeleteConfirm.value = false;
    selectedCourse.value = null;
    applyFilters();
  } catch (error) {
    console.error("Error deleting panchkarma course:", error.message);
    alert("Error deleting panchkarma course");
  }
};

onMounted(() => {
  loadPanchkarmaTypes();
  applyFilters();
});
</script>

<style scoped>
.schedule-tab {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.filter-bar {
  display: flex;
  gap: 1rem;
  align-items: flex-end;
  flex-wrap: wrap;
  padding-bottom: 1rem;
  border-bottom: 1px solid var(--slate-100);
}

.filter-field {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  min-width: 10rem;
}

.filter-field.grow {
  flex: 1;
  min-width: 14rem;
}

.filter-field label {
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--slate-600);
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.filter-actions {
  display: flex;
  gap: 0.5rem;
}

.search-input-wrapper {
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
  height: 2.5rem;
  box-sizing: border-box;
}

.search-input-wrapper input:focus {
  border-color: var(--emerald-500);
  background: white;
  box-shadow: 0 0 0 3px rgba(5, 150, 105, 0.1);
}

.view-toggle-bar {
  display: flex;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
}

.result-count {
  font-size: 0.8rem;
  color: var(--slate-400);
}

.row-actions {
  margin-left: auto;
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

.msg {
  margin: 0;
}

.schedule-table {
  cursor: pointer;
  font-size: 0.85rem;
}

.type-name {
  font-weight: 600;
  color: var(--slate-900);
}

.status-badge {
  display: inline-block;
  padding: 0.2rem 0.625rem;
  border-radius: 999px;
  font-size: 0.7rem;
  font-weight: 600;
}

.badge-success {
  background: var(--emerald-50);
  color: var(--emerald-700);
}

.badge-warning {
  background: #fffbeb;
  color: #d97706;
}

.pill-list {
  display: flex;
  flex-wrap: wrap;
  gap: 0.25rem;
}

.pill {
  display: inline-block;
  padding: 0.15rem 0.5rem;
  border-radius: 999px;
  background: var(--slate-100);
  color: var(--slate-600);
  font-size: 0.7rem;
  font-weight: 500;
}
</style>

<template>
  <div class="charts-page">
    <div class="page-card">
      <div class="page-card-header">
        <div>
          <h3>Charts</h3>
          <p>Treatment &amp; Panchkarma activity by month</p>
        </div>
      </div>

      <!-- Controls -->
      <div class="controls-bar">
        <div class="range-fields">
          <div class="range-field">
            <label>Start Month</label>
            <Select v-model="startMonth" :options="monthOptions" optionLabel="label" optionValue="value" />
          </div>
          <div class="range-field">
            <label>Start Year</label>
            <Select v-model="startYear" :options="yearOptions" />
          </div>
          <div class="range-field">
            <label>End Month</label>
            <Select v-model="endMonth" :options="monthOptions" optionLabel="label" optionValue="value" />
          </div>
          <div class="range-field">
            <label>End Year</label>
            <Select v-model="endYear" :options="yearOptions" />
          </div>
        </div>

        <div class="toggle-fields">
          <div class="range-field">
            <label>Metric</label>
            <SelectButton v-model="metric" :options="metricOptions" optionLabel="label" optionValue="value" :allowEmpty="false" />
          </div>
          <div class="range-field">
            <label>Chart Type</label>
            <SelectButton v-model="chartType" :options="chartTypeOptions" optionLabel="label" optionValue="value" :allowEmpty="false" />
          </div>
        </div>

        <Button
          label="Display Chart"
          icon="pi pi-refresh"
          class="btn-accent"
          @click="fetchData"
          :loading="loading"
          :disabled="!isRangeValid"
        />
      </div>

      <Message v-if="errorMessage" severity="error" :closable="false" class="msg">
        {{ errorMessage }}
      </Message>
      <Message v-if="!loading && !errorMessage && isRangeValid && endBeforeStart" severity="warn" :closable="false" class="msg">
        End month must be on or after the start month.
      </Message>

      <!-- Loading -->
      <div v-if="loading" class="loading-container">
        <ProgressSpinner style="width: 50px; height: 50px" />
      </div>

      <!-- Charts -->
      <div v-else-if="hasData" class="charts-grid">
        <div class="chart-panel">
          <div class="chart-panel-header">
            <span class="series-dot treatment-dot"></span>
            <h4>Treatment Stats</h4>
            <span class="chart-total">{{ metricLabel }}: <strong>{{ formattedTreatmentTotal }}</strong></span>
          </div>
          <div class="chart-canvas-wrap">
            <Bar v-if="chartType === 'bar'" :data="treatmentChartData" :options="chartOptions" />
            <Line v-else :data="treatmentChartData" :options="chartOptions" />
          </div>
        </div>

        <div class="chart-panel">
          <div class="chart-panel-header">
            <span class="series-dot panchkarma-dot"></span>
            <h4>Panchkarma Stats</h4>
            <span class="chart-total">{{ metricLabel }}: <strong>{{ formattedPanchkarmaTotal }}</strong></span>
          </div>
          <div class="chart-canvas-wrap">
            <Bar v-if="chartType === 'bar'" :data="panchkarmaChartData" :options="chartOptions" />
            <Line v-else :data="panchkarmaChartData" :options="chartOptions" />
          </div>
        </div>
      </div>

      <!-- No data -->
      <Message v-else-if="searched && !errorMessage" severity="info" :closable="false" class="msg">
        No treatments or panchkarma found for the selected range.
      </Message>

      <!-- Monthly breakdown table (accessible alternative to the charts) -->
      <div v-if="hasData" class="table-section">
        <Panel header="Monthly Breakdown" toggleable collapsed>
          <DataTable :value="tableRows" class="breakdown-table">
            <Column field="monthLabel" header="Month" />
            <Column field="treatmentCount" header="Treatments (No.)" />
            <Column header="Treatments (Amount)">
              <template #body="slotProps">{{ formatCurrency(slotProps.data.treatmentAmount) }}</template>
            </Column>
            <Column field="panchkarmaCount" header="Panchkarma (No.)" />
            <Column header="Panchkarma (Amount)">
              <template #body="slotProps">{{ formatCurrency(slotProps.data.panchkarmaAmount) }}</template>
            </Column>
          </DataTable>
        </Panel>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from "vue";
import axios from "axios";
import { API_BASE_URL } from "@/api/apiservice";
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  BarElement,
  LineElement,
  PointElement,
  Tooltip,
  Filler,
} from "chart.js";
import { Bar, Line } from "vue-chartjs";
import Select from "primevue/select";
import SelectButton from "primevue/selectbutton";
import Button from "primevue/button";
import Message from "primevue/message";
import ProgressSpinner from "primevue/progressspinner";
import Panel from "primevue/panel";
import DataTable from "primevue/datatable";
import Column from "primevue/column";

ChartJS.register(CategoryScale, LinearScale, BarElement, LineElement, PointElement, Tooltip, Filler);

// Validated against the app's own emerald accent (pass, dataviz palette validator: CVD delta-E 20.1/4.2, normal 21.2).
const TREATMENT_COLOR = "#059669";
const PANCHKARMA_COLOR = "#2a78d6";
const GRID_COLOR = "#e2e8f0";
const TEXT_COLOR = "#64748b";

const MONTH_NAMES = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
const monthOptions = MONTH_NAMES.map((label, idx) => ({ label, value: idx + 1 }));

const currentYear = new Date().getFullYear();
const EARLIEST_YEAR = 2005;
const yearOptions = Array.from({ length: currentYear + 2 - EARLIEST_YEAR }, (_, i) => currentYear + 1 - i);

const metricOptions = [
  { label: "No. of Visits", value: "count" },
  { label: "Amount Collected", value: "amount" },
];
const chartTypeOptions = [
  { label: "Column", value: "bar" },
  { label: "Line", value: "line" },
];

// Default to the trailing 12 months.
const now = new Date();
const elevenMonthsAgo = new Date(now.getFullYear(), now.getMonth() - 11, 1);
const startMonth = ref(elevenMonthsAgo.getMonth() + 1);
const startYear = ref(elevenMonthsAgo.getFullYear());
const endMonth = ref(now.getMonth() + 1);
const endYear = ref(now.getFullYear());

const metric = ref("count");
const chartType = ref("bar");

const loading = ref(false);
const errorMessage = ref("");
const searched = ref(false);

const treatmentMonthly = ref([]);
const panchkarmaMonthly = ref([]);

const isRangeValid = computed(() => startMonth.value && startYear.value && endMonth.value && endYear.value);
const endBeforeStart = computed(() => {
  if (!isRangeValid.value) return false;
  const start = startYear.value * 12 + startMonth.value;
  const end = endYear.value * 12 + endMonth.value;
  return end < start;
});

const metricLabel = computed(() => (metric.value === "count" ? "No. of Visits" : "Amount Collected"));

const toApiDate = (date) => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
};

const formatCurrency = (value) => {
  if (value == null) return "";
  return Number(value).toLocaleString("en-IN");
};

const formatMonthLabel = (ym) => {
  const [year, month] = ym.split("-").map(Number);
  return `${MONTH_NAMES[month - 1]} '${String(year).slice(2)}`;
};

const fetchData = async () => {
  if (!isRangeValid.value || endBeforeStart.value) return;

  const start = new Date(startYear.value, startMonth.value - 1, 1);
  const end = new Date(endYear.value, endMonth.value, 0);

  loading.value = true;
  errorMessage.value = "";
  searched.value = true;

  try {
    const [treatmentResp, panchkarmaResp] = await Promise.all([
      axios.get(`${API_BASE_URL}/treatmentsByDate/monthly`, {
        params: { startDate: toApiDate(start), endDate: toApiDate(end) },
      }),
      axios.get(`${API_BASE_URL}/panchkarmaByDate/monthly`, {
        params: { startDate: toApiDate(start), endDate: toApiDate(end) },
      }),
    ]);

    treatmentMonthly.value = treatmentResp.data || [];
    panchkarmaMonthly.value = panchkarmaResp.data || [];
  } catch (error) {
    errorMessage.value = `Error fetching chart data: ${error.message}`;
    treatmentMonthly.value = [];
    panchkarmaMonthly.value = [];
  } finally {
    loading.value = false;
  }
};

const hasData = computed(() => treatmentMonthly.value.length > 0 || panchkarmaMonthly.value.length > 0);

const monthLabels = computed(() => treatmentMonthly.value.map((row) => formatMonthLabel(row.month)));

const buildChartData = (rows, color) => ({
  labels: rows.map((row) => formatMonthLabel(row.month)),
  datasets: [
    {
      data: rows.map((row) => (metric.value === "count" ? row.count : row.totalAmount)),
      backgroundColor: chartType.value === "bar" ? color : `${color}26`,
      borderColor: color,
      borderRadius: chartType.value === "bar" ? 4 : 0,
      borderWidth: chartType.value === "bar" ? 0 : 2,
      maxBarThickness: 48,
      tension: 0.3,
      pointRadius: 3,
      pointHoverRadius: 5,
      pointHitRadius: 10,
      pointBackgroundColor: color,
      fill: chartType.value === "line",
    },
  ],
});

const treatmentChartData = computed(() => buildChartData(treatmentMonthly.value, TREATMENT_COLOR));
const panchkarmaChartData = computed(() => buildChartData(panchkarmaMonthly.value, PANCHKARMA_COLOR));

const chartOptions = computed(() => ({
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: { display: false },
    tooltip: {
      backgroundColor: "#0f172a",
      padding: 10,
      cornerRadius: 8,
      titleFont: { size: 12 },
      bodyFont: { size: 12, weight: "600" },
      callbacks: {
        label: (ctx) => (metric.value === "count" ? `${ctx.parsed.y} visit(s)` : `Rs. ${formatCurrency(ctx.parsed.y)}`),
      },
    },
  },
  scales: {
    x: {
      grid: { display: false },
      ticks: { color: TEXT_COLOR, font: { size: 11 } },
    },
    y: {
      beginAtZero: true,
      grid: { color: GRID_COLOR },
      ticks: {
        color: TEXT_COLOR,
        font: { size: 11 },
        callback: (value) => (metric.value === "count" ? value : formatCurrency(value)),
      },
    },
  },
}));

const sum = (rows, key) => rows.reduce((total, row) => total + (row[key] || 0), 0);

const formattedTreatmentTotal = computed(() =>
  metric.value === "count"
    ? sum(treatmentMonthly.value, "count")
    : formatCurrency(sum(treatmentMonthly.value, "totalAmount"))
);
const formattedPanchkarmaTotal = computed(() =>
  metric.value === "count"
    ? sum(panchkarmaMonthly.value, "count")
    : formatCurrency(sum(panchkarmaMonthly.value, "totalAmount"))
);

const tableRows = computed(() =>
  monthLabels.value.map((monthLabel, idx) => ({
    monthLabel,
    treatmentCount: treatmentMonthly.value[idx]?.count ?? 0,
    treatmentAmount: treatmentMonthly.value[idx]?.totalAmount ?? 0,
    panchkarmaCount: panchkarmaMonthly.value[idx]?.count ?? 0,
    panchkarmaAmount: panchkarmaMonthly.value[idx]?.totalAmount ?? 0,
  }))
);

fetchData();
</script>

<style scoped>
.charts-page {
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

.controls-bar {
  padding: 1rem 1.5rem;
  display: flex;
  gap: 1.5rem;
  align-items: flex-end;
  flex-wrap: wrap;
  border-bottom: 1px solid var(--slate-100);
}

.range-fields,
.toggle-fields {
  display: flex;
  gap: 1rem;
  flex-wrap: wrap;
}

.range-field {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}

.range-field label {
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--slate-600);
  text-transform: uppercase;
  letter-spacing: 0.05em;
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

.msg {
  margin: 0.75rem 1.5rem;
}

.loading-container {
  display: flex;
  justify-content: center;
  padding: 2rem;
}

.charts-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1.25rem;
  padding: 1.5rem;
}

@media (max-width: 900px) {
  .charts-grid {
    grid-template-columns: 1fr;
  }
}

.chart-panel {
  border: 1px solid var(--slate-100);
  border-radius: var(--radius-lg);
  padding: 1rem;
}

.chart-panel-header {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin-bottom: 0.75rem;
  flex-wrap: wrap;
}

.chart-panel-header h4 {
  font-size: 0.95rem;
  font-weight: 700;
  color: var(--slate-900);
  margin: 0;
}

.chart-total {
  margin-left: auto;
  font-size: 0.8rem;
  color: var(--slate-500);
}

.chart-total strong {
  color: var(--slate-900);
}

.series-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  display: inline-block;
}

.treatment-dot {
  background: #059669;
}

.panchkarma-dot {
  background: #2a78d6;
}

.chart-canvas-wrap {
  height: 320px;
  position: relative;
}

.table-section {
  padding: 0 1.5rem 1.5rem;
}

.breakdown-table {
  font-size: 0.85rem;
}
</style>

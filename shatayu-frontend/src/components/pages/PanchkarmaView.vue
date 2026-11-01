<template>
  <div class="panchkarma-page">
    <!-- Page Header -->
    <div class="page-header-card">
      <div>
        <h3>Panchakarma Center</h3>
        <p>Schedule, track and manage Panchakarma therapy courses</p>
      </div>
    </div>

    <div class="page-card">
      <Tabs v-model:value="activeTab">
        <TabList>
          <Tab value="schedule">
            <i class="pi pi-calendar"></i>
            <span>Schedule</span>
          </Tab>
          <Tab value="calendar">
            <i class="pi pi-calendar-plus"></i>
            <span>Calendar</span>
          </Tab>
          <Tab value="types">
            <i class="pi pi-list"></i>
            <span>Panchkarma Types</span>
          </Tab>
          <Tab value="createAppointment">
            <i class="pi pi-user-plus"></i>
            <span>Create Appointment</span>
          </Tab>
        </TabList>
        <TabPanels>
          <TabPanel value="schedule">
            <PanchkarmaScheduleTab />
          </TabPanel>
          <TabPanel value="calendar">
            <!--
              FullCalendar measures its container's width on mount. PrimeVue keeps
              inactive TabPanel content in the DOM (just hidden), so mounting it
              eagerly would measure a hidden, zero-width container and the grid
              would stay collapsed forever. Mount it only once this tab has
              actually been selected, then leave it mounted so navigation state
              (which week you're on) survives switching tabs.
            -->
            <PanchkarmaCalendarTab v-if="hasVisitedCalendar" />
          </TabPanel>
          <TabPanel value="types">
            <PanchkarmaTypesTab />
          </TabPanel>
          <TabPanel value="createAppointment">
            <PanchkarmaCreateAppointmentTab />
          </TabPanel>
        </TabPanels>
      </Tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from "vue";
import Tabs from "primevue/tabs";
import TabList from "primevue/tablist";
import Tab from "primevue/tab";
import TabPanels from "primevue/tabpanels";
import TabPanel from "primevue/tabpanel";
import PanchkarmaScheduleTab from "@/components/pages/panchkarma/PanchkarmaScheduleTab.vue";
import PanchkarmaCalendarTab from "@/components/pages/panchkarma/PanchkarmaCalendarTab.vue";
import PanchkarmaTypesTab from "@/components/pages/panchkarma/PanchkarmaTypesTab.vue";
import PanchkarmaCreateAppointmentTab from "@/components/pages/panchkarma/PanchkarmaCreateAppointmentTab.vue";

const activeTab = ref("schedule");
const hasVisitedCalendar = ref(false);

watch(activeTab, (value) => {
  if (value === "calendar") hasVisitedCalendar.value = true;
});
</script>

<style scoped>
.panchkarma-page {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.page-header-card {
  background: white;
  padding: 1.5rem;
  border-radius: var(--radius-2xl);
  border: 1px solid var(--slate-100);
  box-shadow: var(--shadow-sm);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.page-header-card h3 {
  font-size: 1.25rem;
  font-weight: 700;
  color: var(--slate-900);
  margin: 0;
}

.page-header-card p {
  font-size: 0.8rem;
  color: var(--slate-400);
  margin: 0.25rem 0 0;
}

.page-card {
  background: white;
  border-radius: var(--radius-2xl);
  border: 1px solid var(--slate-100);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  padding: 0 1.5rem 1.5rem;
}

.page-card :deep(.p-tablist-tab-list) {
  padding: 0 0.25rem;
}
</style>

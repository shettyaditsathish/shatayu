<template>
  <div class="calendar-tab">
    <p class="calendar-hint">
      Click any appointment to edit it — including its time — and the calendar updates automatically.
    </p>
    <FullCalendar ref="calendarRef" :options="calendarOptions" />

    <!-- Edit Course Modal (reused from Schedule tab) -->
    <AddPanchkarmaModal
      v-model:showModal="showEditModal"
      :panchkarmaData="courseForEdit"
      :patientId="courseForEdit?.patientId"
      @saved="onCourseSaved"
    />
  </div>
</template>

<script setup>
import { ref } from "vue";
import FullCalendar from "@fullcalendar/vue3";
import timeGridPlugin from "@fullcalendar/timegrid";
import interactionPlugin from "@fullcalendar/interaction";
import apiService from "@/api/apiservice";
import AddPanchkarmaModal from "@/components/pages/saveviews/AddPanchkarmaModal.vue";

const calendarRef = ref(null);
const showEditModal = ref(false);
const courseForEdit = ref(null);

const DAY_MS = 24 * 60 * 60 * 1000;
const DEFAULT_SLOT_MINUTES = 45;

const patientName = (patient) => {
  if (!patient) return "";
  return [patient.firstName, patient.lastName].filter(Boolean).join(" ");
};

const startOfDay = (date) => {
  const d = new Date(date);
  d.setHours(0, 0, 0, 0);
  return d;
};

const toApiDate = (date) => {
  const d = new Date(date);
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
};

// Builds one calendar block per day a course is active, at that course's
// scheduled time-of-day, clipped to the visible window.
const buildEventsForCourse = (course, visibleStart, visibleEndExclusive) => {
  if (!course.startDate) return [];

  const courseStart = new Date(course.startDate);
  const courseEnd = course.endDate ? new Date(course.endDate) : courseStart;
  const hours = courseStart.getHours();
  const minutes = courseStart.getMinutes();

  // The course's own endDate carries the session's daily END time-of-day in
  // its time component (its date component is the course's last day, used
  // below for rangeEndExclusive). Fall back to a default slot length if that
  // time is unset or doesn't make sense (e.g. legacy data saved at midnight).
  const startMinutesOfDay = hours * 60 + minutes;
  const endMinutesOfDay = courseEnd.getHours() * 60 + courseEnd.getMinutes();
  const durationMinutes =
    endMinutesOfDay > startMinutesOfDay
      ? endMinutesOfDay - startMinutesOfDay
      : DEFAULT_SLOT_MINUTES;

  const rangeStartDay = new Date(
    Math.max(startOfDay(courseStart).getTime(), startOfDay(visibleStart).getTime()),
  );
  const courseEndDayExclusive = startOfDay(courseEnd).getTime() + DAY_MS;
  const rangeEndExclusive = new Date(
    Math.min(courseEndDayExclusive, startOfDay(visibleEndExclusive).getTime()),
  );

  const events = [];
  const label = `${patientName(course.patient)} · ${course.panchkarma?.panchkarmaName || "Panchkarma"}`;
  const paid = course.paid === "Y";

  for (let t = rangeStartDay.getTime(); t < rangeEndExclusive.getTime(); t += DAY_MS) {
    const start = new Date(t);
    start.setHours(hours, minutes, 0, 0);
    const end = new Date(start.getTime() + durationMinutes * 60 * 1000);

    events.push({
      id: `${course.patientPanchId}-${toApiDate(start)}`,
      title: label,
      start,
      end,
      backgroundColor: paid ? "#ecfdf5" : "#fffbeb",
      borderColor: paid ? "#059669" : "#d97706",
      textColor: "#0f172a",
      extendedProps: { course },
    });
  }

  return events;
};

const fetchEvents = async (fetchInfo, successCallback, failureCallback) => {
  try {
    // Look back ~31 days before the visible window too, so a multi-day
    // course that started earlier but is still ongoing still shows up.
    const bufferedStart = new Date(fetchInfo.start.getTime() - 31 * DAY_MS);

    const resp = await apiService.panchkarmaByDate.getPanchkarmaByDateRange({
      startDate: toApiDate(bufferedStart),
      endDate: toApiDate(fetchInfo.end),
      limit: 1000,
    });

    const courses = resp.data.content || [];
    const events = courses.flatMap((course) =>
      buildEventsForCourse(course, fetchInfo.start, fetchInfo.end),
    );
    successCallback(events);
  } catch (error) {
    console.error("Error loading panchkarma calendar events:", error.message);
    failureCallback(error);
  }
};

const handleEventClick = (clickInfo) => {
  courseForEdit.value = clickInfo.event.extendedProps.course;
  showEditModal.value = true;
};

const onCourseSaved = () => {
  calendarRef.value?.getApi().refetchEvents();
};

const calendarOptions = {
  plugins: [timeGridPlugin, interactionPlugin],
  initialView: "timeGridWeek",
  headerToolbar: {
    left: "prev,next today",
    center: "title",
    right: "timeGridWeek,timeGridDay",
  },
  height: "auto",
  allDaySlot: false,
  slotMinTime: "07:00:00",
  slotMaxTime: "21:00:00",
  slotDuration: "00:30:00",
  nowIndicator: true,
  firstDay: 1,
  events: fetchEvents,
  eventClick: handleEventClick,
  eventTimeFormat: {
    hour: "numeric",
    minute: "2-digit",
    meridiem: "short",
  },
};
</script>

<style scoped>
.calendar-tab {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.calendar-hint {
  margin: 0;
  font-size: 0.8rem;
  color: var(--slate-400);
}

.calendar-tab :deep(.fc) {
  font-family: inherit;
  font-size: 0.8rem;
}

.calendar-tab :deep(.fc-button) {
  background: var(--emerald-600);
  border-color: var(--emerald-600);
  text-transform: capitalize;
  box-shadow: none !important;
}

.calendar-tab :deep(.fc-button:hover) {
  background: var(--emerald-700);
  border-color: var(--emerald-700);
}

.calendar-tab :deep(.fc-button-primary:not(:disabled).fc-button-active) {
  background: var(--emerald-800);
  border-color: var(--emerald-800);
}

.calendar-tab :deep(.fc-toolbar-title) {
  font-size: 1.05rem;
  font-weight: 700;
  color: var(--slate-900);
}

.calendar-tab :deep(.fc-event) {
  cursor: pointer;
  border-width: 2px;
  border-radius: 6px;
  padding: 1px 3px;
}

.calendar-tab :deep(.fc-timegrid-event .fc-event-main) {
  font-weight: 600;
}
</style>

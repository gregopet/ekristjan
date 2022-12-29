<script lang="ts" setup>
import {useFetch} from "@vueuse/core";
import {computed} from "vue";
import ActivityDTO = dto.ActivityDTO;
import ActivitySlot = dto.Slot;
import {compareLocalTime, stripSeconds} from "@/dateAndTime";


const props = defineProps< {
  pupilId: number;
}>()
const stripSecs = stripSeconds;

const { isFinished, data } = useFetch("/activities/pupil/" + props.pupilId).get().json<dto.ActivityDTO[]>()

/** Today's activities on top (sorted by date), others alphabetically */
function sortActivities(a: ActivityDTO, b: ActivityDTO): number {
  // this is not very efficient sorting, cache lookups if it proves costly
  const todaysA = todaysSlot(a)
  const todaysB = todaysSlot(b)

  if (todaysA && todaysB) {
    return compareLocalTime(todaysA.start, todaysB.start)
  }
  else if (!todaysA && !todaysB) {
    return a.name.localeCompare(b.name);
  }
  else if (todaysA) {
    return -1;
  } else {
    return 1;
  }
}

const activitiesByName = computed(() => data.value?.sort(sortActivities))

/** Will return any slots from the given activity that take place today */
function todaysSlot(activity: ActivityDTO): ActivitySlot | undefined {
  const today = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'][new Date().getDay()]
  return activity.slots.find( (sl) => sl.day === today);
}

</script>


<template>
  <div v-if="isFinished">
    <h2 v-if="!data || data.length == 0" class="text-xl">Učenec ni vpisan na nobeno interesno dejavnost</h2>
    <div v-else>
      <h2 class="text-xl mb-1">Interesne dejavnosti:</h2>
      <ul>
        <li v-for="activity in activitiesByName">
          {{activity.name}}
          <strong v-if="todaysSlot(activity)">
            {{stripSecs(todaysSlot(activity).start)}}
          </strong>
        </li>
      </ul>

    </div>
  </div>
</template>
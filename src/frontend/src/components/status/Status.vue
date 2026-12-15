<template>
  <Header />

  <h5 class="text-xl pt-5 pl-5">Poklicani učenci</h5>

  <p v-if="!summonedPupils.length" class="p-5 text-gray-500">
    Trenutno ni poklicanih učencev.
  </p>

  <ul v-else class="grid grid-cols-2 sm:grid-cols-3 gap-4 p-5 pb-10">
    <li v-for="pupil in summonedPupils" :key="pupil.summon.id" class="
      flex flex-col items-center justify-center py-4
      rounded-lg bg-azure drop-shadow
      animate-flash-sandy
    ">
      <span class="text-3xl tracking-wider">{{ initials(pupil.pupil) }}</span>
      <span class="text-xl text-my-green">{{ pupil.pupil.fromClass }}</span>
      <span class="text-sm text-gray-500">{{ formatTime(pupil.summon.time) }}</span>
    </li>
  </ul>
</template>

<script lang="ts" setup>
import {computed} from "vue";
import {useNow} from "@vueuse/core";
import {pupils} from "@/data";
import {date2Time, parseDateTime} from "@/dateAndTime";
import {pupilInitials, pupilIsSummonedRecently, pupilWasSentHomeRecently} from "@/pupil";
import Header from '../Header.vue';

const formatTime = date2Time;
const initials = pupilInitials;

/** Type safety cast of pupils that are summoned */
interface SummonedPupil extends dto.DailyDeparture {
  summon: dto.Summon;
}

/** Ticks so that summons and departures disappear once they grow too old, even if the pupil list does not change */
const now = useNow({ interval: 1000 })

/**
 * Pupils waiting to be sent to the door, most recent summon first. Pupils that were just sent home are kept on the
 * board for a few more seconds, looking exactly as they did while waiting - the board gives away neither the fact
 * that they departed nor when.
 */
const summonedPupils = computed(() =>
    (pupils.filter(pupil =>
        pupilIsSummonedRecently(pupil, now.value) || pupilWasSentHomeRecently(pupil, now.value)
    ) as SummonedPupil[])
    .sort((pup1, pup2) => parseDateTime(pup2.summon.time).getTime() - parseDateTime(pup1.summon.time).getTime())
)
</script>

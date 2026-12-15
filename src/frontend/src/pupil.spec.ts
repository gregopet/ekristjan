import { expect, test } from 'vitest'
import { DateTime } from "luxon";
import {
    DEPARTURE_MAX_AGE_SECONDS,
    pupilInitials,
    pupilIsSummonedRecently,
    pupilWasSentHomeRecently,
    SUMMON_MAX_AGE_MINUTES
} from "@/pupil";

const now = DateTime.fromISO("2022-09-10T08:00:00+02:00")
const nowDate = now.toJSDate()

function pupil(givenName: string, familyName: string): dto.Pupil {
    return {
        id: 1,
        name: `${givenName} ${familyName}`,
        givenName,
        familyName,
        fromClass: "1.a",
    }
}

/** Builds a daily departure, summoned the given number of minutes and/or departed the given number of seconds ago */
function departure(summonedMinutesAgo: number | null, departedSecondsAgo: number | null = null): dto.DailyDeparture {
    return {
        pupil: pupil("Janez", "Novak"),
        day: now.toISODate() as unknown as dto.LocalDate,
        leavesAlone: false,
        departurePlan: { time: null, leavesAlone: null, remark: null },
        departure: departedSecondsAgo === null ? null : {
            time: now.minus({ seconds: departedSecondsAgo }).toISO() as unknown as dto.OffsetDateTime,
            entireDay: false,
            remark: null,
        },
        summon: summonedMinutesAgo === null ? null : {
            id: 7,
            teacherName: "Učiteljica",
            time: now.minus({ minutes: summonedMinutesAgo }).toISO() as unknown as dto.OffsetDateTime,
        },
    }
}

test("pupilInitials", () => {
    expect(pupilInitials(pupil("Janez", "Novak"))).toBe("J. N.")
    expect(pupilInitials(pupil("špela", "čuk"))).toBe("Š. Č.")
    expect(pupilInitials(pupil("Ana Marija", "Kos Novak"))).toBe("A. K.")
    expect(pupilInitials(pupil("Janez", ""))).toBe("J.")
})

test("pupilIsSummonedRecently", () => {
    expect(pupilIsSummonedRecently(departure(0), nowDate)).toBe(true)
    expect(pupilIsSummonedRecently(departure(SUMMON_MAX_AGE_MINUTES - 1), nowDate)).toBe(true)

    // stale summons are hidden
    expect(pupilIsSummonedRecently(departure(SUMMON_MAX_AGE_MINUTES), nowDate)).toBe(false)
    expect(pupilIsSummonedRecently(departure(SUMMON_MAX_AGE_MINUTES + 30), nowDate)).toBe(false)

    // pupils that were never summoned or already sent home are not waiting
    expect(pupilIsSummonedRecently(departure(null), nowDate)).toBe(false)
    expect(pupilIsSummonedRecently(departure(2, 5), nowDate)).toBe(false)
})

test("pupilWasSentHomeRecently", () => {
    expect(pupilWasSentHomeRecently(departure(3, 0), nowDate)).toBe(true)
    expect(pupilWasSentHomeRecently(departure(3, DEPARTURE_MAX_AGE_SECONDS - 1), nowDate)).toBe(true)

    // ...but only for those few seconds
    expect(pupilWasSentHomeRecently(departure(3, DEPARTURE_MAX_AGE_SECONDS), nowDate)).toBe(false)
    expect(pupilWasSentHomeRecently(departure(3, DEPARTURE_MAX_AGE_SECONDS + 30), nowDate)).toBe(false)

    // a fresh departure lingers even if the summon it belongs to is already stale
    expect(pupilWasSentHomeRecently(departure(SUMMON_MAX_AGE_MINUTES + 5, 1), nowDate)).toBe(true)

    // pupils still waiting, and those that left without ever being summoned, do not linger
    expect(pupilWasSentHomeRecently(departure(3), nowDate)).toBe(false)
    expect(pupilWasSentHomeRecently(departure(null, 1), nowDate)).toBe(false)
})

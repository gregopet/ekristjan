import {localTimeToday, millisSince} from "@/dateAndTime";

/** Determines whether a pupil had already departed today */
export function pupilDeparted(pupil: dto.DailyDeparture): boolean {
    return !!pupil.departure;
}

/** Determines whether a pupil is currently summoned (summon exists, has not departed yet) */
export function pupilIsSummoned(pupil: dto.DailyDeparture): boolean {
    return !!pupil.summon && !pupilDeparted(pupil);
}

/** Summons older than this many minutes are considered stale and are no longer displayed on the status page */
export const SUMMON_MAX_AGE_MINUTES = 10;

/**
 * Pupils that were sent home linger on display for this many seconds so their card does not vanish the instant the
 * teacher acknowledges the summon.
 */
export const DEPARTURE_MAX_AGE_SECONDS = 10;

/**
 * Determines whether a pupil is summoned and that summon is still fresh enough to be worth showing.
 * @param now The time against which the summon's age is measured
 */
export function pupilIsSummonedRecently(pupil: dto.DailyDeparture, now: Date): boolean {
    if (!pupilIsSummoned(pupil) || !pupil.summon) return false;

    return millisSince(pupil.summon.time, now) < SUMMON_MAX_AGE_MINUTES * 60 * 1000;
}

/**
 * Determines whether a summoned pupil was sent home recently - acknowledging a summon also records a departure, so
 * these are the pupils whose summon was just dealt with.
 * @param now The time against which the departure's age is measured
 */
export function pupilWasSentHomeRecently(pupil: dto.DailyDeparture, now: Date): boolean {
    if (!pupil.summon || !pupil.departure) return false;

    return millisSince(pupil.departure.time, now) < DEPARTURE_MAX_AGE_SECONDS * 1000;
}

/** Abbreviates a pupil's name into initials, e.g. 'J. N.' - used where full names should not be on display */
export function pupilInitials(pupil: dto.Pupil): string {
    return [pupil.givenName, pupil.familyName]
        .map(namePart => Array.from(namePart?.trim() ?? '')[0])
        .filter(initial => !!initial)
        .map(initial => `${initial.toUpperCase()}.`)
        .join(' ')
}

/** Does this pupil leave alone today? */
export function pupilLeavesAlone(pupil: dto.DailyDeparture): boolean {
    return pupil.departurePlan.leavesAlone ?? pupil.leavesAlone;
}

/** Determines whether a pupil needs to depart now (time is late enough, can leave alone, has not departed yet) */
export function pupilNeedsToDepart(pupil: dto.DailyDeparture): boolean {
    return !pupilDeparted(pupil) &&
        pupilLeavesAlone(pupil) &&
        !!pupil.departurePlan.time && localTimeToday(pupil.departurePlan.time) < new Date();
}

/** Request that the pupil come to the door */
export function requestPupilSummon(pupil: dto.Pupil): Request {
    return new Request("/departures/pupils/leave", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(pupil),
        credentials: "include",
    })
}

/** Acknowledge that a pupil was sent to the door following a summon */
export function requestPupilSummonAck(summonId: number): Request {
    return new Request("/departures/pupils/left", {
        method: 'POST',
        body: JSON.stringify({summonId})
    });
}

/** Assert that a pupil was sent to the door to leave alone */
export function requestPupilLeaveAlone(departure: dto.PupilAndTimeCommand): Request {
    return new Request("/departures/pupils/leftAlone", {
        method: 'POST',
        body: JSON.stringify(departure)
    })
}

/** Cancels the pupil's existing departures for today */
export function cancelTodaysDepartures(departure: dto.PupilAndTimeCommand): Request {
    return new Request("/departures/pupils/cancelDeparture", {
        method: 'POST',
        body: JSON.stringify(departure),
    })
}
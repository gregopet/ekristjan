import {DateTime} from "luxon";

export function stripSeconds(time: string | dto.LocalTime | null) {
    if (!time) return '';

    const timeStr = time as string;
    return DateTime.fromSQL(timeStr).toFormat("H.mm")
}

export function date2Time(dateTime: string | dto.OffsetDateTime | null) {
    if (!dateTime) return null;
    const time = DateTime.fromISO(dateTime as string);
    return time.toFormat("H.mm");
}

/** A comparator for local times as they come in from the API */
export function compareLocalTime(time1: string | dto.LocalTime, time2: string | dto.LocalTime): number {
    return (time1 as string).localeCompare(time2 as string)
}

/** Takes the given local time and gets today's date at that local time */
export function localTimeToday(time: string | dto.LocalTime): Date {
    return DateTime.fromSQL(time as string).toJSDate()
}

/** Parses an offset date time as it arrives from the API */
export function parseDateTime(dateTime: string | dto.OffsetDateTime): Date {
    return DateTime.fromISO(dateTime as string).toJSDate()
}

/** How much time has passed between an API date time and [now] */
export function millisSince(dateTime: string | dto.OffsetDateTime, now: Date): number {
    return now.getTime() - parseDateTime(dateTime).getTime()
}

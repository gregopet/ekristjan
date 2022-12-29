package co.petrin.ekristijan.db

import co.petrin.ekristijan.activity.ActivityDTO
import co.petrin.ekristijan.activity.Slot
import co.petrin.ekristijan.db.DepartureQueries.pupilBelongingToSameSchoolAsTeacher
import co.petrin.ekristijan.db.Tables.*
import org.jooq.Condition
import org.jooq.DSLContext
import org.jooq.impl.DSL
import org.jooq.impl.DSL.*
import java.time.DayOfWeek
import co.petrin.ekristijan.db.enums.DayOfWeek as DbDay

object ActivityQueries {
    /**
     * Gets all activities for pupil, checking that they are indeed from the same school as teacher.
     */
    fun getForPupil(pupilId: Int, teacherId: Int, trans: DSLContext): List<ActivityDTO> =
        genericGet(trans, and(
            ACTIVITY.ACTIVITY_ID.`in`(
                select(PUPIL_ACTIVITY.ACTIVITY_ID).from(PUPIL_ACTIVITY).where(
                    PUPIL_ACTIVITY.PUPIL_ID.eq(pupilBelongingToSameSchoolAsTeacher(pupilId, teacherId))
                )
            )
        ))
    /**
     * Gets all activities for a school with their time slots.
     */
    fun getForSchool(schoolId: Int, trans: DSLContext): List<ActivityDTO> =
        genericGet(trans, ACTIVITY.SCHOOL_ID.eq(schoolId))

    /** Saves the given activity IDs for this pupil, while making sure the school IDs match */
    fun saveForPupil(pupilId: Int, activityIds: List<Int>, trans: DSLContext) {
        trans.transaction { c ->
            val t = DSL.using(c)
            t.deleteFrom(PUPIL_ACTIVITY).where(PUPIL_ACTIVITY.PUPIL_ID.eq(pupilId)).execute()
            t.insertInto(PUPIL_ACTIVITY, PUPIL_ACTIVITY.PUPIL_ID, PUPIL_ACTIVITY.ACTIVITY_ID).select(
                select(`val`(pupilId), ACTIVITY.ACTIVITY_ID)
                .from(ACTIVITY)
                .where(
                    ACTIVITY.ACTIVITY_ID.`in`(activityIds),
                    ACTIVITY.SCHOOL_ID.eq(
                        select(PUPIL.SCHOOL_ID).from(PUPIL).where(PUPIL.PUPIL_ID.eq(pupilId)),
                    ))
            ).execute()
        }
    }

    private fun genericGet(trans: DSLContext, condition: Condition) =
        trans
            .select(
                ACTIVITY.ACTIVITY_ID,
                ACTIVITY.NAME,
                multiset(
                    select(ACTIVITY_SLOT.DAY, ACTIVITY_SLOT.START)
                        .from(ACTIVITY_SLOT)
                        .where(ACTIVITY_SLOT.ACTIVITY_ID.eq(ACTIVITY.ACTIVITY_ID))
                ).`as`("slots").convertFrom { res -> res.map { (day, time) -> Slot(day.toJava, time) } }
            )
            .from(ACTIVITY)
            .where(condition)
            .fetch { r ->
                ActivityDTO(
                    r.value1(),
                    r.value2(),
                    r.value3()
                )
            }

    private val DbDay.toJava get() = when(this) {
        DbDay.monday -> DayOfWeek.MONDAY
        DbDay.tuesday -> DayOfWeek.TUESDAY
        DbDay.wednesday -> DayOfWeek.WEDNESDAY
        DbDay.thursday -> DayOfWeek.THURSDAY
        DbDay.friday -> DayOfWeek.FRIDAY
        DbDay.saturday -> DayOfWeek.SATURDAY
        DbDay.sunday -> DayOfWeek.SUNDAY
    }

    private val DayOfWeek.toDb get() = when(this) {
        DayOfWeek.MONDAY -> DbDay.monday
        DayOfWeek.TUESDAY -> DbDay.tuesday
        DayOfWeek.WEDNESDAY -> DbDay.wednesday
        DayOfWeek.THURSDAY -> DbDay.thursday
        DayOfWeek.FRIDAY -> DbDay.friday
        DayOfWeek.SATURDAY -> DbDay.saturday
        DayOfWeek.SUNDAY -> DbDay.sunday
    }
}
package co.petrin.ekristijan.backoffice

import co.petrin.ekristijan.BackofficeVerticle
import co.petrin.ekristijan.db.ActivityQueries
import co.petrin.ekristijan.db.BackofficeQueries
import co.petrin.ekristijan.db.tables.records.PupilRecord
import co.petrin.ekristijan.security.schoolId
import io.vertx.ext.web.RoutingContext
import org.jooq.DSLContext

/**
 * Saves a pupil. If pupil's ID is 0, the pupil will be inserted.
 * @return 404 if the pupil could not be found
 */
fun BackofficeVerticle.updatePupilHandler(ctx: RoutingContext) {
    val cmd = ctx.body().asJsonObject().mapTo(SavePupilCommand::class.java)
    if (cmd.pupil.id > 0) {
        updatePupil(cmd, ctx, jooq)
    } else {
        insertPupil(cmd, ctx, jooq)
    }
}

private fun updatePupil(cmd: SavePupilCommand, ctx: RoutingContext, jooq: DSLContext) {
    val pupilRecord = BackofficeQueries.getPupil(cmd.pupil.id, ctx.schoolId, jooq)
    if (pupilRecord == null) {
        ctx.response().setStatusCode(404).end()
    } else {
        with(pupilRecord) {
            updateFromDTO(cmd.pupil)
            update()
        }
        ActivityQueries.saveForPupil(cmd.pupil.id, cmd.activityIds, jooq)
        ctx.end()
    }
}

private fun insertPupil(cmd: SavePupilCommand, ctx: RoutingContext, jooq: DSLContext) {
    with(PupilRecord()) {
        schoolId = ctx.schoolId
        updateFromDTO(cmd.pupil)
        attach(jooq.configuration())
        insert()
        ActivityQueries.saveForPupil(pupilId, cmd.activityIds, jooq)
        ctx.end(pupilId.toString())
    }
}

private fun PupilRecord.updateFromDTO(pupil: PupilDTO) {
    givenName = pupil.givenName
    familyName = pupil.familyName
    clazz = pupil.clazz
    leavesAlone = pupil.leavesAlone
    leaveMon = pupil.departure.monday
    leaveTue = pupil.departure.tuesday
    leaveWed = pupil.departure.wednesday
    leaveThu = pupil.departure.thursday
    leaveFri = pupil.departure.friday
}
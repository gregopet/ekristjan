package co.petrin.ekristijan.activity

import co.petrin.ekristijan.ActivityVerticle
import co.petrin.ekristijan.db.ActivityQueries
import co.petrin.ekristijan.security.schoolId
import io.vertx.ext.web.RoutingContext

/**
 * Lists all the school's activities along with their weekly timeslots.
 */
fun ActivityVerticle.list(ctx: RoutingContext) {
    ActivityQueries.getForSchool(ctx.schoolId, jooq).let {
        ctx.json(it)
    }
}
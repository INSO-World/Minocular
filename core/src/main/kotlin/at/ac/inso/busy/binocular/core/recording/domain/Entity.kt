package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * The base class of the class of every kind of entity: ADR 0008, decision 7. The class computes the iid from the
 * Project and the key, so no caller passes an iid. Two objects of one class are equal when every property of the
 * constructor is equal; two objects of one entity have one iid, also when they hold the values of two points in time.
 */
abstract class Entity<K : EntityKey> {
    /** The Project that the entity belongs to: invariant 7 of `project.md`. */
    abstract val project: ProjectId

    abstract val key: K

    /**
     * The iid of the entity, computed once from the Project, the kind and the parts of the key. Lazy, because the
     * constructor of the subclass sets `project` and `key` only after the constructor of `Entity` has run.
     */
    val iid: Iid by lazy(LazyThreadSafetyMode.PUBLICATION) { Iid.of(project, key.kind.name, key.canonicalParts) }

    /** Rejects a point in time that is not truncated to milliseconds: rule 6 of `core/README.md`. */
    protected fun requireMillis(vararg points: Instant?) =
        require(points.all { it == it?.truncatedTo(ChronoUnit.MILLIS) }) { "a point in time is truncated to milliseconds" }
}

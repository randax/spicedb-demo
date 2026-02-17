package com.gitty.api.spicedb.service;

import com.gitty.api.spicedb.model.SpiceDBRelationship;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Supplier;

@Service
public class ConsistencyHelper {

    private static final Logger log = LoggerFactory.getLogger(ConsistencyHelper.class);

    private final RelationshipWriter relationshipWriter;

    public ConsistencyHelper(RelationshipWriter relationshipWriter) {
        this.relationshipWriter = relationshipWriter;
    }

    /**
     * Create a resource with SpiceDB-first consistency.
     * Writes relationships to SpiceDB first, then persists to PostgreSQL.
     * On PostgreSQL failure, compensates by deleting the SpiceDB relationships.
     *
     * @param relationshipsSupplier supplier for the relationships to write
     * @param postgresWrite         supplier for the PostgreSQL write operation
     * @param <T>                   the type of the created entity
     * @return the created entity
     */
    public <T> T createWithRelationships(Supplier<List<SpiceDBRelationship>> relationshipsSupplier,
                                         Supplier<T> postgresWrite) {
        List<SpiceDBRelationship> relationships = relationshipsSupplier.get();

        log.debug("SPICEDB_WRITE: Writing {} relationships before PostgreSQL insert", relationships.size());
        relationshipWriter.write(relationships);

        try {
            log.debug("POSTGRES_WRITE: Executing PostgreSQL insert");
            T result = postgresWrite.get();
            log.debug("POSTGRES_WRITE: PostgreSQL insert completed successfully");
            return result;
        } catch (Exception e) {
            log.error("COMPENSATE: PostgreSQL insert failed, rolling back SpiceDB relationships: {}", e.getMessage());
            try {
                relationshipWriter.delete(relationships);
                log.debug("COMPENSATE: SpiceDB relationships rolled back successfully");
            } catch (Exception compensateEx) {
                log.error("COMPENSATE: Failed to rollback SpiceDB relationships! Manual cleanup required: {}",
                        compensateEx.getMessage(), compensateEx);
            }
            throw e;
        }
    }

    /**
     * Update a resource with SpiceDB-first consistency.
     * Writes/deletes relationships in SpiceDB first, then executes the PostgreSQL update.
     * On PostgreSQL failure, compensates by reverting the SpiceDB changes.
     *
     * @param postgresUpdate         supplier for the PostgreSQL update operation
     * @param newRelationships       new relationships to write (may be empty)
     * @param removedRelationships   relationships to remove (may be empty)
     * @param <T>                    the type of the updated entity
     * @return the updated entity
     */
    public <T> T updateWithRelationships(Supplier<T> postgresUpdate,
                                         List<SpiceDBRelationship> newRelationships,
                                         List<SpiceDBRelationship> removedRelationships) {
        if (!newRelationships.isEmpty()) {
            log.debug("SPICEDB_WRITE: Writing {} new relationships before PostgreSQL update", newRelationships.size());
            relationshipWriter.write(newRelationships);
        }
        if (!removedRelationships.isEmpty()) {
            log.debug("SPICEDB_DELETE: Deleting {} relationships before PostgreSQL update", removedRelationships.size());
            relationshipWriter.delete(removedRelationships);
        }

        try {
            log.debug("POSTGRES_WRITE: Executing PostgreSQL update");
            T result = postgresUpdate.get();
            log.debug("POSTGRES_WRITE: PostgreSQL update completed successfully");
            return result;
        } catch (Exception e) {
            log.error("COMPENSATE: PostgreSQL update failed, rolling back SpiceDB relationships: {}", e.getMessage());
            try {
                if (!newRelationships.isEmpty()) {
                    relationshipWriter.delete(newRelationships);
                }
                if (!removedRelationships.isEmpty()) {
                    relationshipWriter.write(removedRelationships);
                }
                log.debug("COMPENSATE: SpiceDB relationships rolled back successfully");
            } catch (Exception compensateEx) {
                log.error("COMPENSATE: Failed to rollback SpiceDB relationships! Manual cleanup required: {}",
                        compensateEx.getMessage(), compensateEx);
            }
            throw e;
        }
    }

    /**
     * Delete a resource with SpiceDB-first consistency.
     * Deletes relationships from SpiceDB first, then executes the PostgreSQL delete.
     * On PostgreSQL failure, compensates by re-writing the deleted SpiceDB relationships.
     *
     * @param postgresDelete       the PostgreSQL delete operation
     * @param relationships        relationships to remove from SpiceDB
     */
    public void deleteWithRelationships(Runnable postgresDelete,
                                        List<SpiceDBRelationship> relationships) {
        if (!relationships.isEmpty()) {
            log.debug("SPICEDB_DELETE: Deleting {} relationships before PostgreSQL delete", relationships.size());
            relationshipWriter.delete(relationships);
        }

        try {
            log.debug("POSTGRES_DELETE: Executing PostgreSQL delete");
            postgresDelete.run();
            log.debug("POSTGRES_DELETE: PostgreSQL delete completed successfully");
        } catch (Exception e) {
            log.error("COMPENSATE: PostgreSQL delete failed, rolling back SpiceDB relationships: {}", e.getMessage());
            try {
                if (!relationships.isEmpty()) {
                    relationshipWriter.write(relationships);
                }
                log.debug("COMPENSATE: SpiceDB relationships rolled back successfully");
            } catch (Exception compensateEx) {
                log.error("COMPENSATE: Failed to rollback SpiceDB relationships! Manual cleanup required: {}",
                        compensateEx.getMessage(), compensateEx);
            }
            throw e;
        }
    }
}

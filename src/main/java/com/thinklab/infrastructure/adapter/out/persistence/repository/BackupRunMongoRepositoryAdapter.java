package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.reactivestreams.client.MongoCollection;
import com.thinklab.domain.model.BackupRun;
import com.thinklab.domain.model.BackupRun.RunKind;
import com.thinklab.domain.repository.BackupRunRepository;
import com.thinklab.infrastructure.adapter.out.persistence.entity.BackupRunDocument;
import com.thinklab.infrastructure.adapter.out.persistence.entity.BackupRunDocument.BackupRunPersistenceMapper;
import com.thinklab.kit.data.MongoFailures;
import com.thinklab.kit.data.ServiceDatabase;
import jakarta.inject.Singleton;
import org.bson.conversions.Bson;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * MongoDB Reactive Repository Adapter for the BackupRun aggregate, raw reactive-streams driver. Runs are only ever inserted. The unique
 * {@code (organisationId, policyId, kind, startedAt)} index is what makes a repeated report the same run: the loser of an insert reads the
 * stored one (ADR-030).
 */
@Singleton
public class BackupRunMongoRepositoryAdapter implements BackupRunRepository {

    static final String COLLECTION_NAME = "backup_runs";
    private static final String FIELD_ID = "_id";
    private static final String FIELD_ORGANISATION = "organisationId";

    private final ServiceDatabase database;

    public BackupRunMongoRepositoryAdapter(ServiceDatabase database) {
        this.database = database;
    }

    private MongoCollection<BackupRunDocument> getCollection() {
        return database.collection(COLLECTION_NAME, BackupRunDocument.class);
    }

    @Override
    public Mono<Stored> create(BackupRun run) {
        return Mono.from(getCollection().insertOne(BackupRunPersistenceMapper.toDocument(run)))
                .map(result -> new Stored(run, true))
                .onErrorResume(MongoFailures::isDuplicateKey, error -> findByNaturalKey(run.getOrganisationId(), run.getPolicyId(), run.getKind(), run.getStartedAt()).map(existing -> new Stored(existing, false)));
    }

    @Override
    public Mono<BackupRun> findByNaturalKey(UUID organisationId, UUID policyId, RunKind kind, Instant startedAt) {
        return Mono.from(getCollection().find(Filters.and(Filters.eq(FIELD_ORGANISATION, organisationId), Filters.eq("policyId", policyId),
                        Filters.eq("kind", kind.name()), Filters.eq("startedAt", startedAt))).first())
                .map(BackupRunPersistenceMapper::toDomain);
    }

    @Override
    public Mono<BackupRun> findById(UUID id, UUID organisationId) {
        return Mono.from(getCollection().find(Filters.and(Filters.eq(FIELD_ID, id), Filters.eq(FIELD_ORGANISATION, organisationId))).first())
                .map(BackupRunPersistenceMapper::toDomain);
    }

    @Override
    public Flux<BackupRun> findAll(UUID organisationId, Filter filter, int limit) {
        List<Bson> conditions = new ArrayList<>();
        conditions.add(Filters.eq(FIELD_ORGANISATION, organisationId));
        if (filter.policyId() != null) {
            conditions.add(Filters.eq("policyId", filter.policyId()));
        }
        if (filter.kind() != null) {
            conditions.add(Filters.eq("kind", filter.kind().name()));
        }
        if (filter.outcome() != null) {
            conditions.add(Filters.eq("outcome", filter.outcome().name()));
        }
        return Flux.from(getCollection().find(Filters.and(conditions)).sort(Sorts.descending("startedAt")).limit(limit)).map(BackupRunPersistenceMapper::toDomain);
    }
}

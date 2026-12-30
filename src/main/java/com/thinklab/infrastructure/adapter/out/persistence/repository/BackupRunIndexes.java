package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.model.IndexModel;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.thinklab.kit.data.DeclaredIndexes;
import jakarta.inject.Singleton;

import java.util.List;

/**
 * The indexes of the collection, which the kit creates at startup (kit ADR-012). The same run sent twice is one run, and the newest ones of
 * a policy are what the list asks for.
 */
@Singleton
public class BackupRunIndexes implements DeclaredIndexes {

    @Override
    public String collection() {
        return BackupRunMongoRepositoryAdapter.COLLECTION_NAME;
    }

    @Override
    public List<IndexModel> indexes() {
        return List.of(
                new IndexModel(Indexes.ascending("organisationId", "policyId", "kind", "startedAt"),
                        new IndexOptions().name("organisationId_1_policyId_1_kind_1_startedAt_1").unique(true)),
                new IndexModel(Indexes.compoundIndex(Indexes.ascending("organisationId", "policyId"), Indexes.descending("startedAt")),
                        new IndexOptions().name("organisationId_1_policyId_1_startedAt_-1")));
    }
}

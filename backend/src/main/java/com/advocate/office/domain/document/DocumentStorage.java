package com.advocate.office.domain.document;

import java.io.IOException;
import java.io.InputStream;

/**
 * Storage adapter for case documents. The local-disk implementation is active now;
 * an S3 implementation can be dropped in behind the same interface with only
 * configuration changes (docs/02-architecture.md).
 */
public interface DocumentStorage {

    /** Persists the stream and returns the storage key used for retrieval. */
    String put(String fileName, InputStream content) throws IOException;

    /** Opens the stored content for streaming to the caller. */
    InputStream open(String storageKey) throws IOException;

    /** Best-effort removal of a stored object (used to clean up failed DB saves). */
    default void delete(String storageKey) {}

    /**
     * Strict removal that throws on I/O failure so durable cleanup queues can retry
     * (DEF-022/DEF-023). Default delegates to {@link #delete(String)}.
     */
    default void deleteStrict(String storageKey) throws IOException {
        delete(storageKey);
    }

    /**
     * Produces a time-limited URL the backend can redirect to for downloads.
     */
    String downloadUrl(String documentId, String storageKey);
}

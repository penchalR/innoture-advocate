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

    /**
     * Produces a time-limited URL the backend can redirect to for downloads.
     */
    String downloadUrl(String documentId, String storageKey);
}

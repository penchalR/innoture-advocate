package com.advocate.office.domain.ai;

import java.io.IOException;
import java.net.http.HttpResponse.BodySubscriber;
import java.net.http.HttpResponse.BodySubscribers;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow.Subscription;

/** Keep the HTTP request deadline effective until the bounded response body completes. */
final class BoundedBody implements BodySubscriber<byte[]> {
    private final BodySubscriber<byte[]> delegate = BodySubscribers.ofByteArray();
    private Subscription subscription;
    private long remaining;
    BoundedBody(long limit) { remaining = limit; }

    public void onSubscribe(Subscription next) {
        subscription = next;
        delegate.onSubscribe(next);
    }
    public void onNext(List<ByteBuffer> buffers) {
        for (var buffer : buffers) remaining -= buffer.remaining();
        if (remaining < 0) {
            subscription.cancel();
            delegate.onError(new IOException("AI response exceeds size limit"));
        } else delegate.onNext(buffers);
    }
    public CompletionStage<byte[]> getBody() { return delegate.getBody(); }
    public void onError(Throwable error) { delegate.onError(error); }
    public void onComplete() { delegate.onComplete(); }
}

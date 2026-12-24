import { useEffect, useRef } from 'react';
import { X } from 'lucide-react';
import { MODAL_TOPICS } from '../core/fixtures';
import type { ModalTopicKey } from '../core/types';
import { VAKEELDESK_CONFIG } from '../core/config';

interface InfoDialogProps {
  topic: ModalTopicKey | null;
  onClose: () => void;
}

/**
 * Accessible native <dialog> for Expo Router login route hand-off and draft policy placeholders.
 * Handles Escape key, backdrop click dismiss, and automatic trigger focus restoration.
 */
export function InfoDialog({ topic, onClose }: InfoDialogProps) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const lastTriggerRef = useRef<HTMLElement | null>(null);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;

    if (topic) {
      lastTriggerRef.current = document.activeElement instanceof HTMLElement ? document.activeElement : null;
      if (!dialog.open && typeof dialog.showModal === 'function') {
        dialog.showModal();
      }
    } else if (dialog.open) {
      dialog.close();
    }
  }, [topic]);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;

    const handleClose = () => {
      onClose();
      if (lastTriggerRef.current && typeof lastTriggerRef.current.focus === 'function') {
        lastTriggerRef.current.focus();
      }
    };

    dialog.addEventListener('close', handleClose);
    return () => dialog.removeEventListener('close', handleClose);
  }, [onClose]);

  const content = topic ? MODAL_TOPICS[topic] : null;
  const routeLabel =
    topic === 'login' ? `Configured route: ${VAKEELDESK_CONFIG.loginRoute}` : undefined;

  return (
    <dialog
      ref={dialogRef}
      aria-labelledby="vd-dialog-title"
      aria-describedby="vd-dialog-body"
      onClick={(e) => {
        if (e.target === dialogRef.current) {
          dialogRef.current?.close();
        }
      }}
      className="m-auto w-[calc(100%-2rem)] max-w-lg rounded-[2px] border border-outline-strong bg-charcoal p-0 text-parchment shadow-2xl"
    >
      {content && (
        <div>
          <div className="flex items-start justify-between gap-4 border-b border-outline px-6 py-5">
            <div>
              <p className="font-mono text-xs font-medium tracking-[0.14em] text-champagne uppercase">
                {content.eyebrow}
              </p>
              <h2
                id="vd-dialog-title"
                className="mt-1.5 font-display text-[28px] leading-tight text-parchment"
              >
                {content.title}
              </h2>
            </div>
            <button
              type="button"
              onClick={() => dialogRef.current?.close()}
              aria-label="Close dialog"
              className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-[2px] border border-outline text-stone transition-colors hover:border-champagne hover:text-parchment"
            >
              <X className="h-4 w-4" aria-hidden="true" />
            </button>
          </div>

          <div id="vd-dialog-body" className="space-y-4 px-6 py-6">
            <p className="font-body text-[15px] leading-relaxed text-parchment-muted">
              {content.body}
            </p>
            {(content.note || routeLabel) && (
              <div className="border-t border-outline pt-4 font-mono text-xs leading-relaxed text-stone">
                {routeLabel && <div className="mb-1 text-champagne">{routeLabel}</div>}
                {content.note && <div>{content.note}</div>}
              </div>
            )}
          </div>

          <div className="flex items-center justify-end border-t border-outline bg-obsidian-deep/60 px-6 py-4">
            <button
              type="button"
              onClick={() => dialogRef.current?.close()}
              className="rounded-[2px] bg-champagne px-5 py-2.5 text-sm font-semibold text-on-champagne transition-colors hover:bg-parchment"
            >
              Understood
            </button>
          </div>
        </div>
      )}
    </dialog>
  );
}

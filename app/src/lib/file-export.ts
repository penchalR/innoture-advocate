import { Platform } from 'react-native';

import { API_BASE, ApiError, api } from '@/lib/api';
import { readToken } from '@/lib/token-store';

export type ExportFormat = 'pdf' | 'docx' | 'txt' | 'md';

const MIME_BY_FORMAT: Record<ExportFormat, string> = {
  pdf: 'application/pdf',
  docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  txt: 'text/plain',
  md: 'text/markdown',
};

export interface ExportFileOptions {
  /** API path relative to API_BASE, e.g. `/drafts/<id>/export`. */
  path: string;
  format: ExportFormat;
  fileName: string;
  onProgress?: (fraction: number) => void;
}

/**
 * Authenticated cross-platform export helper (PDF, DOCX, TXT, Markdown).
 * - Web: fetches via Authorization Bearer header into a Blob and triggers browser download.
 * - Native (iOS/Android): downloads via Expo SDK 58 File.downloadFileAsync with Bearer header
 *   (never placing JWTs in URLs), opens native preview or share sheet via expo-sharing, and
 *   removes partial temp files on failure.
 */
export async function exportAuthenticatedFile(options: ExportFileOptions): Promise<void> {
  const { path, format, fileName, onProgress } = options;
  const safeName = fileName.replace(/[^A-Za-z0-9._-]/g, '_');

  if (Platform.OS === 'web') {
    const blob = await api.getBlob(path, { format });
    if (typeof document !== 'undefined') {
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = safeName;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    }
    onProgress?.(1);
    return;
  }

  const token = await readToken();
  const headers: Record<string, string> = token ? { Authorization: `Bearer ${token}` } : {};
  const url = `${API_BASE}${path}?format=${encodeURIComponent(format)}`;
  const { File, Paths } = await import('expo-file-system');
  const Sharing = await import('expo-sharing');
  const dest = new File(Paths.cache, safeName);

  try {
    const downloaded = await File.downloadFileAsync(url, dest, {
      headers,
      idempotent: true,
      onProgress: (p) => {
        if (onProgress && p.totalBytes > 0) {
          onProgress(Math.min(1, p.bytesWritten / p.totalBytes));
        }
      },
    });
    const canShare = await Sharing.isAvailableAsync();
    if (canShare) {
      await Sharing.shareAsync(downloaded.uri, {
        mimeType: MIME_BY_FORMAT[format],
        dialogTitle: `Share ${safeName}`,
      });
    } else if (await File.canPreview(downloaded)) {
      await File.preview(downloaded, { title: safeName, mimeType: MIME_BY_FORMAT[format] });
    } else {
      throw new ApiError('SHARE_UNAVAILABLE', `Saved to ${downloaded.uri}, but sharing is unavailable on this device.`, 0);
    }
  } catch (err) {
    try {
      if (dest.exists) {
        dest.delete();
      }
    } catch {
      // ignore cleanup error
    }
    if (err instanceof ApiError) {
      throw err;
    }
    throw new ApiError(
      'EXPORT_FAILED',
      err instanceof Error && err.message ? err.message : 'Could not download or share the exported file.',
      0,
    );
  }
}

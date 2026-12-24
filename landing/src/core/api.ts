import { resolveDemoRequestUrl, VAKEELDESK_CONFIG, type VakeelDeskIntegrationConfig } from './config';
import type { DemoRequestPayload, DemoRequestResult } from './types';

export interface SubmitDemoRequestOptions {
  /** Only honored when `config.isPreviewSimulationAllowed` is true (dev/preview builds). */
  simulatePreviewOk?: boolean;
  config?: VakeelDeskIntegrationConfig;
  signal?: AbortSignal;
}

/**
 * Spring Boot-compatible demo request API client.
 * Ready to wrap inside a TanStack Query `useMutation` hook during Expo integration.
 * Never silently reports success when a live API request fails.
 */
export async function submitDemoRequest(
  payload: DemoRequestPayload,
  options: SubmitDemoRequestOptions = {}
): Promise<DemoRequestResult> {
  const config = options.config ?? VAKEELDESK_CONFIG;
  const allowSimulation = config.isPreviewSimulationAllowed && Boolean(options.simulatePreviewOk);

  if (allowSimulation) {
    await new Promise<void>((resolve) => {
      setTimeout(resolve, 420);
    });
    return {
      ok: true,
      simulated: true,
      statusCode: 200,
      message: `Simulated Preview Confirmation (no backend request sent): Thank you, ${payload.fullName}. In production, this enquiry for ${payload.email} will be transmitted to your configured Spring Boot endpoint.`,
    };
  }

  const endpointUrl = resolveDemoRequestUrl(config);
  const requestBody = endpointUrl.includes('/signup-requests')
    ? {
        officeName: payload.firmName?.trim() || `${payload.fullName.trim()} Chambers`,
        contactName: payload.fullName.trim(),
        contactEmail: payload.email.trim(),
        phone: payload.phone?.trim() || undefined,
        state: 'Andhra Pradesh',
        notes: [
          payload.officeSize ? `Office size: ${payload.officeSize}` : '',
          payload.additionalRequirements?.trim() || '',
        ]
          .filter(Boolean)
          .join(' | ') || undefined,
      }
    : payload;

  try {
    const response = await fetch(endpointUrl, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
      },
      body: JSON.stringify(requestBody),
      signal: options.signal,
    });

    if (response.ok) {
      return {
        ok: true,
        simulated: false,
        statusCode: response.status,
        message: endpointUrl.includes('/signup-requests')
          ? `Request Received for Review: Thank you, ${payload.fullName}. Your chambers onboarding request is queued for administrator review. We will follow up at ${payload.email}.`
          : `Walkthrough Request Received: Thank you, ${payload.fullName}. We will follow up at ${payload.email}.`,
      };
    }

    if (response.status === 400) {
      return {
        ok: false,
        statusCode: 400,
        errorKind: 'validation',
        message: 'Validation Error: Please verify your name and professional email address and try again.',
      };
    }

    if (response.status === 409) {
      return {
        ok: false,
        statusCode: 409,
        errorKind: 'duplicate',
        message: `Duplicate Request: A walkthrough enquiry for ${payload.email} has already been recorded recently.`,
      };
    }

    if (response.status === 429) {
      return {
        ok: false,
        statusCode: 429,
        errorKind: 'rate-limit',
        message: 'Too Many Requests: Please wait a moment before submitting another enquiry.',
      };
    }

    if (response.status === 503 || response.status === 502 || response.status === 504) {
      return {
        ok: false,
        statusCode: response.status,
        errorKind: 'unavailable',
        message: 'Service Temporarily Unavailable: The enquiry endpoint is unreachable right now. Please try again shortly.',
      };
    }

    if (response.status === 404 || response.status === 405) {
      return {
        ok: false,
        statusCode: response.status,
        errorKind: 'unavailable',
        message: `Submission Not Completed: No live Spring Boot endpoint responded at ${endpointUrl}. Verify VITE_API_BASE_URL and VITE_DEMO_REQUEST_ENDPOINT before production launch.`,
      };
    }

    return {
      ok: false,
      statusCode: response.status,
      errorKind: 'unknown',
      message: `Submission Not Completed (HTTP ${response.status}). Please verify the configured backend endpoint and try again.`,
    };
  } catch (err) {
    if (err instanceof Error && err.name === 'AbortError') {
      return {
        ok: false,
        errorKind: 'network',
        message: 'Request cancelled. Please submit again when ready.',
      };
    }

    return {
      ok: false,
      errorKind: 'network',
      message: `Submission Not Completed: Unable to reach ${endpointUrl}. Verify network connectivity and backend availability.`,
    };
  }
}

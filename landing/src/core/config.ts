/**
 * Configurable integration contract for VakeelDesk.
 * Keeps unverified Expo Router routes and Spring Boot endpoints isolated from UI components.
 * Zero secrets are stored here.
 */

export interface VakeelDeskIntegrationConfig {
  /** Base URL for the existing Spring Boot backend (empty string uses same-origin relative path). */
  apiBaseUrl: string;
  /** Endpoint path for demo walkthrough enquiries (verify against Spring Boot controller before production). */
  demoRequestEndpoint: string;
  /** Expo Router route for existing authenticated workspace Login screen (verify before integration). */
  loginRoute: string;
  /** Verified external or Expo Router routes for legal documents; empty string opens draft placeholder notice. */
  privacyRoute: string;
  termsRoute: string;
  supportRoute: string;
  /**
   * Strictly gates the explicit Preview Simulation toggle to development / preview builds.
   * Always `false` in standard production builds unless explicitly opted in.
   */
  isPreviewSimulationAllowed: boolean;
}

function readEnv(key: string): string {
  try {
    const meta = import.meta as unknown as { env?: Record<string, string | boolean | undefined> };
    const value = meta?.env?.[key];
    return typeof value === 'string' ? value.trim() : '';
  } catch {
    return '';
  }
}

export const VAKEELDESK_CONFIG: VakeelDeskIntegrationConfig = {
  apiBaseUrl: readEnv('VITE_API_BASE_URL').replace(/\/+$/, ''),
  demoRequestEndpoint: readEnv('VITE_DEMO_REQUEST_ENDPOINT') || '/api/v1/public/signup-requests',
  loginRoute: readEnv('VITE_LOGIN_ROUTE') || '/login',
  privacyRoute: readEnv('VITE_PRIVACY_ROUTE'),
  termsRoute: readEnv('VITE_TERMS_ROUTE'),
  supportRoute: readEnv('VITE_SUPPORT_ROUTE'),
  isPreviewSimulationAllowed:
    readEnv('VITE_ENABLE_PREVIEW_SIMULATION').toLowerCase() === 'true',
};

export function resolveDemoRequestUrl(config: VakeelDeskIntegrationConfig = VAKEELDESK_CONFIG): string {
  if (!config.apiBaseUrl) {
    return config.demoRequestEndpoint;
  }
  const path = config.demoRequestEndpoint.startsWith('/')
    ? config.demoRequestEndpoint
    : `/${config.demoRequestEndpoint}`;
  return `${config.apiBaseUrl}${path}`;
}

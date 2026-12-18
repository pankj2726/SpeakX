import type {
  LlmJsonClient,
  PlayBillingVerifier,
  PlaySubscriptionState,
  PlayVerificationResult,
} from "./handlers.ts";

export interface FetchResponseLike {
  ok: boolean;
  status: number;
  json(): Promise<unknown>;
  text(): Promise<string>;
}

export type FetchLike = (
  url: string,
  init?: {
    method?: string;
    headers?: Record<string, string>;
    body?: string;
  },
) => Promise<FetchResponseLike>;

export async function obtainGoogleAccessToken(
  fetchFn: FetchLike = fetch as unknown as FetchLike,
): Promise<string> {
  const envToken = process.env.GOOGLE_OAUTH_ACCESS_TOKEN?.trim();
  if (envToken) return envToken;

  const metadataUrl =
    "http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/token";
  const res = await fetchFn(metadataUrl, {
    method: "GET",
    headers: { "Metadata-Flavor": "Google" },
  });
  if (!res.ok) {
    throw new Error(`google_access_token_unavailable_${res.status}`);
  }
  const body = (await res.json()) as { access_token?: string };
  if (!body.access_token) {
    throw new Error("google_access_token_empty");
  }
  return body.access_token;
}

const PLAY_STATE_MAP: Record<string, PlaySubscriptionState> = {
  SUBSCRIPTION_STATE_ACTIVE: "ACTIVE",
  SUBSCRIPTION_STATE_IN_GRACE_PERIOD: "GRACE_PERIOD",
  SUBSCRIPTION_STATE_ON_HOLD: "ON_HOLD",
  SUBSCRIPTION_STATE_PAUSED: "PAUSED",
  SUBSCRIPTION_STATE_CANCELED: "CANCELED",
  SUBSCRIPTION_STATE_EXPIRED: "EXPIRED",
  SUBSCRIPTION_STATE_PENDING: "PENDING",
  SUBSCRIPTION_STATE_PENDING_PURCHASE_CANCELED: "CANCELED",
};

export function createPlayBillingVerifier(options?: {
  fetchFn?: FetchLike;
  getAccessToken?: () => Promise<string>;
}): PlayBillingVerifier {
  const fetchFn = options?.fetchFn ?? (fetch as unknown as FetchLike);
  const getAccessToken =
    options?.getAccessToken ?? (() => obtainGoogleAccessToken(fetchFn));

  return {
    async verifySubscription({
      packageName,
      productId,
      purchaseToken,
    }): Promise<PlayVerificationResult> {
      if (!packageName || !purchaseToken) {
        throw new Error("missing_play_purchase_parameters");
      }
      const token = await getAccessToken();
      const url =
        `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/` +
        `${encodeURIComponent(packageName)}/purchases/subscriptionsv2/tokens/` +
        `${encodeURIComponent(purchaseToken)}`;

      const res = await fetchFn(url, {
        method: "GET",
        headers: {
          Authorization: `Bearer ${token}`,
          Accept: "application/json",
        },
      });

      if (!res.ok) {
        const errText = await res.text();
        throw new Error(`play_billing_api_error_${res.status}:${errText.slice(0, 120)}`);
      }

      const data = (await res.json()) as {
        subscriptionState?: string;
        acknowledgementState?: string;
        lineItems?: Array<{
          productId?: string;
          expiryTime?: string;
          autoRenewingPlan?: { autoRenewEnabled?: boolean };
        }>;
      };

      const state =
        PLAY_STATE_MAP[data.subscriptionState ?? ""] ?? "EXPIRED";
      const lineItem = data.lineItems?.[0];
      const parsedExpiry = lineItem?.expiryTime
        ? Date.parse(lineItem.expiryTime)
        : 0;

      return {
        state,
        productId: lineItem?.productId || productId,
        expiryTimeEpochMs: Number.isFinite(parsedExpiry) ? parsedExpiry : 0,
        autoRenewing: Boolean(lineItem?.autoRenewingPlan?.autoRenewEnabled),
      };
    },
  };
}

const SUPPORTED_REASONING_MODELS = new Set([
  "gemini-4-hydrogen",
  "gemini-3.5-flash-lite",
  "gemini-3.8-flash",
  "gemini-4-argon",
]);

export function resolveBackendGeminiModel(preferred?: unknown): string {
  if (typeof preferred === "string" && SUPPORTED_REASONING_MODELS.has(preferred)) {
    return preferred;
  }
  const envDefault = process.env.VERTEX_GEMINI_MODEL?.trim();
  if (envDefault && SUPPORTED_REASONING_MODELS.has(envDefault)) {
    return envDefault;
  }
  return "gemini-4-hydrogen";
}

export function createVertexGeminiJsonClient(options?: {
  fetchFn?: FetchLike;
  getAccessToken?: () => Promise<string>;
  projectId?: string;
  location?: string;
}): LlmJsonClient {
  const fetchFn = options?.fetchFn ?? (fetch as unknown as FetchLike);
  const getAccessToken =
    options?.getAccessToken ?? (() => obtainGoogleAccessToken(fetchFn));
  const projectId =
    options?.projectId ??
    process.env.GOOGLE_CLOUD_PROJECT ??
    process.env.GCLOUD_PROJECT ??
    "";
  const location = options?.location ?? process.env.VERTEX_LOCATION ?? "us-central1";

  return {
    async generateJson(
      promptName: string,
      payload: Record<string, unknown>,
    ): Promise<string> {
      if (!projectId) {
        throw new Error("missing_vertex_project_id");
      }
      const modelId = resolveBackendGeminiModel(payload.preferredAiModel);
      const token = await getAccessToken();
      const url =
        `https://${location}-aiplatform.googleapis.com/v1/projects/` +
        `${encodeURIComponent(projectId)}/locations/${encodeURIComponent(location)}/` +
        `publishers/google/models/${encodeURIComponent(modelId)}:generateContent`;

      const systemPrompt =
        `You are SpeakX's structured ${promptName} engine. Return valid strict JSON matching the requested schema with zero markdown fences.`;

      const res = await fetchFn(url, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${token}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: systemPrompt }] },
          contents: [{ role: "user", parts: [{ text: JSON.stringify(payload) }] }],
          generationConfig: {
            responseMimeType: "application/json",
            temperature: 0.3,
          },
        }),
      });

      if (!res.ok) {
        const errText = await res.text();
        throw new Error(`vertex_gemini_error_${res.status}:${errText.slice(0, 120)}`);
      }

      const data = (await res.json()) as {
        candidates?: Array<{
          content?: { parts?: Array<{ text?: string }> };
        }>;
      };
      const text = data.candidates?.[0]?.content?.parts?.[0]?.text ?? "";
      return text.trim();
    },
  };
}

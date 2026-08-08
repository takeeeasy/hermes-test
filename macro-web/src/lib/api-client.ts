import type { ApiErrorDetail, ApiResponse } from "./types";

export const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080";

const DEFAULT_TIMEOUT_MS = 10_000;

export class ApiError extends Error {
  readonly code: string;
  readonly details: ApiErrorDetail[];

  constructor(code: string, message: string, details: ApiErrorDetail[] = []) {
    super(message);
    this.name = "ApiError";
    this.code = code;
    this.details = details;
  }
}

async function fetchWithTimeout(input: string, init: RequestInit) {
  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort(), DEFAULT_TIMEOUT_MS);
  try {
    return await fetch(input, { ...init, signal: controller.signal });
  } catch (err) {
    if (
      typeof DOMException !== "undefined" &&
      err instanceof DOMException &&
      err.name === "AbortError"
    ) {
      throw new ApiError(
        "TIMEOUT",
        "요청 시간이 초과되었습니다. 잠시 후 다시 시도해 주세요."
      );
    }
    throw err;
  } finally {
    clearTimeout(timeoutId);
  }
}

export async function apiGet<T>(path: string): Promise<T> {
  const url = `${API_BASE_URL}${path}`;

  let res: Response;
  try {
    res = await fetchWithTimeout(url, {
      headers: { Accept: "application/json" },
    });
  } catch (err) {
    if (err instanceof ApiError) throw err;
    throw new ApiError(
      "NETWORK_ERROR",
      "서버에 연결할 수 없습니다. 네트워크 상태를 확인해 주세요."
    );
  }

  let body: ApiResponse<T>;
  try {
    body = (await res.json()) as ApiResponse<T>;
  } catch {
    throw new ApiError(
      "INVALID_RESPONSE",
      "서버 응답을 해석할 수 없습니다. 잠시 후 다시 시도해 주세요."
    );
  }

  if (!res.ok || !body.success) {
    throw new ApiError(
      body.error?.code ?? `HTTP_${res.status}`,
      body.error?.message ?? `요청에 실패했습니다. (${res.status})`,
      body.error?.details ?? []
    );
  }

  return body.data as T;
}

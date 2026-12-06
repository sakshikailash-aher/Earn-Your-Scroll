export function jsonError(message: string, status = 400): Response {
  return Response.json({ error: message }, { status });
}

export async function parseJsonBody(
  request: Request
): Promise<Record<string, unknown> | null> {
  try {
    const data = await request.json();
    if (!data || typeof data !== "object" || Array.isArray(data)) {
      return null;
    }
    return data as Record<string, unknown>;
  } catch {
    return null;
  }
}

export function getUserIdFromRequest(
  request: Request,
  body?: Record<string, unknown> | null
): string | null {
  const fromQuery = new URL(request.url).searchParams.get("userId");
  if (fromQuery && fromQuery.trim().length > 0) {
    return fromQuery.trim();
  }
  const fromBody = body?.userId;
  if (typeof fromBody === "string" && fromBody.trim().length > 0) {
    return fromBody.trim();
  }
  return null;
}

export function isValidCorrectIndex(value: unknown): value is 0 | 1 | 2 | 3 {
  return value === 0 || value === 1 || value === 2 || value === 3;
}

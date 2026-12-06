import { getUserIdFromRequest, jsonError, parseJsonBody } from "@/lib/apiHelpers";
import { getBackendStore } from "@/lib/backendStore";

export async function GET(request: Request) {
  const store = getBackendStore();
  const userId = getUserIdFromRequest(request);
  const apps = await store.listApps(userId);
  return Response.json(apps);
}

export async function POST(request: Request) {
  const body = await parseJsonBody(request);
  if (!body) {
    return jsonError("Invalid JSON body", 400);
  }

  const packageName = typeof body.packageName === "string" ? body.packageName.trim() : "";
  const appName = typeof body.appName === "string" ? body.appName.trim() : "";

  if (!packageName || !appName) {
    return jsonError("packageName and appName are required", 400);
  }

  const store = getBackendStore();
  const userId = getUserIdFromRequest(request, body);
  const isBlocked = typeof body.isBlocked === "boolean" ? body.isBlocked : true;

  const app = await store.upsertApp({
    userId,
    packageName,
    appName,
    isBlocked,
  });

  return Response.json(app, { status: 201 });
}

export async function PATCH(request: Request) {
  const body = await parseJsonBody(request);
  if (!body) {
    return jsonError("Invalid JSON body", 400);
  }

  const id = typeof body.id === "string" ? body.id.trim() : "";
  if (!id || typeof body.isBlocked !== "boolean") {
    return jsonError("id and boolean isBlocked are required", 400);
  }

  const store = getBackendStore();
  const userId = getUserIdFromRequest(request, body);
  const updated = await store.toggleApp(id, body.isBlocked, userId);

  if (!updated) {
    return jsonError("Blocked app not found", 404);
  }

  return Response.json(updated);
}

export async function DELETE(request: Request) {
  const url = new URL(request.url);
  const queryId = url.searchParams.get("id")?.trim();
  const body = queryId ? null : await parseJsonBody(request);
  const id = queryId || (typeof body?.id === "string" ? body.id.trim() : "");

  if (!id) {
    return jsonError("App id is required", 400);
  }

  const store = getBackendStore();
  const userId = getUserIdFromRequest(request, body);
  const deleted = await store.deleteApp(id, userId);

  if (!deleted) {
    return jsonError("Blocked app not found", 404);
  }

  return Response.json({ deleted: true, id });
}

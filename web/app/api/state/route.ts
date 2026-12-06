import { getUserIdFromRequest, jsonError, parseJsonBody } from "@/lib/apiHelpers";
import { getBackendStore } from "@/lib/backendStore";
import { GameChoice } from "@/lib/earnYourScroll";

export async function GET(request: Request) {
  const store = getBackendStore();
  const userId = getUserIdFromRequest(request);
  const state = await store.getState(userId);
  return Response.json(state);
}

export async function POST(request: Request) {
  const body = await parseJsonBody(request);
  if (!body) {
    return jsonError("Invalid JSON body", 400);
  }

  const store = getBackendStore();
  const userId = getUserIdFromRequest(request, body);
  const action = typeof body.action === "string" ? body.action : undefined;

  if (action === "reset") {
    const fresh = await store.resetState(userId);
    return Response.json(fresh);
  }

  if (action === "complete_game") {
    const choice = body.choice;
    if (choice !== "normal" && choice !== "study") {
      return jsonError("choice must be 'normal' or 'study'", 400);
    }
    const updated = await store.completeGame(userId, choice as GameChoice);
    return Response.json(updated);
  }

  const earnedMinsDelta =
    typeof body.earnedMinsDelta === "number" && Number.isFinite(body.earnedMinsDelta)
      ? body.earnedMinsDelta
      : 0;
  const usedMinsDelta =
    typeof body.usedMinsDelta === "number" && Number.isFinite(body.usedMinsDelta)
      ? body.usedMinsDelta
      : 0;

  if (body.earnedMinsDelta === undefined && body.usedMinsDelta === undefined) {
    return jsonError(
      "Provide action ('complete_game' | 'reset') or earnedMinsDelta/usedMinsDelta",
      400
    );
  }

  const updated = await store.adjustStateDeltas(userId, earnedMinsDelta, usedMinsDelta);
  return Response.json(updated);
}

export async function DELETE(request: Request) {
  const store = getBackendStore();
  const userId = getUserIdFromRequest(request);
  const fresh = await store.resetState(userId);
  return Response.json(fresh);
}

import {
  getUserIdFromRequest,
  isValidCorrectIndex,
  jsonError,
  parseJsonBody,
} from "@/lib/apiHelpers";
import { getBackendStore } from "@/lib/backendStore";

export async function GET(request: Request) {
  const store = getBackendStore();
  const userId = getUserIdFromRequest(request);
  const questions = await store.listQuestions(userId);
  return Response.json(questions);
}

export async function POST(request: Request) {
  const body = await parseJsonBody(request);
  if (!body) {
    return jsonError("Invalid JSON body", 400);
  }

  const store = getBackendStore();
  const userId = getUserIdFromRequest(request, body);

  if (body.action === "restore_starters") {
    const restored = await store.restoreStarterQuestions(userId);
    return Response.json(restored);
  }

  const rawQuestion =
    typeof body.question === "string"
      ? body.question
      : typeof body.questionText === "string"
        ? body.questionText
        : "";
  const questionText = rawQuestion.trim();
  if (!questionText) {
    return jsonError("question is required", 400);
  }

  if (!Array.isArray(body.options) || body.options.length !== 4) {
    return jsonError("options must be an array of 4 non-empty strings", 400);
  }
  const normalizedOptions = body.options.map((opt) =>
    typeof opt === "string" ? opt.trim() : ""
  );
  if (normalizedOptions.some((opt) => opt.length === 0)) {
    return jsonError("All 4 options must be non-empty strings", 400);
  }

  if (!isValidCorrectIndex(body.correctIndex)) {
    return jsonError("correctIndex must be 0, 1, 2, or 3", 400);
  }

  const subject = typeof body.subject === "string" ? body.subject : undefined;
  const rewardMinutes =
    typeof body.rewardMinutes === "number" && Number.isFinite(body.rewardMinutes)
      ? body.rewardMinutes
      : undefined;

  const created = await store.createQuestion({
    userId,
    subject,
    question: questionText,
    options: normalizedOptions as [string, string, string, string],
    correctIndex: body.correctIndex,
    rewardMinutes,
  });

  return Response.json(created, { status: 201 });
}

export async function DELETE(request: Request) {
  const url = new URL(request.url);
  const queryId = url.searchParams.get("id")?.trim();
  const body = queryId ? null : await parseJsonBody(request);
  const id = queryId || (typeof body?.id === "string" ? body.id.trim() : "");

  if (!id) {
    return jsonError("Question id is required", 400);
  }

  const store = getBackendStore();
  const userId = getUserIdFromRequest(request, body);
  const deleted = await store.deleteQuestion(id, userId);

  if (!deleted) {
    return jsonError("Question not found", 404);
  }

  return Response.json({ deleted: true, id });
}

import { RULES, STARTER_QUESTIONS } from "@/lib/earnYourScroll";

export function GET() {
  console.log(
    JSON.stringify({
      event: "fetch_rules",
      starterQuestionCount: STARTER_QUESTIONS.length,
      timestamp: new Date().toISOString(),
    })
  );

  return Response.json({
    app: "Earn Your Scroll",
    rules: RULES,
    starterQuestions: STARTER_QUESTIONS,
  });
}

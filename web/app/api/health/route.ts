export function GET(request: Request) {
  const url = new URL(request.url);
  console.log(
    JSON.stringify({
      event: "health_check",
      path: url.pathname,
      timestamp: new Date().toISOString(),
    })
  );

  return Response.json({
    ok: true,
    app: "earn-your-scroll",
    runtime: "cloudflare-workers-vinext",
    timestamp: new Date().toISOString(),
  });
}

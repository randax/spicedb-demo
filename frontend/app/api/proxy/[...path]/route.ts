import { NextRequest, NextResponse } from "next/server";
import { auth } from "@/lib/auth";

const GITTY_API_URL = process.env.GITTY_API_URL || "http://localhost:8080";

function clearAuthCookies(response: NextResponse) {
  const cookieNames = [
    "authjs.session-token",
    "__Secure-authjs.session-token",
    "__Host-authjs.session-token",
    "next-auth.session-token",
    "__Secure-next-auth.session-token",
    "__Host-next-auth.session-token",
    "authjs.callback-url",
    "authjs.csrf-token",
    "next-auth.callback-url",
    "next-auth.csrf-token",
  ];

  for (const name of cookieNames) {
    response.cookies.set({
      name,
      value: "",
      path: "/",
      maxAge: 0,
    });
  }
}

function unauthorizedResponse(message: string, headers?: Headers): NextResponse {
  const responseHeaders = headers ? new Headers(headers) : new Headers();
  if (!responseHeaders.has("Content-Type")) {
    responseHeaders.set("Content-Type", "application/json");
  }

  const unauthorized = NextResponse.json(
    {
      error: "Unauthorized",
      message,
    },
    { status: 401, headers: responseHeaders }
  );
  clearAuthCookies(unauthorized);
  return unauthorized;
}

async function proxyRequest(req: NextRequest, method: string) {
  const session = await auth();

  if (!session?.user) {
    return unauthorizedResponse("Authentication required. Please sign in again.");
  }

  if (session.error === "RefreshAccessTokenError") {
    return unauthorizedResponse("Session expired. Please sign in again.");
  }

  const path = req.nextUrl.pathname.replace("/api/proxy", "");
  const searchParams = req.nextUrl.searchParams.toString();
  const url = `${GITTY_API_URL}/api${path}${searchParams ? `?${searchParams}` : ""}`;

  const headers: Record<string, string> = {
    "Content-Type": "application/json",
  };

  const accessToken = session.accessToken;
  if (!accessToken) {
    return unauthorizedResponse("No access token available. Please sign in again.");
  }
  headers["Authorization"] = `Bearer ${accessToken}`;

  // Forward debug mode header
  if (req.headers.get("X-Debug-Mode")) {
    headers["X-Debug-Mode"] = req.headers.get("X-Debug-Mode")!;
  }

  let body: string | undefined;
  if (method !== "GET" && method !== "HEAD") {
    try {
      body = await req.text();
    } catch {
      // No body
    }
  }

  try {
    const response = await fetch(url, {
      method,
      headers,
      body: body || undefined,
    });

    const responseHeaders = new Headers();

    // Forward SpiceDB debug headers
    const debugHeaders = [
      "X-SpiceDB-Check",
      "X-SpiceDB-Result",
      "X-SpiceDB-Reason",
      "X-SpiceDB-Duration-Ms",
    ];

    for (const header of debugHeaders) {
      const value = response.headers.get(header);
      if (value) {
        responseHeaders.set(header, value);
      }
    }

    responseHeaders.set("Content-Type", response.headers.get("Content-Type") || "application/json");

    if (response.status === 204) {
      return new NextResponse(null, {
        status: 204,
        headers: responseHeaders,
      });
    }

    const data = await response.text();

    // If backend rejected the token, force session reset so the next interaction
    // takes the user through a clean OAuth sign-in.
    if (response.status === 401) {
      return unauthorizedResponse("Session expired or invalid. Please sign in again.", responseHeaders);
    }

    return new NextResponse(data, {
      status: response.status,
      headers: responseHeaders,
    });
  } catch (error) {
    console.error("Proxy error:", error);
    return NextResponse.json(
      { error: "Proxy Error", message: "Failed to connect to backend service" },
      { status: 502 }
    );
  }
}

export async function GET(req: NextRequest) {
  return proxyRequest(req, "GET");
}

export async function POST(req: NextRequest) {
  return proxyRequest(req, "POST");
}

export async function PATCH(req: NextRequest) {
  return proxyRequest(req, "PATCH");
}

export async function PUT(req: NextRequest) {
  return proxyRequest(req, "PUT");
}

export async function DELETE(req: NextRequest) {
  return proxyRequest(req, "DELETE");
}

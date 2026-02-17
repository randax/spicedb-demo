import { getServerSession, type NextAuthOptions } from "next-auth";

export const authOptions: NextAuthOptions = {
  providers: [
    {
      id: "zitadel",
      name: "Zitadel",
      type: "oauth",
      clientId: process.env.ZITADEL_CLIENT_ID,
      clientSecret: process.env.ZITADEL_CLIENT_SECRET,
      // Browser-facing URL (user redirects here)
      authorization: {
        url: `${process.env.NEXT_PUBLIC_ZITADEL_URL || "http://localhost:8082"}/oauth/v2/authorize`,
        params: {
          // Omit "openid" to prevent Zitadel from returning an id_token,
          // which would require JWKS verification (unreachable from container).
          // Profile data is fetched from the userinfo endpoint instead.
          scope: "profile email offline_access",
          response_type: "code",
        },
      },
      // Server-side URLs (container-to-container via proxy)
      token: `${process.env.ZITADEL_INTERNAL_URL || process.env.ZITADEL_ISSUER || "http://localhost:8082"}/oauth/v2/token`,
      userinfo: `${process.env.ZITADEL_INTERNAL_URL || process.env.ZITADEL_ISSUER || "http://localhost:8082"}/oidc/v1/userinfo`,
      idToken: false,
      checks: ["state"],
      profile(profile) {
        return {
          id: profile.sub,
          name: profile.name || profile.preferred_username,
          email: profile.email,
          image: profile.picture,
        };
      },
    },
  ],
  session: {
    strategy: "jwt",
    maxAge: 30 * 24 * 60 * 60, // 30 days
  },
  callbacks: {
    async jwt({ token, account, profile }) {
      if (account) {
        token.accessToken = account.access_token;
        token.refreshToken = account.refresh_token;
        token.expiresAt = account.expires_at;
        token.userId = profile?.sub;
      }

      // Return previous token if the access token has not expired yet
      if (token.expiresAt && Date.now() < (token.expiresAt as number) * 1000) {
        return token;
      }

      // Access token has expired, try to refresh it
      if (token.refreshToken) {
        try {
          const response = await fetch(
            `${process.env.ZITADEL_INTERNAL_URL || process.env.ZITADEL_ISSUER}/oauth/v2/token`,
            {
              method: "POST",
              headers: { "Content-Type": "application/x-www-form-urlencoded" },
              body: new URLSearchParams({
                client_id: process.env.ZITADEL_CLIENT_ID!,
                client_secret: process.env.ZITADEL_CLIENT_SECRET!,
                grant_type: "refresh_token",
                refresh_token: token.refreshToken as string,
              }),
            }
          );

          const tokens = await response.json();
          if (!response.ok) throw tokens;

          return {
            ...token,
            accessToken: tokens.access_token,
            refreshToken: tokens.refresh_token ?? token.refreshToken,
            expiresAt: Math.floor(Date.now() / 1000 + tokens.expires_in),
          };
        } catch {
          return { ...token, error: "RefreshAccessTokenError" };
        }
      }

      return token;
    },
    async session({ session, token }) {
      if (token) {
        if (session.user) {
          session.user.id = token.userId;
        }
        session.accessToken = token.accessToken as string | undefined;
        session.error = token.error as string | undefined;
      }
      return session;
    },
    async redirect({ url, baseUrl }) {
      if (url.startsWith("/")) return `${baseUrl}${url}`;
      if (new URL(url).origin === baseUrl) return url;
      return `${baseUrl}/dashboard`;
    },
  },
  pages: {
    signIn: "/login",
    error: "/auth/error",
  },
};

export async function auth() {
  return getServerSession(authOptions);
}

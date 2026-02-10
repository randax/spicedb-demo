# Gitty Frontend

A Next.js 14 frontend for the Gitty platform - a GitHub clone demonstrating SpiceDB authorization patterns.

## Architecture

- **Framework**: Next.js 14 with App Router
- **Styling**: Tailwind CSS with GitHub-inspired design system
- **Authentication**: NextAuth.js v5 with Zitadel OIDC provider
- **State Management**: React Server Components + SWR for client-side caching
- **Real-time**: WebSocket via STOMP over SockJS
- **Forms**: React Hook Form + Zod validation
- **Visualization**: ReactFlow for authorization relationship graphs

## Project Structure

```
frontend/
├── app/                        # Next.js App Router pages
│   ├── (authenticated)/        # Protected routes (requires login)
│   │   ├── dashboard/          # User dashboard
│   │   ├── orgs/               # Organization management
│   │   ├── teams/              # Team management
│   │   ├── repos/              # Repository browsing
│   │   └── pulls/              # Pull request views
│   ├── login/                  # Login page
│   ├── auth/                   # Auth callbacks and errors
│   └── api/                    # API routes
│       ├── auth/               # NextAuth handlers
│       └── proxy/              # Backend API proxy
├── components/
│   ├── ui/                     # Reusable UI components
│   ├── layout/                 # Navigation, sidebar
│   ├── dashboard/              # Dashboard-specific components
│   ├── organization/           # Organization management
│   ├── team/                   # Team management
│   ├── repository/             # Repository browsing and settings
│   ├── pullrequest/            # PR views, reviews, merging
│   ├── debug/                  # SpiceDB debug panel and graphs
│   ├── errors/                 # Error pages with educational messages
│   └── providers/              # Context providers
├── lib/                        # Utilities and configuration
│   ├── auth.ts                 # NextAuth configuration
│   ├── api-client.ts           # API client (server + client)
│   ├── debug-context.tsx       # Debug panel state
│   ├── websocket.ts            # WebSocket hooks
│   ├── validators.ts           # Zod schemas
│   └── styles.ts               # Style utilities
└── types/                      # TypeScript type definitions
```

## Setup

### Prerequisites

- Node.js 20+
- Running backend services (via docker-compose)

### Install Dependencies

```bash
cd frontend
npm install
```

### Configure Environment

Copy `.env.local` and update with your Zitadel credentials:

```
NEXTAUTH_URL=http://localhost:3000
NEXTAUTH_SECRET=<generate-a-random-secret>
ZITADEL_ISSUER=http://localhost:8082
ZITADEL_CLIENT_ID=<your-zitadel-client-id>
ZITADEL_CLIENT_SECRET=<your-zitadel-client-secret>
GITTY_API_URL=http://localhost:8080
NEXT_PUBLIC_WS_URL=http://localhost:8080/ws
```

### Development

```bash
npm run dev
```

Open [http://localhost:3000](http://localhost:3000).

### Build

```bash
npm run build
npm start
```

### Lint & Type Check

```bash
npm run lint
npm run type-check
```

## Key Features

### SpiceDB Debug Panel
Toggle the debug panel (bug icon in navigation) to see real-time SpiceDB authorization checks. Each API request shows the permission check, result (allowed/denied), reason, and duration.

### Authorization Relationship Graph
Visualize how permissions flow through the SpiceDB relationship graph using ReactFlow. Available on organization, team, and repository pages.

### Educational Error Messages
Permission denied errors include helpful explanations of what permission is needed and how to obtain it, making authorization patterns visible and educational.

### Real-time Updates
WebSocket connections provide live updates for pull request changes, reviews, and notifications.

## API Integration

The frontend communicates with the backend through two patterns:

1. **Server Components**: Direct API calls using `serverApi` with the user's access token
2. **Client Components**: Proxied through `/api/proxy/[...path]` which handles authentication and forwards SpiceDB debug headers

## Configuration

| Variable                  | Default                  | Description              |
|---------------------------|--------------------------|--------------------------|
| `NEXT_PUBLIC_API_URL`     | `http://localhost:8080`  | Backend API URL          |
| `NEXT_PUBLIC_GIT_URL`     | `http://localhost:8081`  | Git server URL           |
| `NEXT_PUBLIC_ZITADEL_URL` | `http://localhost:8082`  | Zitadel URL              |
| `NEXT_PUBLIC_WS_URL`      | `http://localhost:8080/ws` | WebSocket endpoint     |
| `GITTY_API_URL`           | `http://localhost:8080`  | Server-side API URL      |
| `NEXTAUTH_URL`            | `http://localhost:3000`  | NextAuth callback URL    |
| `NEXTAUTH_SECRET`         | -                        | NextAuth encryption key  |
| `ZITADEL_ISSUER`          | `http://localhost:8082`  | Zitadel OIDC issuer      |
| `ZITADEL_CLIENT_ID`       | -                        | Zitadel OAuth client ID  |
| `ZITADEL_CLIENT_SECRET`   | -                        | Zitadel OAuth secret     |

## Docker

### Development (with docker-compose)

```bash
docker-compose up
```

### Production Build

```bash
docker build --target runtime -t gitty-frontend .
docker run -p 3000:3000 gitty-frontend
```

# Gitty Frontend

User interface for the Gitty platform built with Next.js and Tailwind CSS.

## Tech Stack

- **Next.js 14** with App Router
- **React 18**
- **TypeScript 5**
- **Tailwind CSS 3.4** for styling
- **ESLint** with Next.js configuration

## Project Structure

```
frontend/
├── app/                  # Next.js App Router pages and layouts
│   ├── layout.tsx        # Root layout
│   ├── page.tsx          # Home page
│   └── globals.css       # Global styles (Tailwind imports)
├── components/           # Reusable React components
├── public/               # Static assets
├── next.config.js        # Next.js configuration
├── tailwind.config.ts    # Tailwind CSS configuration
├── tsconfig.json         # TypeScript configuration
└── package.json
```

## Configuration

Environment variables (set via Docker Compose or `.env.local`):

| Variable                  | Default                  | Description        |
|---------------------------|--------------------------|--------------------|
| `NEXT_PUBLIC_API_URL`     | `http://localhost:8080`  | Backend API URL    |
| `NEXT_PUBLIC_GIT_URL`     | `http://localhost:8081`  | Git server URL     |
| `NEXT_PUBLIC_ZITADEL_URL` | `http://localhost:8082` | Zitadel URL        |

## Development

The frontend runs on port **3000** with hot reload enabled in development mode.

```bash
# Install dependencies
npm install

# Run development server
npm run dev

# Build for production
npm run build

# Run production server
npm start

# Lint code
npm run lint
```

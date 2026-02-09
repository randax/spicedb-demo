/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,
  env: {
    NEXT_PUBLIC_API_URL: process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080",
    NEXT_PUBLIC_GIT_URL: process.env.NEXT_PUBLIC_GIT_URL || "http://localhost:8081",
    NEXT_PUBLIC_ZITADEL_URL: process.env.NEXT_PUBLIC_ZITADEL_URL || "http://localhost:8082",
  },
};

module.exports = nextConfig;

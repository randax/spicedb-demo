import type { Config } from "tailwindcss";

const config: Config = {
  content: [
    "./app/**/*.{js,ts,jsx,tsx}",
    "./components/**/*.{js,ts,jsx,tsx}",
    "./lib/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: {
          50: "#ddf4ff",
          100: "#b6e3ff",
          200: "#80ccff",
          300: "#54aeff",
          400: "#218bff",
          500: "#0969da",
          600: "#0550ae",
          700: "#033d8b",
          800: "#0a3069",
          900: "#002155",
        },
        success: {
          50: "#dafbe1",
          100: "#aceebb",
          500: "#2da44e",
          600: "#1a7f37",
          700: "#116329",
        },
        warning: {
          50: "#fff8c5",
          100: "#fae17d",
          500: "#bf8700",
          600: "#9a6700",
          700: "#7d4e00",
        },
        danger: {
          50: "#ffebe9",
          100: "#ffcecb",
          500: "#da3633",
          600: "#cf222e",
          700: "#a40e26",
        },
        neutral: {
          50: "#f6f8fa",
          100: "#eaeef2",
          200: "#d0d7de",
          300: "#afb8c1",
          400: "#8c959f",
          500: "#6e7781",
          600: "#57606a",
          700: "#424a53",
          800: "#32383f",
          900: "#24292f",
        },
      },
      fontFamily: {
        sans: ["-apple-system", "BlinkMacSystemFont", "Segoe UI", "Noto Sans", "Helvetica", "Arial", "sans-serif"],
        mono: ["ui-monospace", "SFMono-Regular", "SF Mono", "Menlo", "Consolas", "Liberation Mono", "monospace"],
      },
      borderRadius: {
        DEFAULT: "6px",
      },
      boxShadow: {
        control: "inset 0 1px 0 rgb(31 35 40 / 0.04), 0 1px 0 rgb(255 255 255 / 0.25)",
      },
    },
  },
  plugins: [],
};

export default config;

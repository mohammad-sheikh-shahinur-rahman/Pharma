/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        // Strictly Noto Serif Bengali for all Bengali UI text
        sans: ['"Noto Serif Bengali Variable"', '"Noto Serif Bengali"', '"Plus Jakarta Sans Variable"', '"Plus Jakarta Sans"', 'system-ui', 'sans-serif'],
        serif: ['"Noto Serif Bengali Variable"', '"Noto Serif Bengali"', 'Georgia', 'serif'],
        bangla: ['"Noto Serif Bengali Variable"', '"Noto Serif Bengali"', 'serif'],
        mono: ['"JetBrains Mono Variable"', '"JetBrains Mono"', 'monospace'],
      },
      colors: {
        pharmapos: {
          50: '#eef4fb',
          100: '#d9e6f5',
          500: '#2a6aae',
          600: '#1a4f8c',
          700: '#133c6e',
          mint: '#10b981',
          mintDark: '#059669',
        },
      },
    },
  },
  plugins: [],
};

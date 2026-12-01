/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: {
          DEFAULT: '#C98A1C',
          dark: '#9A630E',
          light: '#F3D28B',
        },
        secondary: '#1E1714',
        accent: '#8B3A1E',
        danger: '#B91C1C',
        warning: '#D97706',
        success: '#15803D',
        background: '#FAF6F0',
        surface: '#FFFFFF',
        'surface-warm': '#F5EFE6',
        'text-primary': '#1F1916',
        'text-secondary': '#6B5E55',
        border: '#E8DFD3',
      },
      fontFamily: {
        sans: ['Plus Jakarta Sans', 'system-ui', '-apple-system', 'sans-serif'],
        display: ['Playfair Display', 'Georgia', 'serif'],
        tagline: ['Cormorant Garamond', 'Georgia', 'serif'],
      },
    },
  },
  plugins: [],
}

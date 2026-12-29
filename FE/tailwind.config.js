/** @type {import('tailwindcss').Config} */
module.exports = {
  content: [
    "./src/**/*.{html,ts}",
  ],
  theme: {
    extend: {
      fontFamily: {
        pixel: ['"Press Start 2P"', 'monospace'],
        display: ['Rajdhani', 'Inter', 'system-ui', 'sans-serif'],
        sans: ['Inter', 'Rajdhani', 'system-ui', 'sans-serif'],
      },
      colors: {
        'p3-accent': '#45A29E',
        'p3-cyan': '#66FCF1',
        'p3-amber': '#F2A900',
        'p3-crimson': '#C62828',
        'p3-surface': '#0B0C10',
        'p3-card': '#1F2833',
        'p3-elevated': '#2C3A4A',
        'p3-border': '#3E4A5E',
        'p3-text': '#C5C6C7',
        'p3-heading': '#FFFFFF',
        'p3-muted': '#6B7280',
      },
      boxShadow: {
        'pixel': '-4px 0 0 0 #45A29E, 4px 0 0 0 #45A29E, 0 -4px 0 0 #45A29E, 0 4px 0 0 #45A29E, -4px -4px 0 0 #45A29E, 4px -4px 0 0 #45A29E, -4px 4px 0 0 #45A29E, 4px 4px 0 0 #45A29E',
        'pixel-cyan': '-4px 0 0 0 #66FCF1, 4px 0 0 0 #66FCF1, 0 -4px 0 0 #66FCF1, 0 4px 0 0 #66FCF1, -4px -4px 0 0 #66FCF1, 4px -4px 0 0 #66FCF1, -4px 4px 0 0 #66FCF1, 4px 4px 0 0 #66FCF1',
        'pixel-red': '-4px 0 0 0 #EF5350, 4px 0 0 0 #EF5350, 0 -4px 0 0 #EF5350, 0 4px 0 0 #EF5350, -4px -4px 0 0 #EF5350, 4px -4px 0 0 #EF5350, -4px 4px 0 0 #EF5350, 4px 4px 0 0 #EF5350',
      },
      backgroundImage: {
        'glass': 'rgba(31, 40, 51, 0.6)',
      },
      animation: {
        'fade-in': 'fade-in 0.3s ease-out',
        'slide-up': 'slide-up 0.2s ease-out',
        'scale-in': 'scale-in 0.2s ease-out',
        'glow-pulse': 'glow-pulse 2s infinite',
      },
      keyframes: {
        'fade-in': {
          '0%': { opacity: '0' },
          '100%': { opacity: '1' },
        },
        'slide-up': {
          '0%': { opacity: '0', transform: 'translateY(16px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        'scale-in': {
          '0%': { opacity: '0', transform: 'scale(0.95)' },
          '100%': { opacity: '1', transform: 'scale(1)' },
        },
        'glow-pulse': {
          '0%, 100%': { boxShadow: '0 0 8px rgba(102, 252, 241, 0.3)' },
          '50%': { boxShadow: '0 0 20px rgba(102, 252, 241, 0.6)' },
        },
      },
    },
  },
  plugins: [],
}

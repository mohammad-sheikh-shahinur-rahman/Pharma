import {createRoot} from 'react-dom/client';
import App from './App.tsx';
import './index.css';

// Copy data saved under the old brand keys (boribox_*) to the new keys (pharmapos_*).
try {
  for (let i = 0; i < localStorage.length; i++) {
    const key = localStorage.key(i);
    if (key && key.startsWith('boribox_')) {
      const newKey = 'pharmapos_' + key.slice('boribox_'.length);
      if (localStorage.getItem(newKey) === null) {
        const value = localStorage.getItem(key);
        if (value !== null) localStorage.setItem(newKey, value);
      }
    }
  }
} catch {}

createRoot(document.getElementById('root')!).render(<App />);

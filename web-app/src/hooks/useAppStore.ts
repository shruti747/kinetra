import { useContext } from 'react';
import { AppContext, type AppContextValue } from '../store/AppContext';

export function useAppStore(): AppContextValue {
  const context = useContext(AppContext);
  if (!context) {
    throw new Error('useAppStore must be used inside AppProvider.');
  }
  return context;
}

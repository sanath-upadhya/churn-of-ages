import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createBrowserRouter, RouterProvider } from 'react-router';
import { AuthProvider } from '@sanath-upadhya/auth';
import { AuthLayout } from './auth/AuthLayout';
import { routes } from './auth/routes';
import { authApi, session } from './auth/session';
import './index.css';

const queryClient = new QueryClient();
const router = createBrowserRouter(routes);

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <AuthProvider
        config={{
          api: authApi,
          store: session,
          Layout: AuthLayout,
          storagePrefix: 'churnofages',
          words: {
            loginIntro: 'Welcome back. Use your username or email.',
            registerIntro: "We'll email you a code to confirm your address. Then your camp awaits.",
          },
        }}
      >
        <RouterProvider router={router} />
      </AuthProvider>
    </QueryClientProvider>
  </StrictMode>,
);

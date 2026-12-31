import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createBrowserRouter, RouterProvider } from 'react-router';
import { AuthProvider } from '@sanath-upadhya/auth';
import { AuthLayout } from './auth/AuthLayout';
import { routes } from './auth/routes';
import { authApi, session } from './auth/session';
import { reportClientError, watchForClientErrors } from './clientErrors';
import './index.css';

const queryClient = new QueryClient();
const router = createBrowserRouter(routes);

watchForClientErrors();

createRoot(document.getElementById('root')!, {
  // A screen that crashed while drawing and was caught by an error page, so the window never hears of it.
  onCaughtError: (error) => {
    console.error(error);
    reportClientError('render', error);
  },
}).render(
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

import {
  ForgotPasswordPage,
  GuestOnly,
  LoginPage,
  RegisterPage,
  RequireAuth,
  ResetPasswordPage,
  VerifyEmailPage,
} from '@sanath-upadhya/auth';
import { Navigate, type RouteObject } from 'react-router';
import { App } from '../App';
import { SignedInBar } from './SignedInBar';

/** The sign-in screens for visitors, and the camp for signed-in players. */
export const routes: RouteObject[] = [
  {
    element: <GuestOnly />,
    children: [
      { path: '/login', element: <LoginPage /> },
      { path: '/register', element: <RegisterPage /> },
      { path: '/register/verify', element: <VerifyEmailPage /> },
      { path: '/forgot-password', element: <ForgotPasswordPage /> },
      { path: '/forgot-password/reset', element: <ResetPasswordPage /> },
    ],
  },
  {
    element: (
      <RequireAuth>
        <SignedInBar />
      </RequireAuth>
    ),
    children: [{ path: '/', element: <App /> }],
  },
  { path: '*', element: <Navigate to="/" replace /> },
];

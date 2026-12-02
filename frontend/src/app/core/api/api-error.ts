import { HttpErrorResponse } from '@angular/common/http';

/** Error body sent by the backend (ApiError in HikeApiErrors.kt). */
export interface ApiErrorBody {
  status: number;
  error: string;
  message: string;
  fieldErrors?: Record<string, string>;
}

export interface ReadableError {
  status: number;
  message: string;
  fieldErrors: Record<string, string>;
}

/** Turns any HTTP failure into a message a user can read, plus per-field messages when the server sent them. */
export function readError(error: unknown): ReadableError {
  if (error instanceof HttpErrorResponse) {
    const body = error.error as Partial<ApiErrorBody> | null;
    if (body && typeof body === 'object' && typeof body.message === 'string') {
      return { status: error.status, message: body.message, fieldErrors: body.fieldErrors ?? {} };
    }
    if (error.status === 0) {
      return { status: 0, message: 'The server could not be reached. Check that the backend is running.', fieldErrors: {} };
    }
    if (error.status === 401) {
      return { status: 401, message: 'Sign in to continue.', fieldErrors: {} };
    }
    if (error.status === 403) {
      return { status: 403, message: 'You do not have access to this action.', fieldErrors: {} };
    }
    return { status: error.status, message: `Something went wrong (${error.status}). Try again.`, fieldErrors: {} };
  }
  return { status: -1, message: 'Something went wrong. Try again.', fieldErrors: {} };
}

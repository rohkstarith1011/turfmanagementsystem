/**
 * Authoritative backend error response shape from GlobalExceptionHandler.java.
 */
export interface BackendErrorResponse {
  timestamp?: string;
  status: number;
  error: string;
  message: string;
  errors?: Record<string, string>; // Field-level validation errors for 400 Validation Failed
}

/**
 * Utility to extract user-facing error message adhering to the authoritative backend error structure:
 * 1. Field-level validation errors (if present in errors map).
 * 2. Backend business error message (message property).
 * 3. Fallback error status / message.
 */
export function extractErrorMessage(err: any): string {
  if (!err) {
    return 'An unexpected error occurred.';
  }

  // Handle Angular HttpErrorResponse with backend JSON body
  if (err.error) {
    const errorBody: BackendErrorResponse = err.error;

    // Field-level validation errors: errors: { field: message }
    if (errorBody.errors && typeof errorBody.errors === 'object' && Object.keys(errorBody.errors).length > 0) {
      return Object.entries(errorBody.errors)
        .map(([field, msg]) => `${field}: ${msg}`)
        .join('; ');
    }

    // High-level message from GlobalExceptionHandler
    if (errorBody.message && typeof errorBody.message === 'string') {
      return errorBody.message;
    }
  }

  if (err.status === 401) {
    return 'Authentication required. Please log in to continue.';
  }

  if (err.status === 403) {
    return 'Access denied. You do not have permission to perform this action.';
  }

  if (err.status === 404) {
    return 'The requested resource was not found.';
  }

  if (err.status === 409) {
    return 'Conflict occurred. The resource might already be booked or modified.';
  }

  if (err.status === 503) {
    return 'Service unavailable. AI recommendation engine is currently unreachable.';
  }

  if (err.message && typeof err.message === 'string') {
    return err.message;
  }

  return 'An unexpected error occurred.';
}
